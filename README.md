myOnlineCv
==========

Online CV built with semantic HTML, modern CSS, and vanilla JavaScript. All active page content is generated from `data/cv.config.json`.

Run locally
-----------

```bash
python3 -m http.server 8000 --bind 127.0.0.1
```

Open `http://127.0.0.1:8000`.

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

`npm run build` regenerates the CV and syncs the local Three.js vendor files. It does not recompute embeddings.

Appearance settings
-------------------

The default is a light Gemini/Antigravity-inspired theme with Google-style tonal surfaces, rounded controls, and restrained gradient accents. The settings button in the navigation opens an accessible dialog with an Apple-inspired alternative using system fonts, quiet neutrals, and subtle translucency. The choice is applied live and saved in `localStorage` under `cv-theme`; an early document initializer prevents a theme flash on reload.

Embedding map
-------------

The Three.js section displays 49 companies, degrees, credentials, and skills on a sphere. Embeddings are generated offline with `google/embeddinggemma-2` through its ONNX export and Transformers.js:

- Text-only q4 model with vision and audio encoders disabled.
- Recommended `task: clustering` instruction prefix.
- Normalized 256-dimensional Matryoshka embeddings.
- Symmetric per-vector signed-int8 caching (`scale = maxAbs / 127`, values from `-127` to `127`), followed by dequantization and normalization for cosine similarity.
- Deterministic three-component UMAP with cosine distance and seeded randomness, normalized onto a unit sphere. Neighbors, epochs, distance, spread, and seed are configured in `cv/embedding.umap`.
- Nearest-neighbor semantic links computed from cosine similarity.

`data/embedding-cache.json` caches vectors by a SHA-256 hash of the model, dimension, quantization, prompt, and source text. `data/embedding-map.json` contains only display nodes, projected positions, links, and metadata, so visitors never download the embedding model. Three.js auto-loads when the map approaches the viewport; a manual load button remains available as a fallback.

```bash
npm run embeddings          # Compute only new or changed texts
npm run embeddings -- --force
```

Checks
------

```bash
npm test
npm run check
```

The suite validates config references and generation, easy-Cv-compatible JSON-LD, int8 ranges and scales, deterministic UMAP positions, local assets, settings behavior, and rendering from generated data.

Three.js vendor files
---------------------

Three.js and OrbitControls are served locally through the import map in `index.html`.

```bash
npm run sync-vendor
```

The Three.js license is in `js/vendor/THREE-LICENSE.txt`.

Fonts and logos
---------------

Inter and JetBrains Mono are self-hosted in `fonts/`; their licenses are included beside the font files. Company logos are stored locally in `images/companies/` and remain trademarks of their respective owners. Education images render as full-card banners.
