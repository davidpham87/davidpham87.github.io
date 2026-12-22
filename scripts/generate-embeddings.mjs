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

const root = fileURLToPath(new URL("../", import.meta.url));
const cachePath = join(root, "data/embedding-cache.json");
const mapPath = join(root, "data/embedding-map.json");
const force = process.argv.includes("--force");
const batchSize = 4;

function argument(name, fallback) {
  const index = process.argv.indexOf(`--${name}`);
  return index >= 0 && process.argv[index + 1] ? process.argv[index + 1] : fallback;
}

async function writeJsonAtomic(path, value) {
  const temporary = `${path}.tmp`;
  await writeFile(temporary, `${JSON.stringify(value, null, 2)}\n`);
  await rename(temporary, path);
}

function freshCache() {
  return {
    version: 2,
    model: MODEL_ID,
    sourceModel: SOURCE_MODEL_ID,
    dimension: EMBEDDING_DIMENSION,
    dtype: EMBEDDING_DTYPE,
    modelDtype: "q4",
    quantization: "symmetric-per-vector",
    prompt: CLUSTERING_PREFIX.trim(),
    entries: {},
  };
}

async function readCache() {
  try {
    const cache = JSON.parse(await readFile(cachePath, "utf8"));
    if (
      cache.version === 2 &&
      cache.model === MODEL_ID &&
      cache.sourceModel === SOURCE_MODEL_ID &&
      cache.dimension === EMBEDDING_DIMENSION &&
      cache.dtype === EMBEDDING_DTYPE &&
      cache.modelDtype === "q4" &&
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

const configPath = resolve(root, argument("config", "data/cv.config.json"));
const config = JSON.parse(await readFile(configPath, "utf8"));
const view = compileCv(config);
const embeddingConfig = config["cv/embedding"];
if (embeddingConfig.model !== SOURCE_MODEL_ID || embeddingConfig.onnxModel !== MODEL_ID) {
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
    await writeJsonAtomic(cachePath, cache);
    console.log(`Embedded ${Math.min(start + batch.length, missing.length)}/${missing.length}`);
  }
}

const vectors = entities.map((item) => dequantizeVector(cache.entries[keys.get(item.id)]));
const { positions, parameters } = projectWithUmap(vectors, embeddingConfig.umap);
const map = {
  version: 2,
  model: "EmbeddingGemma 2",
  modelId: embeddingConfig.model,
  onnxModelId: embeddingConfig.onnxModel,
  dimension: EMBEDDING_DIMENSION,
  dtype: EMBEDDING_DTYPE,
  modelDtype: cache.modelDtype,
  quantization: cache.quantization,
  prompt: cache.prompt,
  projection: "UMAP (3D, cosine), centered and L2-normalized onto a unit sphere",
  umap: parameters,
  autoload: embeddingConfig.autoload,
  cache: "data/embedding-cache.json",
  nodes: entities.map((item, index) => ({
    ...toMapNode(item, positions[index]),
    embeddingHash: keys.get(item.id),
  })),
  links: buildLinks(entities, vectors),
};

await writeJsonAtomic(cachePath, cache);
await writeJsonAtomic(mapPath, map);
console.log(`Wrote ${map.nodes.length} nodes and ${map.links.length} links to data/embedding-map.json`);
