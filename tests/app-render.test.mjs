import test from "node:test";
import assert from "node:assert/strict";
import { readFile } from "node:fs/promises";
import { parseEdn } from "../scripts/edn.mjs";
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

  // The heavy 3D viz (three.js background + Cosmograph graph) is code-split into
  // js/app/viz.js and fetched on demand via shadow.loader. jsdom has no WebGL and
  // cannot fetch it over the network, so we provide the module out-of-band: set the
  // stable (extern'd) hook so the app skips the network fetch, then eval viz.js from
  // disk so cv.cosmograph / cv.background register themselves. This is independent of
  // :advanced minification (no reliance on mangled internal names).
  window.__cvVizExternal = true;
  window.eval(bundle);
  window.eval(vizBundle);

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

  assert.deepEqual(requests.sort(), ["data/cv.generated.edn", "data/embedding-map.edn"]);
  assert.equal(document.querySelectorAll(".flip-card-front .company-logo-image").length, 8);
  assert.equal(document.querySelectorAll(".flip-card-back .company-logo-image").length, 8);
  assert.equal(document.querySelectorAll(".edu-banner-image").length, 3);
  assert.equal(document.querySelectorAll(".timeline-company").length, 8);
  assert.equal(document.querySelectorAll(".cert-card").length, 5);
  assert.equal(document.querySelectorAll(".prog-card").length, 9);
  assert.equal(document.querySelectorAll(".prog-card .prog-logo svg").length, 9);
  assert.equal(document.querySelectorAll(".skill-category .skill-logo svg").length, 4);
  assert.equal(document.querySelectorAll(".skill-bar-item").length, 10);
  assert.equal(document.querySelectorAll("#embedding-map").length, 1);
  assert.equal(document.querySelectorAll("#settings-button").length, 1);
  assert.ok(document.querySelector("#settings-button .nav-settings-icon svg"));
  assert.ok(document.querySelector(".nav-cta .nav-cta-icon svg"));
  assert.equal(document.querySelectorAll(".nav-cta .nav-cta-label").length, 1);
  assert.equal(document.querySelectorAll(".cosmograph-shell").length, 1);
  assert.ok(document.querySelector(".cosmograph-load"));
  assert.ok(!document.querySelector(".cosmograph-three-start"));
  assert.ok(document.querySelector(".graph-zoom-controls button[aria-label='Zoom in']"));
  assert.ok(document.querySelector(".graph-zoom-controls button[aria-label='Zoom out']"));
  assert.match(document.querySelector(".cosmograph-meta-note").textContent, /Three\.js/);
  const generated = parseEdn(await readFile(new URL("data/cv.generated.edn", root), "utf8"));
  const skillCategories = Object.entries(generated["skills-data"]);
  assert.equal(document.querySelectorAll("#skills .skills-layout").length, 1);
  assert.equal(document.querySelectorAll("#skills-carousel .skill-category").length, skillCategories.length);
  for (const [key, category] of skillCategories) {
    const firstTab = document.getElementById(`skill-tab-${key}-0`);
    assert.ok(firstTab, `Missing first tab for ${key}`);
    const card = firstTab.closest(".skill-category");
    const expectedTabs = category.sections.length + (category.subheader ? 1 : 0);
    assert.equal(card.querySelector(".skill-category-header .skill-category-subtitle"), null);
    assert.equal(card.querySelectorAll('[role="tab"]').length, expectedTabs);
    assert.equal(card.querySelectorAll('[role="tabpanel"]').length, expectedTabs);
    assert.equal(card.querySelectorAll('[role="tab"][aria-selected="true"]').length, 1);
    const visiblePanels = card.querySelectorAll('[role="tabpanel"]:not([hidden])');
    assert.equal(visiblePanels.length, 1);
    assert.ok(visiblePanels[0].textContent.trim().length > 0);
  }
  assert.equal(document.querySelectorAll("#about .carousel").length, 2);
  assert.equal(document.querySelectorAll("#about .about-grid, #about .lang-grid").length, 0);
  assert.equal(document.querySelectorAll("#about-carousel .about-card").length, generated["skills-data"].personality.sections.length);
  assert.equal(document.querySelectorAll("#languages-carousel .lang-card").length, generated["skills-data"].languages.sections.length);
  assert.equal(document.querySelectorAll(".carousel-track .carousel-nav").length, 0);
  for (const track of document.querySelectorAll(".carousel-track")) {
    assert.ok(track.nextElementSibling.classList.contains("carousel-controls"));
  }
  const expectedDetails = generated["work-desc"].reduce((n, w) => n + ((w["html-text"] || []).length), 0);
  assert.ok(expectedDetails > 0, "generated data contains work descriptions");
  assert.equal(document.querySelectorAll(".timeline-details li").length, expectedDetails);
  assert.equal(document.querySelectorAll(".flip-card").length, 8);
  assert.equal(document.querySelectorAll(".flip-card-front").length, 8);
  assert.equal(document.querySelectorAll(".flip-card-back").length, 8);
  assert.equal(document.querySelectorAll(".flip-hint").length, 8);
  assert.equal(document.querySelectorAll(".flip-toggle").length, 16);
  assert.equal(document.querySelectorAll(".nav-progress-bar").length, 1);
  for (const id of ["experience", "education", "certifications", "competencies", "skills", "programming", "embedding-map", "about", "contact"]) {
    assert.ok(document.getElementById(id), `Missing #${id}`);
  }
  assert.equal(document.title, "David Pham — Quantitative Analyst & Software Engineer");
  assert.deepEqual(errors, []);
  window.close();
});

test("mobile navigation hides the contact label without hiding icon wrappers", async () => {
  const css = await readFile(new URL("css/modern.css", root), "utf8");
  assert.doesNotMatch(css, /\.nav-cta span\s*\{/);
  assert.match(css, /\.nav-cta \.nav-cta-label\s*\{[^}]*display:\s*none;/);
  assert.match(css, /\.nav-settings-icon,\s*\.nav-cta-icon\s*\{[^}]*display:\s*inline-flex;/);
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
  assert.equal(document.querySelector('meta[name="color-scheme"]').content, "dark");
  assert.ok(document.querySelector("a.skip-link[href='#main-content']"));
  assert.equal(document.querySelector("nav.nav").getAttribute("aria-label"), "Primary");
  window.close();
});

test("skill tabs switch complete panels and support keyboard navigation", async () => {
  const { window, errors } = await bootApp();
  const { document } = window;
  const firstTab = document.getElementById("skill-tab-data-analysis-0");
  const secondTab = document.getElementById("skill-tab-data-analysis-1");
  const thirdTab = document.getElementById("skill-tab-data-analysis-2");
  const whyTab = document.getElementById("skill-tab-data-analysis-3");
  const firstPanel = document.getElementById("skill-panel-data-analysis-0");
  const secondPanel = document.getElementById("skill-panel-data-analysis-1");
  const thirdPanel = document.getElementById("skill-panel-data-analysis-2");
  const whyPanel = document.getElementById("skill-panel-data-analysis-3");

  assert.equal(firstTab.getAttribute("aria-selected"), "true");
  assert.equal(thirdTab.textContent, "ML");
  assert.equal(whyTab.textContent, "Why?");
  assert.equal(firstPanel.hidden, false);
  assert.equal(secondPanel.hidden, true);

  secondTab.click();
  await new Promise((resolve) => setTimeout(resolve, 50));
  assert.equal(secondTab.getAttribute("aria-selected"), "true");
  assert.equal(firstPanel.hidden, true);
  assert.equal(secondPanel.hidden, false);
  assert.ok(secondPanel.textContent.includes("second master"));

  secondTab.dispatchEvent(new window.KeyboardEvent("keydown", {
    key: "ArrowRight",
    bubbles: true,
    cancelable: true,
  }));
  await new Promise((resolve) => setTimeout(resolve, 50));
  assert.equal(thirdTab.getAttribute("aria-selected"), "true");
  assert.equal(secondPanel.hidden, true);
  assert.equal(thirdPanel.hidden, false);
  assert.equal(document.activeElement.id, thirdTab.id);
  assert.ok(thirdPanel.textContent.includes("Google TPUs"));
  assert.ok(thirdPanel.textContent.includes("cloud storage and computing"));

  thirdTab.dispatchEvent(new window.KeyboardEvent("keydown", {
    key: "ArrowRight",
    bubbles: true,
    cancelable: true,
  }));
  await new Promise((resolve) => setTimeout(resolve, 50));
  assert.equal(whyTab.getAttribute("aria-selected"), "true");
  assert.equal(thirdPanel.hidden, true);
  assert.equal(whyPanel.hidden, false);
  assert.equal(document.activeElement.id, whyTab.id);
  assert.ok(whyPanel.textContent.includes("creativity, ideas and theory"));
  assert.deepEqual(errors, []);
  window.close();
});

test("vertical wheel input scrolls carousels horizontally and releases at both ends", async () => {
  const { window } = await bootApp();
  const track = window.document.getElementById("about-carousel");
  Object.defineProperty(track, "clientWidth", { configurable: true, value: 600 });
  Object.defineProperty(track, "scrollWidth", { configurable: true, value: 1800 });

  const wheel = (init) => {
    const event = new window.WheelEvent("wheel", { bubbles: true, cancelable: true, ...init });
    track.dispatchEvent(event);
    return event;
  };

  track.scrollLeft = 0;
  assert.equal(wheel({ deltaY: 120 }).defaultPrevented, true);
  assert.equal(track.scrollLeft, 120);

  track.scrollLeft = 1200;
  assert.equal(wheel({ deltaY: 120 }).defaultPrevented, false);
  assert.equal(track.scrollLeft, 1200);
  assert.equal(wheel({ deltaY: -120 }).defaultPrevented, true);
  assert.equal(track.scrollLeft, 1080);

  track.scrollLeft = 0;
  assert.equal(wheel({ deltaY: -120 }).defaultPrevented, false);
  assert.equal(track.scrollLeft, 0);
  assert.equal(wheel({ deltaX: 120, deltaY: 0 }).defaultPrevented, false);
  assert.equal(track.scrollLeft, 0);
  window.close();
});
