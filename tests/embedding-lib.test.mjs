import test from "node:test";
import assert from "node:assert/strict";
import { readFile } from "node:fs/promises";
import {
  EMBEDDING_DIMENSION,
  embeddingHash,
  normalizeVector,
  truncateAndNormalize,
  quantizeVector,
  dequantizeVector,
  cosineDistance,
  seededRandom,
  projectWithUmap,
  buildLinks,
} from "../scripts/embedding-lib.mjs";
import { compileCv, buildEmbeddingEntities } from "../scripts/cv-schema.mjs";
import { nodeMatches } from "../js/embedding-map.js";

const root = new URL("../", import.meta.url);
async function json(path) {
  return JSON.parse(await readFile(new URL(path, root), "utf8"));
}

const config = await json("data/cv.config.json");
const entities = buildEmbeddingEntities(compileCv(config));

function fixtureVectors(count = 12, dimension = 24) {
  return Array.from({ length: count }, (_, row) => normalizeVector(
    Array.from({ length: dimension }, (_, column) => Math.sin((row + 1) * (column + 2) * 0.17)),
  ));
}

test("entity builder covers companies, degrees, credentials, and skills with unique ids", () => {
  assert.equal(entities.length, 49);
  assert.equal(entities.filter((item) => item.type === "company").length, 8);
  assert.equal(entities.filter((item) => item.type === "education").length, 8);
  assert.equal(entities.filter((item) => item.group === "Education").length, 3);
  assert.equal(entities.filter((item) => item.group === "Certifications").length, 5);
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

test("int8 quantization is bounded, reversible, and normalized after dequantization", () => {
  const vector = truncateAndNormalize(Array.from({ length: 768 }, (_, index) => Math.cos(index * 0.31)));
  const quantized = quantizeVector(vector);
  assert.equal(quantized.vector.length, 256);
  assert.ok(quantized.scale > 0);
  assert.ok(quantized.vector.every((value) => Number.isInteger(value) && value >= -127 && value <= 127));
  assert.equal(Math.max(...quantized.vector.map(Math.abs)), 127);
  const restored = dequantizeVector(quantized);
  assert.equal(restored.length, 256);
  assert.ok(Math.abs(Math.hypot(...restored) - 1) < 1e-12);
  assert.ok(cosineDistance(vector, restored) < 0.0001);
  assert.throws(() => dequantizeVector({ vector: [1, 2], scale: 0 }), /Invalid int8/);
});

test("cosine distance and seeded randomness are deterministic", () => {
  assert.equal(cosineDistance([1, 0], [1, 0]), 0);
  assert.equal(cosineDistance([1, 0], [-1, 0]), 2);
  const first = seededRandom(42);
  const second = seededRandom(42);
  const different = seededRandom(43);
  const firstValues = Array.from({ length: 8 }, first);
  assert.deepEqual(firstValues, Array.from({ length: 8 }, second));
  assert.notDeepEqual(firstValues, Array.from({ length: 8 }, different));
});

test("UMAP sphere projection is seeded, deterministic, and returns unit positions", () => {
  const vectors = fixtureVectors();
  const options = { nNeighbors: 4, nEpochs: 40, randomState: 42 };
  const first = projectWithUmap(vectors, options);
  const second = projectWithUmap(vectors, options);
  assert.deepEqual(first.positions, second.positions);
  assert.equal(first.positions.length, vectors.length);
  assert.equal(first.parameters.nComponents, 3);
  assert.equal(first.parameters.metric, "cosine");
  assert.equal(first.parameters.randomState, 42);
  for (const position of first.positions) {
    assert.equal(position.length, 3);
    assert.ok(Math.abs(Math.hypot(...position) - 1) < 1e-12);
  }
});

test("semantic links are unique and reference valid entities", () => {
  const vectors = fixtureVectors(entities.length, EMBEDDING_DIMENSION);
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
