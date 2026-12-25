import test from "node:test";
import assert from "node:assert/strict";
import { readFile, access } from "node:fs/promises";
import { compileCv, toJsonLd, validateConfig, buildEmbeddingEntities } from "../scripts/cv-schema.mjs";
import { dequantizeVector, embeddingHash, projectWithUmap } from "../scripts/embedding-lib.mjs";
import { parseEdn } from "../scripts/edn.mjs";

const root = new URL("../", import.meta.url);
async function json(path) {
  return JSON.parse(await readFile(new URL(path, root), "utf8"));
}
async function edn(path) {
  return parseEdn(await readFile(new URL(path, root), "utf8"));
}
async function exists(path) {
  try {
    await access(new URL(path, root));
    return true;
  } catch {
    return false;
  }
}

const config = await edn("data/cv.config.edn");
const generated = await edn("data/cv.generated.edn");
const jsonld = await json("data/cv.jsonld");
const map = await edn("data/embedding-map.edn");
const cache = await edn("data/embedding-cache.edn");

test("config is valid, namespaced, and uses stable organization references", () => {
  assert.equal(validateConfig(config), true);
  assert.equal(config["cv/style"].theme, "gemini");
  assert.deepEqual(config["cv/style"]["available-themes"], ["gemini", "apple", "cyberpunk", "mono", "sunset"]);
  const records = ["cv/organizations", "cv/history", "cv/skills", "cv/sections"].flatMap((key) => config[key]);
  const uuids = records.map((item) => item["item/uuid"]);
  assert.ok(uuids.every((uuid) => /^[a-f0-9-]{36}$/.test(uuid)));
  assert.equal(new Set(uuids).size, uuids.length);
  const organizationIds = new Set(config["cv/organizations"].map((item) => item["item/uuid"]));
  assert.ok(config["cv/history"].every((item) => organizationIds.has(item["history/organization"])));
  const invalid = structuredClone(config);
  invalid["cv/history"][0]["history/organization"] = "unknown-organization";
  assert.throws(() => validateConfig(invalid), /unknown organization reference/);
});

test("checked-in site view and Schema.org output are generated from the EDN config", () => {
  assert.deepEqual(generated, compileCv(config));
  assert.deepEqual(jsonld, toJsonLd(config));
  assert.equal(generated["work-xp"].length, 8);
  assert.equal(generated["formal-edu"].length, 3);
  assert.equal(generated["continuing-edu"].length, 5);
  assert.equal(generated["prog-skills"].nodes.length, 9);
  assert.equal(generated["hard-skills"].length, 10);
  assert.deepEqual(generated["section-order"], config["cv/section-order"]);
  assert.equal(buildEmbeddingEntities(generated).length, 49);
});

test("Schema.org output follows the easy-Cv Person relationships and string skills", () => {
  assert.equal(jsonld["@context"], "https://schema.org");
  assert.equal(jsonld["@type"], "Person");
  assert.equal(jsonld.worksFor.length, 8);
  assert.ok(jsonld.worksFor.every((item) => item["@type"] === "OrganizationRole" && item.worksFor["@type"] === "Organization"));
  assert.equal(jsonld.alumniOf.length, 3);
  assert.ok(jsonld.alumniOf.every((item) => item["@type"] === "EducationalOrganization"));
  assert.equal(jsonld.hasCredential.length, 8);
  assert.ok(jsonld.hasCredential.every((item) => item["@type"] === "EducationalOccupationalCredential"));
  assert.equal(jsonld.knowsAbout.length, 33);
  assert.ok(jsonld.knowsAbout.every((item) => typeof item === "string"));
  for (const item of [...jsonld.worksFor, ...jsonld.hasCredential]) {
    const description = item.description || item.about;
    assert.doesNotMatch(description, /\[[^\]]+\]\(/);
    assert.doesNotMatch(description, /\.{2,}/);
    const sentences = description.split(/(?<=[.!?])\s+/).map((value) => value.toLowerCase().replace(/[^a-z0-9]+/g, " ").trim());
    assert.equal(new Set(sentences).size, sentences.length, item.credentialCategory || item.roleName);
  }
});

test("map and cache contain complete 256-dimensional signed-int8 EmbeddingGemma 2 EDN data", () => {
  assert.equal(map.version, 2);
  assert.equal(cache.version, 2);
  assert.equal(map["model-id"], "google/embeddinggemma-2");
  assert.equal(map["onnx-model-id"], "onnx-community/embeddinggemma-2-ONNX");
  assert.equal(map.dimension, 256);
  assert.equal(cache.dimension, 256);
  assert.equal(map.dtype, "int8");
  assert.equal(cache.dtype, "int8");
  assert.equal(cache.quantization, "symmetric-per-vector");
  assert.equal(cache["model-dtype"], "q4");
  assert.equal(map.cache, "data/embedding-cache.edn");
  assert.match(map.projection, /UMAP \(3D, cosine\)/);
  assert.equal(map.umap["n-components"], 3);
  assert.equal(map.umap.metric, "cosine");
  assert.equal(map.umap["random-state"], 42);
  assert.equal(map.autoload, true);
  assert.equal(map.nodes.length, 49);
  assert.equal(map.nodes.filter((node) => node.type === "company").length, 8);
  assert.equal(map.nodes.filter((node) => node.type === "education").length, 8);
  assert.equal(map.nodes.filter((node) => node.type === "skill").length, 33);
  assert.equal(new Set(map.nodes.map((node) => node.id)).size, map.nodes.length);
  assert.equal(Object.keys(cache.entries).length, new Set(map.nodes.map((node) => node["embedding-hash"])).size);

  for (const node of map.nodes) {
    assert.equal(node.position.length, 3, node.id);
    assert.ok(node.position.every(Number.isFinite), node.id);
    assert.ok(Math.abs(Math.hypot(...node.position) - 1) < 0.00001, node.id);
    assert.match(node["embedding-hash"], /^[a-f0-9]{64}$/);
    const cached = cache.entries[node["embedding-hash"]];
    assert.ok(cached, `Missing cache entry for ${node.id}`);
    assert.equal(cached.vector.length, 256, node.id);
    assert.ok(cached.vector.every((value) => Number.isInteger(value) && value >= -127 && value <= 127), node.id);
    assert.ok(Number.isFinite(cached.scale) && cached.scale > 0, node.id);
    assert.ok(cached.text.length > 0, node.id);
    assert.equal(node["embedding-hash"], embeddingHash(cached.text), node.id);
    const restored = dequantizeVector(cached);
    assert.ok(Math.abs(Math.hypot(...restored) - 1) < 1e-12, node.id);
  }

  const ids = new Set(map.nodes.map((node) => node.id));
  const pairs = new Set();
  for (const link of map.links) {
    assert.ok(ids.has(link.source) && ids.has(link.target));
    assert.notEqual(link.source, link.target);
    assert.ok(link.similarity >= -1 && link.similarity <= 1);
    const pair = [link.source, link.target].sort().join(":");
    assert.ok(!pairs.has(pair), pair);
    pairs.add(pair);
  }
});

test("checked-in UMAP positions reproduce deterministically from the int8 EDN cache", () => {
  const vectors = map.nodes.map((node) => dequantizeVector(cache.entries[node["embedding-hash"]]));
  const umapOpts = {
    nNeighbors: map.umap["n-neighbors"],
    nEpochs: map.umap["n-epochs"],
    minDist: map.umap["min-dist"],
    spread: map.umap.spread,
    randomState: map.umap["random-state"],
  };
  const { positions } = projectWithUmap(vectors, umapOpts);
  const rounded = positions.map((position) => position.map((value) => Number(value.toFixed(6))));
  assert.deepEqual(rounded, map.nodes.map((node) => node.position));
  const mean = [0, 1, 2].map((axis) =>
    positions.reduce((sum, p) => sum + p[axis], 0) / positions.length);
  assert.ok(Math.hypot(...mean) < 0.35, `Expected centered sphere, got centroid ${mean}`);
  const octants = new Set(positions.map((p) => (p[0] >= 0 ? 1 : 0) + (p[1] >= 0 ? 2 : 0) + (p[2] >= 0 ? 4 : 0)));
  assert.ok(octants.size >= 5, `Expected nodes across >=5 octants, got ${octants.size}`);
});

test("all job logos and education banners exist locally", async () => {
  for (const meta of Object.values(generated.companies)) {
    assert.ok(meta.logo, "Every role must have a company logo");
    assert.ok(await exists(meta.logo), meta.logo);
  }
  assert.equal(Object.keys(generated.companies).length, 8);
  for (const item of generated["formal-edu"]) {
    assert.ok(item.media, `${item.name} must have a full-banner image`);
    assert.ok(await exists(item.media), item.media);
  }
  for (const node of map.nodes) {
    if (node.logo) assert.ok(await exists(node.logo), node.logo);
    if (node.image) assert.ok(await exists(node.image), node.image);
  }
});

test("HTML defaults to Gemini, initializes saved themes early, and uses local assets", async () => {
  const html = await readFile(new URL("index.html", root), "utf8");
  assert.match(html, /<html lang="en" data-theme="gemini">/);
  assert.match(html, /localStorage\.getItem\("cv-theme"\)/);
  assert.match(html, /id="bg-canvas"/);
  assert.match(html, /\/js\/app\/main\.js/);
  assert.match(html, /\/css\/modern\.css/);
  assert.match(html, /\/css\/fonts\.css/);
  assert.match(html, /\/fonts\/inter-latin\.woff2/);
  assert.doesNotMatch(html, /cdn\.jsdelivr\.net|fonts\.googleapis\.com|fonts\.gstatic\.com/);
  assert.doesNotMatch(html, /type="importmap"/);
  for (const path of [
    "css/fonts.css",
    "fonts/inter-latin.woff2",
    "fonts/inter-latin-ext.woff2",
    "fonts/inter-vietnamese.woff2",
    "fonts/jetbrains-mono-latin.woff2",
    "fonts/INTER-LICENSE.txt",
    "fonts/JETBRAINS-MONO-LICENSE.txt",
  ]) {
    assert.ok(await exists(path), path);
  }
});

test("ClojureScript sources fetch generated EDN data and legacy JSON inputs stay removed", async () => {
  const source = await readFile(new URL("src/cv/data.cljs", root), "utf8");
  assert.match(source, /data\/cv\.generated\.edn/);
  assert.match(source, /data\/embedding-map\.edn/);
  assert.doesNotMatch(source, /data\/cv\.generated\.json|data\/embedding-map\.json/);
  assert.doesNotMatch(source, /data\/work_xp|data\/work_desc|data\/formal_education|data\/continuing_education|data\/hard_skills|data\/programming_skills|data\/skills\.json|data\/companies\.json/);
  for (const path of [
    "data/work_xp.csv",
    "data/work_desc.json",
    "data/formal_education.json",
    "data/continuing_education.json",
    "data/skills.json",
    "data/programming_skills.json",
    "data/hard_skills.csv",
    "data/companies.json",
    "data/cv.config.json",
    "data/cv.generated.json",
    "data/embedding-map.json",
    "data/embedding-cache.json",
  ]) {
    assert.equal(await exists(path), false, `${path} should be migrated to EDN`);
  }
});
