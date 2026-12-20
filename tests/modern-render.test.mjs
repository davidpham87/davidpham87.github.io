import test from "node:test";
import assert from "node:assert/strict";
import { readFile } from "node:fs/promises";

function createDom() {
  const elements = [];
  let app;

  function makeElement(tag) {
    const node = {
      tagName: tag.toUpperCase(),
      children: [],
      attributes: {},
      style: {},
      dataset: {},
      parentNode: null,
      classList: {
        values: new Set(),
        add(...names) { names.forEach((name) => this.values.add(name)); },
        remove(...names) { names.forEach((name) => this.values.delete(name)); },
        contains(name) { return this.values.has(name); },
        toggle(name, force) {
          if (force === undefined) {
            if (this.values.has(name)) this.values.delete(name);
            else this.values.add(name);
          } else if (force) this.values.add(name);
          else this.values.delete(name);
        },
      },
      set className(value) {
        this.classList.values = new Set(String(value).split(/\s+/).filter(Boolean));
      },
      get className() {
        return Array.from(this.classList.values).join(" ");
      },
      set textContent(value) {
        this._text = String(value);
        this.children = [];
      },
      get textContent() {
        return this._text || "";
      },
      set innerHTML(value) {
        this._html = String(value);
        this.children = [];
      },
      get innerHTML() {
        return this._html || "";
      },
      set id(value) { this.attributes.id = String(value); },
      get id() { return this.attributes.id || ""; },
      setAttribute(name, value) { this.attributes[name] = String(value); },
      getAttribute(name) { return this.attributes[name]; },
      appendChild(child) {
        child.parentNode = this;
        this.children.push(child);
        return child;
      },
      remove() {
        if (!this.parentNode) return;
        this.parentNode.children = this.parentNode.children.filter((child) => child !== this);
        this.parentNode = null;
      },
      addEventListener() {},
      querySelector() { return null; },
      querySelectorAll() { return []; },
    };
    elements.push(node);
    return node;
  }

  app = makeElement("div");
  app.attributes.id = "app";

  const document = {
    readyState: "complete",
    title: "",
    createElement: makeElement,
    getElementById(id) { return id === "app" ? app : null; },
    querySelectorAll() { return []; },
    addEventListener() {},
  };

  return { document, elements, app };
}

test("modern page renders every configured section from generated data only", async () => {
  const { document, elements } = createDom();
  const errors = [];
  const requests = [];
  const originalError = console.error;
  console.error = (...args) => errors.push(args);

  globalThis.document = document;
  globalThis.IntersectionObserver = class {
    observe() {}
    unobserve() {}
  };
  globalThis.fetch = async (url) => {
    requests.push(String(url));
    try {
      const content = await readFile(new URL(`../${String(url).replace(/^\//, "")}`, import.meta.url), "utf8");
      return {
        ok: true,
        json: async () => JSON.parse(content),
        text: async () => content,
      };
    } catch {
      return { ok: false, status: 404 };
    }
  };

  try {
    const source = await readFile(new URL("../js/modern.js", import.meta.url), "utf8");
    eval(source);
    const deadline = Date.now() + 1000;
    while (elements.filter((node) => node.classList.contains("company-logo-image")).length < 8 && Date.now() < deadline) {
      await new Promise((resolve) => setTimeout(resolve, 10));
    }

    assert.deepEqual(requests.sort(), ["data/cv.generated.json", "data/embedding-map.json"]);
    assert.equal(elements.filter((node) => node.classList.contains("company-logo-image")).length, 8);
    assert.equal(elements.filter((node) => node.classList.contains("edu-banner-image")).length, 3);
    assert.equal(elements.filter((node) => node.classList.contains("timeline-company")).length, 8);
    assert.equal(elements.filter((node) => node.classList.contains("cert-card")).length, 5);
    assert.equal(elements.filter((node) => node.classList.contains("prog-card")).length, 9);
    assert.equal(elements.filter((node) => node.classList.contains("skill-bar-item")).length, 10);
    assert.equal(elements.filter((node) => node.classList.contains("embedding-map")).length, 1);
    assert.equal(elements.filter((node) => node.attributes.id === "settings-button").length, 1);
    const sectionIds = elements.map((node) => node.attributes.id).filter(Boolean);
    for (const id of ["experience", "education", "certifications", "competencies", "skills", "programming", "embedding-map", "about", "contact"]) {
      assert.ok(sectionIds.includes(id), `Missing #${id}`);
    }
    assert.equal(document.title, "David Pham — Quantitative Analyst & Software Engineer");
    assert.deepEqual(errors, []);
  } finally {
    console.error = originalError;
    delete globalThis.document;
    delete globalThis.IntersectionObserver;
    delete globalThis.fetch;
  }
});
