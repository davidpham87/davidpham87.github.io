import test from "node:test";
import assert from "node:assert/strict";
import { readFile } from "node:fs/promises";
import {
  EMBEDDING_DIMENSION,
  parseCsv,
  buildEntities,
  embeddingHash,
  normalizeVector,
  truncateAndNormalize,
  projectToSphere,
  buildLinks,
} from "../scripts/embedding-lib.mjs";
import { nodeMatches } from "../js/embedding-map.js";

const root = new URL("../", import.meta.url);
async function json(path) {
  return JSON.parse(await readFile(new URL(path, root), "utf8"));
}

async function fixtureEntities() {
  const [workXp, hardSkills, companies] = await Promise.all([
    readFile(new URL("data/work_xp.csv", root), "utf8").then(parseCsv),
    readFile(new URL("data/hard_skills.csv", root), "utf8").then(parseCsv),
    json("data/companies.json"),
  ]);
  return buildEntities({
    workXp,
    workDesc: await json("data/work_desc.json"),
    formalEdu: await json("data/formal_education.json"),
    skillsData: await json("data/skills.json"),
    progSkills: await json("data/programming_skills.json"),
    hardSkills,
    companies,
  });
}

test("CSV parsing preserves quoted commas and escaped quotes", () => {
  const rows = parseCsv('name,description\n"ACME, Inc.","Builds ""safe"", useful tools"\n');
  assert.deepEqual(rows, [{ name: "ACME, Inc.", description: 'Builds "safe", useful tools' }]);
});

test("entity builder covers companies, education, and skills with unique ids", async () => {
  const entities = await fixtureEntities();
  assert.equal(entities.length, 44);
  assert.equal(entities.filter((item) => item.type === "company").length, 8);
  assert.equal(entities.filter((item) => item.type === "education").length, 3);
  assert.equal(entities.filter((item) => item.type === "skill").length, 33);
  assert.equal(new Set(entities.map((item) => item.id)).size, entities.length);
  assert.ok(entities.every((item) => item.text.length > 0 && item.description.length > 0));
});

test("embedding hashes are stable and content-sensitive", () => {
  const first = embeddingHash("Quantum risk management");
  assert.equal(first, embeddingHash("Quantum risk management"));
  assert.notEqual(first, embeddingHash("Quantum risk management!"));
  assert.match(first, /^[a-f0-9]{64}$/);
});

test("vector truncation renormalizes Matryoshka embeddings", () => {
  const vector = Array.from({ length: 768 }, (_, index) => index + 1);
  const truncated = truncateAndNormalize(vector, EMBEDDING_DIMENSION);
  assert.equal(truncated.length, EMBEDDING_DIMENSION);
  assert.ok(Math.abs(Math.hypot(...truncated) - 1) < 1e-12);
  assert.throws(() => normalizeVector([0, 0, 0]), /zero vector/);
});

test("PCA sphere projection is deterministic and returns unit positions", async () => {
  const entities = await fixtureEntities();
  const vectors = entities.map((_, row) => normalizeVector(
    Array.from({ length: EMBEDDING_DIMENSION }, (_, column) => Math.sin((row + 1) * (column + 2) * 0.17)),
  ));
  const first = projectToSphere(vectors);
  const second = projectToSphere(vectors);
  assert.deepEqual(first, second);
  assert.equal(first.positions.length, entities.length);
  assert.equal(first.explainedVariance.length, 3);
  for (const position of first.positions) {
    assert.equal(position.length, 3);
    assert.ok(Math.abs(Math.hypot(...position) - 1) < 1e-12);
  }
});

test("semantic links are unique and reference valid entities", async () => {
  const entities = await fixtureEntities();
  const vectors = entities.map((_, row) => normalizeVector(
    Array.from({ length: EMBEDDING_DIMENSION }, (_, column) => Math.cos((row + 2) * (column + 1) * 0.11)),
  ));
  const links = buildLinks(entities, vectors);
  const ids = new Set(entities.map((item) => item.id));
  const pairs = new Set();
  for (const link of links) {
    assert.ok(ids.has(link.source) && ids.has(link.target));
    assert.notEqual(link.source, link.target);
    const pair = [link.source, link.target].sort().join(":");
    assert.ok(!pairs.has(pair));
    pairs.add(pair);
    assert.ok(link.similarity >= -1 && link.similarity <= 1);
  }
});

test("map filters match type and searchable text", () => {
  const node = {
    label: "ZKB",
    fullName: "Zürcherkantonalbank",
    type: "company",
    group: "Professional experience",
    description: "Senior Risk Engineer in Market Risk",
  };
  assert.equal(nodeMatches(node), true);
  assert.equal(nodeMatches(node, "company"), true);
  assert.equal(nodeMatches(node, "education"), false);
  assert.equal(nodeMatches(node, "all", "market risk"), true);
  assert.equal(nodeMatches(node, "all", "zurcher"), true);
  assert.equal(nodeMatches(node, "all", "python"), false);
});
