import { readFile, writeFile, rename } from "node:fs/promises";
import { join, resolve } from "node:path";
import { fileURLToPath } from "node:url";
import { compileCv, buildEmbeddingEntities } from "./cv-schema.mjs";
import {
  MODEL_ID,
  SOURCE_MODEL_ID,
  EMBEDDING_DIMENSION,
  EMBEDDING_DTYPE,
  CLUSTERING_PREFIX,
  embeddingHash,
  truncateAndNormalize,
  quantizeVector,
  dequantizeVector,
  projectWithUmap,
  buildLinks,
  toMapNode,
} from "./embedding-lib.mjs";

import { parseEdn, toEdn } from "./edn.mjs";

const root = fileURLToPath(new URL("../", import.meta.url));
const cachePath = join(root, "data/embedding-cache.edn");
const mapPath = join(root, "data/embedding-map.edn");
const force = process.argv.includes("--force");
const batchSize = 4;

function argument(name, fallback) {
  const index = process.argv.indexOf(`--${name}`);
  return index >= 0 && process.argv[index + 1] ? process.argv[index + 1] : fallback;
}

async function writeEdnAtomic(path, value) {
  const temporary = `${path}.tmp`;
  await writeFile(temporary, `${toEdn(value)}\n`);
  await rename(temporary, path);
}

function freshCache() {
  return {
    version: 2,
    model: MODEL_ID,
    "source-model": SOURCE_MODEL_ID,
    dimension: EMBEDDING_DIMENSION,
    dtype: EMBEDDING_DTYPE,
    "model-dtype": "q4",
    quantization: "symmetric-per-vector",
    prompt: CLUSTERING_PREFIX.trim(),
    entries: {},
  };
}

async function readCache() {
  try {
    const cache = parseEdn(await readFile(cachePath, "utf8"));
    if (
      cache.version === 2 &&
      cache.model === MODEL_ID &&
      cache["source-model"] === SOURCE_MODEL_ID &&
      cache.dimension === EMBEDDING_DIMENSION &&
      cache.dtype === EMBEDDING_DTYPE &&
      cache["model-dtype"] === "q4" &&
      cache.quantization === "symmetric-per-vector" &&
      cache.prompt === CLUSTERING_PREFIX.trim()
    ) {
      return cache;
    }
    console.log("Embedding cache format changed; recomputing vectors");
    return freshCache();
  } catch (error) {
    if (error.code !== "ENOENT") throw error;
    return freshCache();
  }
}

async function loadTextModel() {
  const { AutoConfig, AutoModel, AutoTokenizer } = await import("@huggingface/transformers");
  console.log(`Loading ${MODEL_ID} (text encoders only, q4)`);
  const config = await AutoConfig.from_pretrained(MODEL_ID);
  config.vision_config = null;
  config.audio_config = null;
  const [tokenizer, model] = await Promise.all([
    AutoTokenizer.from_pretrained(MODEL_ID),
    AutoModel.from_pretrained(MODEL_ID, { config, device: "cpu", dtype: "q4" }),
  ]);
  return { tokenizer, model };
}

async function embedBatch(tokenizer, model, texts) {
  const inputs = await tokenizer(texts.map((text) => `${CLUSTERING_PREFIX}${text}`), {
    padding: true,
    truncation: true,
  });
  const output = await model(inputs);
  const tensor = output.sentence_embedding;
  const width = tensor.dims[tensor.dims.length - 1];
  const vectors = [];
  for (let row = 0; row < texts.length; row += 1) {
    const start = row * width;
    vectors.push(truncateAndNormalize(Array.from(tensor.data.slice(start, start + width))));
  }
  return vectors;
}

function validCacheEntry(entry) {
  return entry &&
    Array.isArray(entry.vector) &&
    entry.vector.length === EMBEDDING_DIMENSION &&
    entry.vector.every((value) => Number.isInteger(value) && value >= -127 && value <= 127) &&
    Number.isFinite(entry.scale) &&
    entry.scale > 0 &&
    typeof entry.text === "string" &&
    entry.text.length > 0;
}

const configPath = resolve(root, argument("config", "data/cv.config.edn"));
const rawConfig = await readFile(configPath, "utf8");
const config = configPath.endsWith(".edn") ? parseEdn(rawConfig) : JSON.parse(rawConfig);
const view = compileCv(config);
const embeddingConfig = config["cv/embedding"];
if (embeddingConfig.model !== SOURCE_MODEL_ID || embeddingConfig["onnx-model"] !== MODEL_ID) {
  throw new Error("Configured embedding model does not match the generator");
}
const entities = buildEmbeddingEntities(view);
const cache = await readCache();
const keys = new Map(entities.map((item) => [item.id, embeddingHash(item.text)]));
const missing = entities.filter((item) => {
  const entry = cache.entries[keys.get(item.id)];
  return force || !validCacheEntry(entry);
});
console.log(`${entities.length} entities: ${entities.length - missing.length} cached, ${missing.length} to embed`);

const activeHashes = new Set(keys.values());
for (const hash of Object.keys(cache.entries)) {
  if (!activeHashes.has(hash)) delete cache.entries[hash];
}

if (missing.length > 0) {
  const { tokenizer, model } = await loadTextModel();
  for (let start = 0; start < missing.length; start += batchSize) {
    const batch = missing.slice(start, start + batchSize);
    const vectors = await embedBatch(tokenizer, model, batch.map((item) => item.text));
    batch.forEach((item, index) => {
      const quantized = quantizeVector(vectors[index]);
      cache.entries[keys.get(item.id)] = {
        text: item.text,
        scale: quantized.scale,
        vector: quantized.vector,
      };
    });
    await writeEdnAtomic(cachePath, cache);
    console.log(`Embedded ${Math.min(start + batch.length, missing.length)}/${missing.length}`);
  }
}

const vectors = entities.map((item) => dequantizeVector(cache.entries[keys.get(item.id)]));
const umapOpts = {
  nNeighbors: embeddingConfig.umap["n-neighbors"],
  nEpochs: embeddingConfig.umap["n-epochs"],
  minDist: embeddingConfig.umap["min-dist"],
  spread: embeddingConfig.umap.spread,
  randomState: embeddingConfig.umap["random-state"],
};
const { positions, parameters } = projectWithUmap(vectors, umapOpts);
const map = {
  version: 2,
  model: "EmbeddingGemma 2",
  "model-id": embeddingConfig.model,
  "onnx-model-id": embeddingConfig["onnx-model"],
  dimension: EMBEDDING_DIMENSION,
  dtype: EMBEDDING_DTYPE,
  "model-dtype": cache["model-dtype"],
  quantization: cache.quantization,
  prompt: cache.prompt,
  projection: "UMAP (3D, cosine), centered and L2-normalized onto a unit sphere",
  umap: {
    "n-components": parameters.nComponents,
    "n-neighbors": parameters.nNeighbors,
    "n-epochs": parameters.nEpochs,
    "min-dist": parameters.minDist,
    spread: parameters.spread,
    metric: parameters.metric,
    "random-state": parameters.randomState,
  },
  autoload: embeddingConfig.autoload,
  cache: "data/embedding-cache.edn",
  nodes: entities.map((item, index) => ({
    ...toMapNode(item, positions[index]),
    "embedding-hash": keys.get(item.id),
  })),
  links: buildLinks(entities, vectors),
};

await writeEdnAtomic(cachePath, cache);
await writeEdnAtomic(mapPath, map);
console.log(`Wrote ${map.nodes.length} nodes and ${map.links.length} links to data/embedding-map.edn`);
