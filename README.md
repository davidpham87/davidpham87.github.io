myOnlineCv
==========

Online CV built with semantic HTML, modern CSS, and vanilla JavaScript. Content is loaded from the files in `data/`.

Run locally
-----------

```bash
python3 -m http.server 8000 --bind 127.0.0.1
```

Open `http://127.0.0.1:8000`.

Checks
------

```bash
npm install
npm run check
```

Embedding map
-------------

The Three.js section displays companies, education, and skills on a sphere. Embeddings are generated offline with `google/embeddinggemma-2` through its ONNX export and Transformers.js:

- Text-only q4 model with vision and audio encoders disabled.
- Recommended `task: clustering` instruction prefix.
- Normalized 128-dimensional Matryoshka embeddings.
- Deterministic three-component PCA projection, normalized onto a unit sphere.
- Nearest-neighbor semantic links computed from cosine similarity.

`data/embedding-cache.json` caches vectors by a SHA-256 hash of the model, dimension, prompt, and source text. `data/embedding-map.json` contains only the display nodes, projected positions, and links, so visitors never download the embedding model.

```bash
npm run embeddings          # Compute only new or changed texts
npm run embeddings -- --force
```

Three.js vendor files
---------------------

Three.js and OrbitControls are served locally and loaded only when the visitor starts the 3D view.

```bash
npm run sync-vendor
```

The Three.js license is in `js/vendor/THREE-LICENSE.txt`.

Fonts and logos
---------------

Inter and JetBrains Mono are self-hosted in `fonts/`; their licenses are included beside the font files. Company logos are stored locally in `images/companies/` and remain trademarks of their respective owners.
