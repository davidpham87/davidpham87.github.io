myOnlineCv
==========

Online CV built with ClojureScript (re-frame + Reagent), compiled with shadow-cljs, and styled with modern CSS. All active page content is generated from `data/cv.config.json`.

Run locally
-----------

The site is a static bundle; the compiled app is committed at `js/app/main.js`. To serve it:

```bash
python3 -m http.server 8000 --bind 127.0.0.1
```

Open `http://127.0.0.1:8000`.

Developing (ClojureScript)
--------------------------

The frontend lives in `src/cv/` and is compiled with shadow-cljs (Reagent + re-frame). A JVM (Java 11+) and Node are required to build.

```bash
npm install
npx shadow-cljs watch app        # hot-reloading dev build
npx shadow-cljs release app      # production bundle -> js/app/main.js (committed)
```

- `cv.core` boots the app, mounts Reagent, and starts the background animation.
- `cv.events` / `cv.subs` / `cv.db` hold the re-frame state (data loading, theme, graph selection).
- `cv.views` / `cv.sections` / `cv.ui` are the Reagent components for each section.
- `cv.cosmograph` / `cv.embedding-three` render the interactive Three.js spherical embedding graph (orbit, scroll/pinch/button/keyboard zoom).
- `cv.background` is the Three.js animated background (floating wireframe geometry + particles).
- `cv.theme` / `cv.rich-text` / `cv.util` are pure logic, covered by `cljs.test` node tests.

A babashka REPL/helpers are available for quick data inspection and syntax checks:

```bash
bb scripts/inspect_data.bb       # print the generated data shapes
bb scripts/read_check.bb src/cv/*.cljs   # fast reader/paren check without a full compile
```

CV config and generation
------------------------

`data/cv.config.json` is the single content source. It uses easy-Cv-style namespaced records, stable UUIDs, and UUID organization references. The generator validates the config and writes:

- `data/cv.generated.json`: the site view model, including section order, hero content, roles, education, credentials, skills, style, and embedding settings.
- `data/cv.jsonld`: a Schema.org `Person` with `OrganizationRole`, `EducationalOrganization`, and `EducationalOccupationalCredential` relationships compatible with easy-Cv. `knowsAbout` remains an array of strings for easy-Cv compatibility; rich skill display fields stay in the config.

```bash
npm install
npm run generate
```

To generate another config without changing the checked-in output:

```bash
npm run generate -- --config /path/to/cv.config.json --out-dir /tmp/cv-output
```

`npm run build` regenerates the CV and produces the production ClojureScript bundle. It does not recompute embeddings.

Appearance settings
-------------------

Five visually distinct themes are available from the settings dialog in the navigation; the choice is applied live and saved in `localStorage` under `cv-theme` (an early document initializer prevents a theme flash on reload):

- **Gemini** — light, Google-inspired tonal surfaces and rounded controls (default).
- **Apple** — neutral system typography and subtle translucency.
- **Cyberpunk** — dark background, neon cyan/magenta glow, monospace type, sharp edges.
- **Mono** — stark black-and-white brutalism with hard offset shadows.
- **Sunset** — warm dark gradients with orange/purple/pink highlights.

Embedding map
-------------

The embedding section renders 49 companies, degrees, credentials, and skills as an interactive spherical 3D graph using Three.js with orbit, scroll/pinch/button/keyboard zoom. Embeddings are generated offline with `google/embeddinggemma-2` through its ONNX export and Transformers.js:

- Text-only q4 model with vision and audio encoders disabled.
- Recommended `task: clustering` instruction prefix.
- Normalized 256-dimensional Matryoshka embeddings.
- Symmetric per-vector signed-int8 caching (`scale = maxAbs / 127`, values from `-127` to `127`), followed by dequantization and normalization for cosine similarity.
- Deterministic three-component UMAP with cosine distance and seeded randomness, centered and normalized onto a unit sphere for the 3D positions.
- Nearest-neighbor semantic links computed from cosine similarity.

`data/embedding-cache.json` caches vectors by a SHA-256 hash of the model, dimension, quantization, prompt, and source text. `data/embedding-map.json` contains only display nodes, projected positions, links, and metadata, so visitors never download the embedding model. The graph auto-loads when it approaches the viewport, with manual load, zoom in/out, and reset controls.

```bash
npm run embeddings          # Compute only new or changed texts
npm run embeddings -- --force
```

Checks
------

```bash
npm test         # cljs.test node tests + release build + node/jsdom suite
npm run check    # syntax checks + full test pipeline
```

The suite validates config references and generation, easy-Cv-compatible JSON-LD, int8 ranges and scales, deterministic UMAP positions, local assets, theme logic (cljs.test), rich-text/markup handling, graph node filtering, and full rendering of the compiled app from generated data (jsdom smoke test).

Fonts and logos
---------------

Inter and JetBrains Mono are self-hosted in `fonts/`; their licenses are included beside the font files. Company logos are stored locally in `images/companies/` and remain trademarks of their respective owners. Education images render as full-card banners.
