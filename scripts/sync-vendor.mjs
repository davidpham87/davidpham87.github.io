import { mkdir, copyFile } from "node:fs/promises";
import { join } from "node:path";
import { fileURLToPath } from "node:url";
import { build } from "esbuild";

const root = fileURLToPath(new URL("../", import.meta.url));
const vendor = join(root, "js/vendor");
await mkdir(join(vendor, "addons/controls"), { recursive: true });

await build({
  entryPoints: [join(root, "node_modules/three/build/three.module.js")],
  outfile: join(vendor, "three.module.min.js"),
  bundle: true,
  minify: true,
  format: "esm",
  legalComments: "inline",
});

await build({
  entryPoints: [join(root, "node_modules/three/examples/jsm/controls/OrbitControls.js")],
  outfile: join(vendor, "addons/controls/OrbitControls.js"),
  bundle: true,
  minify: true,
  format: "esm",
  external: ["three"],
  legalComments: "inline",
});

await copyFile(join(root, "node_modules/three/LICENSE"), join(vendor, "THREE-LICENSE.txt"));
console.log("Synced minified Three.js and OrbitControls");
