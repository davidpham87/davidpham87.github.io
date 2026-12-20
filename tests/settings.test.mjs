import test from "node:test";
import assert from "node:assert/strict";
import { THEME_STORAGE_KEY, normalizeTheme, storedTheme, applyTheme } from "../js/settings.js";

test("theme normalization accepts configured themes and falls back safely", () => {
  assert.equal(normalizeTheme("gemini", ["gemini", "apple"]), "gemini");
  assert.equal(normalizeTheme("apple", ["gemini", "apple"]), "apple");
  assert.equal(normalizeTheme("unknown", ["gemini", "apple"]), "gemini");
  assert.equal(normalizeTheme("gemini", ["apple", "gemini"]), "gemini");
  assert.equal(normalizeTheme("unknown", ["apple", "gemini"]), "apple");
});

test("theme application updates the root, persists locally, and emits a change event", () => {
  const originalWindow = globalThis.window;
  const originalDocument = globalThis.document;
  const originalCustomEvent = globalThis.CustomEvent;
  const values = new Map();
  const events = [];
  globalThis.window = {
    localStorage: {
      getItem(key) { return values.get(key) || null; },
      setItem(key, value) { values.set(key, value); },
    },
    dispatchEvent(event) { events.push(event); },
  };
  globalThis.document = { documentElement: { dataset: {}, style: {} } };
  globalThis.CustomEvent = class {
    constructor(type, options) {
      this.type = type;
      this.detail = options.detail;
    }
  };

  try {
    assert.equal(storedTheme(), null);
    assert.equal(applyTheme("apple", ["gemini", "apple"]), "apple");
    assert.equal(document.documentElement.dataset.theme, "apple");
    assert.equal(document.documentElement.style.colorScheme, "light");
    assert.equal(values.get(THEME_STORAGE_KEY), "apple");
    assert.equal(storedTheme(), "apple");
    assert.equal(events.length, 1);
    assert.equal(events[0].type, "cv:themechange");
    assert.deepEqual(events[0].detail, { theme: "apple" });
    assert.equal(applyTheme("invalid", ["gemini", "apple"]), "gemini");
    assert.equal(values.get(THEME_STORAGE_KEY), "gemini");
  } finally {
    if (originalWindow === undefined) delete globalThis.window;
    else globalThis.window = originalWindow;
    if (originalDocument === undefined) delete globalThis.document;
    else globalThis.document = originalDocument;
    if (originalCustomEvent === undefined) delete globalThis.CustomEvent;
    else globalThis.CustomEvent = originalCustomEvent;
  }
});
