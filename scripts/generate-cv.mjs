import { readFile, writeFile, rename, mkdir } from "node:fs/promises";
import { dirname, resolve } from "node:path";
import { compileCv, toJsonLd, buildEmbeddingEntities } from "./cv-schema.mjs";
import { parseEdn, toEdn } from "./edn.mjs";

function argument(name, fallback) {
  const index = process.argv.indexOf(`--${name}`);
  return index >= 0 && process.argv[index + 1] ? process.argv[index + 1] : fallback;
}

const configPath = resolve(argument("config", "data/cv.config.edn"));
const outDir = resolve(argument("out-dir", "data"));
const raw = await readFile(configPath, "utf8");
const config = configPath.endsWith(".edn") ? parseEdn(raw) : JSON.parse(raw);
const view = compileCv(config);
const jsonLd = toJsonLd(config);
const entities = buildEmbeddingEntities(view);

async function writeAtomic(path, content) {
  await mkdir(dirname(path), { recursive: true });
  const temporary = `${path}.tmp`;
  await writeFile(temporary, content);
  await rename(temporary, path);
}

await writeAtomic(resolve(outDir, "cv.generated.edn"), `${toEdn(view)}\n`);
await writeAtomic(resolve(outDir, "cv.jsonld"), `${JSON.stringify(jsonLd, null, 2)}\n`);
console.log(`Generated ${resolve(outDir, "cv.generated.edn")}`);
console.log(`Generated ${resolve(outDir, "cv.jsonld")}`);
console.log(`${view["work-xp"].length} roles, ${view["formal-edu"].length} degrees, ${view["continuing-edu"].length} credentials, ${entities.length} embedding entities`);
