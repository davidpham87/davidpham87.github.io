import { readFile, writeFile, rename } from "node:fs/promises";
import { join } from "node:path";
import { fileURLToPath } from "node:url";
import {
  MODEL_ID,
  SOURCE_MODEL_ID,
  EMBEDDING_DIMENSION,
  CLUSTERING_PREFIX,
  parseCsv,
  buildEntities,
  embeddingHash,
  normalizeVector,
  truncateAndNormalize,
  projectToSphere,
  buildLinks,
  toMapNode,
} from "./embedding-lib.mjs";

const root = fileURLToPath(new URL("../", import.meta.url));
const cachePath = join(root, "data/embedding-cache.json");
const mapPath = join(root, "data/embedding-map.json");
const force = process.argv.includes("--force");
const batchSize = 4;

async function readJson(path) {
  return JSON.parse(await readFile(join(root, path), "utf8"));
}

async function writeJsonAtomic(path, value) {
  const temporary = `${path}.tmp`;
  await writeFile(temporary, `${JSON.stringify(value, null, 2)}\n`);
  await rename(temporary, path);
}

async function readCache() {
  try {
    return JSON.parse(await readFile(cachePath, "utf8"));
  } catch (error) {
    if (error.code !== "ENOENT") throw error;
    return {
      version: 1,
      model: MODEL_ID,
      sourceModel: SOURCE_MODEL_ID,
      dimension: EMBEDDING_DIMENSION,
      dtype: "q4",
      prompt: CLUSTERING_PREFIX.trim(),
      entries: {},
    };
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

const [workXpText, workDesc, formalEdu, skillsData, progSkills, hardSkillsText, companies] = await Promise.all([
  readFile(join(root, "data/work_xp.csv"), "utf8"),
  readJson("data/work_desc.json"),
  readJson("data/formal_education.json"),
  readJson("data/skills.json"),
  readJson("data/programming_skills.json"),
  readFile(join(root, "data/hard_skills.csv"), "utf8"),
  readJson("data/companies.json"),
]);

const entities = buildEntities({
  workXp: parseCsv(workXpText),
  workDesc,
  formalEdu,
  skillsData,
  progSkills,
  hardSkills: parseCsv(hardSkillsText),
  companies,
});
const cache = await readCache();
if (cache.model !== MODEL_ID || cache.dimension !== EMBEDDING_DIMENSION) {
  throw new Error("Embedding cache metadata does not match the generator configuration");
}

const keys = new Map(entities.map((item) => [item.id, embeddingHash(item.text)]));
const missing = entities.filter((item) => force || !cache.entries[keys.get(item.id)]);
console.log(`${entities.length} entities: ${entities.length - missing.length} cached, ${missing.length} to embed`);

if (missing.length > 0) {
  const { tokenizer, model } = await loadTextModel();
  for (let start = 0; start < missing.length; start += batchSize) {
    const batch = missing.slice(start, start + batchSize);
    const vectors = await embedBatch(tokenizer, model, batch.map((item) => item.text));
    batch.forEach((item, index) => {
      const key = keys.get(item.id);
      cache.entries[key] = {
        text: item.text,
        vector: vectors[index].map((value) => Number(value.toFixed(7))),
      };
    });
    await writeJsonAtomic(cachePath, cache);
    console.log(`Embedded ${Math.min(start + batch.length, missing.length)}/${missing.length}`);
  }
}

const vectors = entities.map((item) => normalizeVector(cache.entries[keys.get(item.id)].vector));
const { positions, explainedVariance } = projectToSphere(vectors);
const map = {
  version: 1,
  model: "EmbeddingGemma 2",
  modelId: SOURCE_MODEL_ID,
  onnxModelId: MODEL_ID,
  dimension: EMBEDDING_DIMENSION,
  dtype: cache.dtype,
  prompt: cache.prompt,
  projection: "Three-component PCA, L2-normalized onto a unit sphere",
  explainedVariance: explainedVariance.map((value) => Number(value.toFixed(5))),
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
