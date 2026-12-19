import test from "node:test";
import assert from "node:assert/strict";
import { readFile, access } from "node:fs/promises";

const root = new URL("../", import.meta.url);
async function json(path) {
  return JSON.parse(await readFile(new URL(path, root), "utf8"));
}
async function exists(path) {
  try {
    await access(new URL(path, root));
    return true;
  } catch {
    return false;
  }
}

test("generated map and cache contain complete normalized EmbeddingGemma 2 data", async () => {
  const [map, cache] = await Promise.all([json("data/embedding-map.json"), json("data/embedding-cache.json")]);
  assert.equal(map.modelId, "google/embeddinggemma-2");
  assert.equal(map.onnxModelId, "onnx-community/embeddinggemma-2-ONNX");
  assert.equal(map.dimension, 128);
  assert.equal(cache.dimension, 128);
  assert.equal(map.nodes.length, 44);
  assert.equal(new Set(map.nodes.map((node) => node.id)).size, map.nodes.length);

  for (const node of map.nodes) {
    assert.equal(node.position.length, 3, node.id);
    assert.ok(node.position.every(Number.isFinite), node.id);
    assert.ok(Math.abs(Math.hypot(...node.position) - 1) < 0.00001, node.id);
    assert.match(node.embeddingHash, /^[a-f0-9]{64}$/);
    const cached = cache.entries[node.embeddingHash];
    assert.ok(cached, `Missing cache entry for ${node.id}`);
    assert.equal(cached.vector.length, 128, node.id);
    assert.ok(Math.abs(Math.hypot(...cached.vector) - 1) < 0.00001, node.id);
    assert.ok(cached.text.length > 0, node.id);
  }

  const ids = new Set(map.nodes.map((node) => node.id));
  const pairs = new Set();
  for (const link of map.links) {
    assert.ok(ids.has(link.source) && ids.has(link.target));
    const pair = [link.source, link.target].sort().join(":");
    assert.ok(!pairs.has(pair), pair);
    pairs.add(pair);
  }
});

test("all job logos, education banners, and vendor assets exist locally", async () => {
  const [companies, workXpText, education, map] = await Promise.all([
    json("data/companies.json"),
    readFile(new URL("data/work_xp.csv", root), "utf8"),
    json("data/formal_education.json"),
    json("data/embedding-map.json"),
  ]);
  for (const [company, meta] of Object.entries(companies)) {
    assert.ok(company.length > 0);
    assert.ok(await exists(meta.logo), `${company}: ${meta.logo}`);
  }
  assert.equal(Object.keys(companies).length, 8);
  assert.match(workXpText, /Vontobel Asset Management/);
  for (const item of education) assert.ok(await exists(item.media), item.media);
  for (const node of map.nodes) {
    if (node.logo) assert.ok(await exists(node.logo), node.logo);
    if (node.image) assert.ok(await exists(node.image), node.image);
  }
  for (const path of [
    "js/vendor/three.module.min.js",
    "js/vendor/addons/controls/OrbitControls.js",
    "js/vendor/THREE-LICENSE.txt",
  ]) {
    assert.ok(await exists(path), path);
  }
});

test("HTML uses the local Three.js import map and modern entry point", async () => {
  const html = await readFile(new URL("index.html", root), "utf8");
  assert.match(html, /type="importmap"/);
  assert.match(html, /\/js\/vendor\/three\.module\.min\.js/);
  assert.match(html, /\/js\/modern\.js/);
  assert.match(html, /\/css\/modern\.css/);
  assert.match(html, /\/css\/fonts\.css/);
  assert.match(html, /\/fonts\/inter-latin\.woff2/);
  assert.doesNotMatch(html, /cdn\.jsdelivr\.net\/npm\/three/);
  assert.doesNotMatch(html, /fonts\.googleapis\.com|fonts\.gstatic\.com/);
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
