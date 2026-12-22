import { createHash } from "node:crypto";
import { UMAP } from "umap-js";

export const MODEL_ID = "onnx-community/embeddinggemma-2-ONNX";
export const SOURCE_MODEL_ID = "google/embeddinggemma-2";
export const EMBEDDING_DIMENSION = 256;
export const EMBEDDING_DTYPE = "int8";
export const CLUSTERING_PREFIX = "task: clustering | query: ";

export function stripMarkup(value) {
  return String(value || "")
    .replace(/\[([^\]]+)\]\([^)]+\)/g, "$1")
    .replace(/<br\s*\/?>/gi, " ")
    .replace(/<[^>]+>/g, " ")
    .replace(/[*_`]/g, "")
    .replace(/\s+/g, " ")
    .trim();
}

export function slugify(value) {
  return String(value)
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "")
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, "-")
    .replace(/^-|-$/g, "");
}

export function embeddingHash(text, model = MODEL_ID, dimension = EMBEDDING_DIMENSION) {
  return createHash("sha256")
    .update(JSON.stringify([model, dimension, EMBEDDING_DTYPE, CLUSTERING_PREFIX, text]))
    .digest("hex");
}

export function normalizeVector(vector) {
  const values = Array.from(vector, Number);
  if (values.length === 0 || values.some((value) => !Number.isFinite(value))) {
    throw new Error("Embedding contains invalid values");
  }
  const norm = Math.hypot(...values);
  if (norm === 0) throw new Error("Cannot normalize a zero vector");
  return values.map((value) => value / norm);
}

export function truncateAndNormalize(vector, dimension = EMBEDDING_DIMENSION) {
  if (vector.length < dimension) throw new Error(`Expected at least ${dimension} dimensions`);
  return normalizeVector(vector.slice(0, dimension));
}

export function quantizeVector(vector) {
  const normalized = normalizeVector(vector);
  const maximum = Math.max(...normalized.map((value) => Math.abs(value)));
  if (maximum === 0) throw new Error("Cannot quantize a zero vector");
  const scale = maximum / 127;
  return {
    scale: Number(scale.toExponential(12)),
    vector: normalized.map((value) => Math.max(-127, Math.min(127, Math.round(value / scale)))),
  };
}

export function dequantizeVector(entry) {
  if (!entry || !Array.isArray(entry.vector) || !Number.isFinite(entry.scale) || entry.scale <= 0) {
    throw new Error("Invalid int8 embedding cache entry");
  }
  return normalizeVector(entry.vector.map((value) => value * entry.scale));
}

function dot(left, right) {
  let result = 0;
  for (let index = 0; index < left.length; index += 1) result += left[index] * right[index];
  return result;
}

export function cosineDistance(left, right) {
  const denominator = Math.hypot(...left) * Math.hypot(...right);
  if (denominator === 0) return 1;
  return Math.max(0, Math.min(2, 1 - dot(left, right) / denominator));
}

export function seededRandom(seed) {
  let state = seed >>> 0;
  return () => {
    state += 0x6D2B79F5;
    let value = state;
    value = Math.imul(value ^ (value >>> 15), value | 1);
    value ^= value + Math.imul(value ^ (value >>> 7), value | 61);
    return ((value ^ (value >>> 14)) >>> 0) / 4294967296;
  };
}

export function projectWithUmap(vectors, options = {}) {
  if (vectors.length < 4) throw new Error("At least four embeddings are required");
  const dimension = vectors[0].length;
  if (vectors.some((vector) => vector.length !== dimension)) throw new Error("Inconsistent embedding dimensions");

  const parameters = {
    nComponents: 3,
    nNeighbors: options.nNeighbors ?? 8,
    nEpochs: options.nEpochs ?? 300,
    minDist: options.minDist ?? 0.15,
    spread: options.spread ?? 1,
    randomState: options.randomState ?? 42,
    metric: "cosine",
  };
  const umap = new UMAP({
    nComponents: parameters.nComponents,
    nNeighbors: parameters.nNeighbors,
    nEpochs: parameters.nEpochs,
    minDist: parameters.minDist,
    spread: parameters.spread,
    random: seededRandom(parameters.randomState),
    distanceFn: cosineDistance,
  });
  const embedding = umap.fit(vectors);
  const centroid = Array.from({ length: parameters.nComponents }, (_, axis) =>
    embedding.reduce((sum, position) => sum + position[axis], 0) / embedding.length);
  const positions = embedding.map((position, index) => {
    const centered = Array.from(position, (value, axis) => value - centroid[axis]);
    const norm = Math.hypot(...centered);
    if (norm < 1e-12) return normalizeVector(vectors[index].slice(0, 3));
    return centered.map((value) => value / norm);
  });
  return { positions, embedding, parameters };
}

export function buildLinks(entities, vectors, nearest = 2) {
  const links = new Map();
  for (let source = 0; source < entities.length; source += 1) {
    const candidates = [];
    for (let target = 0; target < entities.length; target += 1) {
      if (source === target) continue;
      candidates.push({ source, target, similarity: 1 - cosineDistance(vectors[source], vectors[target]) });
    }
    candidates.sort((left, right) => right.similarity - left.similarity);
    for (const candidate of candidates.slice(0, nearest)) {
      const first = Math.min(candidate.source, candidate.target);
      const second = Math.max(candidate.source, candidate.target);
      const key = `${first}:${second}`;
      const existing = links.get(key);
      if (!existing || candidate.similarity > existing.similarity) links.set(key, candidate);
    }
  }
  return Array.from(links.values())
    .map((link) => ({
      source: entities[link.source].id,
      target: entities[link.target].id,
      similarity: Number(link.similarity.toFixed(4)),
    }))
    .sort((left, right) => right.similarity - left.similarity);
}

export function toMapNode(item, position) {
  const { text, ...node } = item;
  return {
    ...node,
    description: node.description.replace(/\.{2,}/g, "."),
    position: position.map((value) => Number(value.toFixed(6))),
  };
}
