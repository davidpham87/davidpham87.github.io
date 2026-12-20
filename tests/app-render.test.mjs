import test from "node:test";
import assert from "node:assert/strict";
import { readFile } from "node:fs/promises";
import { JSDOM } from "jsdom";

const root = new URL("../", import.meta.url);

async function bootApp() {
  const [html, bundle, vizBundle] = await Promise.all([
    readFile(new URL("index.html", root), "utf8"),
    readFile(new URL("js/app/main.js", root), "utf8"),
    readFile(new URL("js/app/viz.js", root), "utf8"),
  ]);

  // Strip the app script tag; the bundle is evaluated manually after mocks are in place.
  const shell = html.replace(/<script src="\/js\/app\/main\.js"><\/script>/, "");
  const dom = new JSDOM(shell, {
    url: "https://davidpham87.github.io/",
    runScripts: "outside-only",
    pretendToBeVisual: true,
  });
  const { window } = dom;

  // jsdom lacks these scheduling APIs that real browsers provide and that
  // re-frame (goog.async.nextTick) and React rely on.
  window.setImmediate = (fn, ...args) => setTimeout(() => fn(...args), 0);
  window.clearImmediate = (id) => clearTimeout(id);

  const requests = [];
  window.fetch = async (url) => {
    requests.push(String(url));
    try {
      const content = await readFile(new URL(String(url).replace(/^\//, ""), root), "utf8");
      return {
        ok: true,
        // Parse in the jsdom window's realm so cljs js->clj instanceof checks
        // (which run in that same realm) recognize the result as a plain object.
        json: async () => window.JSON.parse(content),
        text: async () => content,
      };
    } catch {
      return { ok: false, status: 404 };
    }
  };

  // Never fire: keeps the Cosmograph graph from autoloading (no WebGL in jsdom).
  window.IntersectionObserver = class {
    observe() {}
    unobserve() {}
    disconnect() {}
  };
  window.ResizeObserver = class {
    observe() {}
    unobserve() {}
    disconnect() {}
  };
  // Report reduced motion so the ThreeJS background stays disabled.
  window.matchMedia = (query) => ({
    matches: /prefers-reduced-motion/.test(query),
    media: query,
    addEventListener() {},
    removeEventListener() {},
    addListener() {},
    removeListener() {},
  });

  const errors = [];
  window.console.error = (...args) => errors.push(args);

  window.eval(bundle);

  // The heavy 3D viz (three.js background + Cosmograph graph) is code-split into
  // js/app/viz.js and fetched on demand via shadow.loader. jsdom has no WebGL and
  // cannot fetch it over the network, so serve it from disk through the loader and
  // neutralize the loader bookkeeping hooks (the module is eval'd manually here).
  // The loader is closure-scoped; reach it through the exposed $APP namespace.
  const loader =
    (window.$APP && window.$APP.cv && window.$APP.cv.viz && window.$APP.cv.viz["goog$module$shadow$loader"]) ||
    (window.shadow && window.shadow.loader);
  if (loader) {
    loader.set_load_start = () => {};
    loader.set_loaded = () => {};
    loader.load = () => {
      window.eval(vizBundle);
      return Promise.resolve();
    };
  }

  const deadline = Date.now() + 5000;
  while (
    (window.document.querySelectorAll(".timeline-company").length < 8 ||
      window.document.querySelectorAll(".cosmograph-shell").length < 1) &&
    Date.now() < deadline
  ) {
    await new Promise((resolve) => setTimeout(resolve, 25));
  }

  return { window, requests, errors };
}

test("compiled ClojureScript app renders every configured section from generated data", async () => {
  const { window, requests, errors } = await bootApp();
  const { document } = window;

  assert.deepEqual(requests.sort(), ["data/cv.generated.json", "data/embedding-map.json"]);
  assert.equal(document.querySelectorAll(".company-logo-image").length, 8);
  assert.equal(document.querySelectorAll(".edu-banner-image").length, 3);
  assert.equal(document.querySelectorAll(".timeline-company").length, 8);
  assert.equal(document.querySelectorAll(".cert-card").length, 5);
  assert.equal(document.querySelectorAll(".prog-card").length, 9);
  assert.equal(document.querySelectorAll(".skill-bar-item").length, 10);
  assert.equal(document.querySelectorAll("#embedding-map").length, 1);
  assert.equal(document.querySelectorAll("#settings-button").length, 1);
  assert.equal(document.querySelectorAll(".cosmograph-shell").length, 1);
  for (const id of ["experience", "education", "certifications", "competencies", "skills", "programming", "embedding-map", "about", "contact"]) {
    assert.ok(document.getElementById(id), `Missing #${id}`);
  }
  assert.equal(document.title, "David Pham — Quantitative Analyst & Software Engineer");
  assert.deepEqual(errors, []);
  window.close();
});

test("theme switching updates the root dataset and persists", async () => {
  const { window } = await bootApp();
  const { document } = window;

  assert.equal(document.documentElement.dataset.theme, "gemini");
  const radio = document.querySelector('input[name="cv-theme"][value="cyberpunk"]');
  assert.ok(radio, "cyberpunk theme option exists");
  radio.click();
  await new Promise((resolve) => setTimeout(resolve, 50));
  assert.equal(document.documentElement.dataset.theme, "cyberpunk");
  assert.equal(window.localStorage.getItem("cv-theme"), "cyberpunk");
  assert.equal(document.documentElement.style.colorScheme, "dark");
  window.close();
});
