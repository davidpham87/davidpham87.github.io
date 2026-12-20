import { readFile, writeFile, rename, mkdir } from "node:fs/promises";
import { dirname, resolve } from "node:path";
import { compileCv, toJsonLd, buildEmbeddingEntities } from "./cv-schema.mjs";

function argument(name, fallback) {
  const index = process.argv.indexOf(`--${name}`);
  return index >= 0 && process.argv[index + 1] ? process.argv[index + 1] : fallback;
}

const configPath = resolve(argument("config", "data/cv.config.json"));
const outDir = resolve(argument("out-dir", "data"));
const config = JSON.parse(await readFile(configPath, "utf8"));
const view = compileCv(config);
const jsonLd = toJsonLd(config);
const entities = buildEmbeddingEntities(view);

async function writeJsonAtomic(path, value) {
  await mkdir(dirname(path), { recursive: true });
  const temporary = `${path}.tmp`;
  await writeFile(temporary, `${JSON.stringify(value, null, 2)}\n`);
  await rename(temporary, path);
}

await writeJsonAtomic(resolve(outDir, "cv.generated.json"), view);
await writeJsonAtomic(resolve(outDir, "cv.jsonld"), jsonLd);
console.log(`Generated ${resolve(outDir, "cv.generated.json")}`);
console.log(`Generated ${resolve(outDir, "cv.jsonld")}`);
console.log(`${view.workXp.length} roles, ${view.formalEdu.length} degrees, ${view.continuingEdu.length} credentials, ${entities.length} embedding entities`);
