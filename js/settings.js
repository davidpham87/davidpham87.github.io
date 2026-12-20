export const THEME_STORAGE_KEY = "cv-theme";

export const THEME_DETAILS = {
  gemini: {
    name: "Gemini",
    description: "Google-inspired tonal surfaces, expressive color, and rounded controls.",
  },
  apple: {
    name: "Apple",
    description: "Apple-inspired neutrals, system typography, and restrained translucency.",
  },
};

export function normalizeTheme(value, availableThemes = Object.keys(THEME_DETAILS)) {
  return availableThemes.includes(value) ? value : availableThemes[0] || "gemini";
}

export function storedTheme() {
  try {
    return window.localStorage.getItem(THEME_STORAGE_KEY);
  } catch {
    return null;
  }
}

export function applyTheme(theme, availableThemes) {
  const selected = normalizeTheme(theme, availableThemes);
  document.documentElement.dataset.theme = selected;
  document.documentElement.style.colorScheme = "light";
  try {
    window.localStorage.setItem(THEME_STORAGE_KEY, selected);
  } catch {
  }
  window.dispatchEvent(new CustomEvent("cv:themechange", { detail: { theme: selected } }));
  return selected;
}

function element(tag, className, text) {
  const node = document.createElement(tag);
  if (className) node.className = className;
  if (text != null) node.textContent = text;
  return node;
}

export function mountSettings(root, style = {}) {
  const availableThemes = Array.isArray(style["available-themes"])
    ? style["available-themes"].filter((theme) => THEME_DETAILS[theme])
    : Object.keys(THEME_DETAILS);
  const themes = availableThemes.length > 0 ? availableThemes : Object.keys(THEME_DETAILS);
  const settingsButton = document.getElementById("settings-button");
  if (!settingsButton) throw new Error("Settings button is unavailable");

  root.replaceChildren();
  const dialog = element("dialog", "settings-dialog");
  dialog.id = "settings-dialog";
  dialog.setAttribute("aria-labelledby", "settings-title");
  dialog.setAttribute("aria-describedby", "settings-description");

  const panel = element("div", "settings-panel");
  const header = element("div", "settings-header");
  const heading = element("div");
  heading.append(
    element("p", "settings-eyebrow", "Make it yours"),
    element("h2", "settings-title", "Appearance"),
  );
  heading.firstElementChild.id = "settings-eyebrow";
  heading.lastElementChild.id = "settings-title";
  const closeButton = element("button", "settings-close", "×");
  closeButton.type = "button";
  closeButton.setAttribute("aria-label", "Close appearance settings");
  header.append(heading, closeButton);
  panel.appendChild(header);
  panel.appendChild(element("p", "settings-description", "Choose a visual style. Your preference is saved on this device."));
  panel.lastElementChild.id = "settings-description";

  const fieldset = element("fieldset", "settings-options");
  const legend = element("legend", "settings-legend", "Interface theme");
  fieldset.appendChild(legend);
  const savedTheme = storedTheme();
  const preferredTheme = themes.includes(savedTheme)
    ? savedTheme
    : style.theme || document.documentElement.dataset.theme;
  const currentTheme = normalizeTheme(preferredTheme, themes);
  applyTheme(currentTheme, themes);

  for (const theme of themes) {
    const details = THEME_DETAILS[theme];
    const label = element("label", "settings-theme-option");
    label.dataset.themeOption = theme;
    const input = document.createElement("input");
    input.type = "radio";
    input.name = "cv-theme";
    input.value = theme;
    input.checked = theme === currentTheme;
    const swatch = element("span", `settings-swatch ${theme}`);
    swatch.setAttribute("aria-hidden", "true");
    swatch.append(element("span", "settings-swatch-surface"), element("span", "settings-swatch-accent"));
    const copy = element("span", "settings-theme-copy");
    copy.append(element("span", "settings-theme-name", details.name), element("span", "settings-theme-description", details.description));
    const indicator = element("span", "settings-radio-indicator");
    indicator.setAttribute("aria-hidden", "true");
    label.append(input, swatch, copy, indicator);
    fieldset.appendChild(label);
    input.addEventListener("change", () => {
      if (!input.checked) return;
      const selected = applyTheme(theme, themes);
      for (const option of fieldset.querySelectorAll("[data-theme-option]")) {
        option.classList.toggle("is-selected", option.dataset.themeOption === selected);
      }
      status.textContent = `${details.name} theme applied`;
    });
    label.classList.toggle("is-selected", input.checked);
  }
  panel.appendChild(fieldset);

  const footer = element("div", "settings-footer");
  const status = element("p", "settings-status");
  status.setAttribute("role", "status");
  status.setAttribute("aria-live", "polite");
  const doneButton = element("button", "btn btn-primary settings-done", "Done");
  doneButton.type = "button";
  footer.append(status, doneButton);
  panel.appendChild(footer);
  dialog.appendChild(panel);
  root.appendChild(dialog);

  settingsButton.setAttribute("aria-haspopup", "dialog");
  settingsButton.setAttribute("aria-controls", dialog.id);
  settingsButton.addEventListener("click", () => {
    if (typeof dialog.showModal === "function") dialog.showModal();
    else dialog.setAttribute("open", "");
  });
  closeButton.addEventListener("click", () => dialog.close());
  doneButton.addEventListener("click", () => dialog.close());
  dialog.addEventListener("click", (event) => {
    if (event.target !== dialog) return;
    const bounds = dialog.getBoundingClientRect();
    if (event.clientX < bounds.left || event.clientX > bounds.right || event.clientY < bounds.top || event.clientY > bounds.bottom) {
      dialog.close();
    }
  });

  return { dialog, applyTheme: (theme) => applyTheme(theme, themes) };
}
