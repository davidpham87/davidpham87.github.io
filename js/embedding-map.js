const TYPE_LABELS = {
  company: "Company",
  education: "Education",
  skill: "Skill",
};

const TYPE_COLORS = {
  company: "#818cf8",
  education: "#fbbf24",
  skill: "#2dd4bf",
};

function themeTypeColors() {
  const styles = getComputedStyle(document.documentElement);
  return Object.fromEntries(Object.entries(TYPE_COLORS).map(([type, fallback]) => [
    type,
    styles.getPropertyValue(`--embedding-${type}`).trim() || fallback,
  ]));
}

function normalizeSearch(value) {
  return String(value)
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "")
    .toLowerCase();
}

export function nodeMatches(node, filter = "all", query = "") {
  if (filter !== "all" && node.type !== filter) return false;
  const normalized = normalizeSearch(query.trim());
  if (!normalized) return true;
  return [node.label, node.fullName, node.group, node.description]
    .filter(Boolean)
    .some((value) => normalizeSearch(value).includes(normalized));
}

function element(tag, className, text) {
  const node = document.createElement(tag);
  if (className) node.className = className;
  if (text != null) node.textContent = text;
  return node;
}

function safeExternalUrl(value) {
  if (!value) return null;
  try {
    const url = new URL(value, window.location.href);
    return ["http:", "https:"].includes(url.protocol) ? url.href : null;
  } catch {
    return null;
  }
}

function roundedRect(context, x, y, width, height, radius) {
  if (typeof context.roundRect === "function") {
    context.beginPath();
    context.roundRect(x, y, width, height, radius);
    return;
  }
  context.fillRect(x, y, width, height);
}

export function mountEmbeddingMap(root, data, options = {}) {
  if (!data || !Array.isArray(data.nodes) || !Array.isArray(data.links)) {
    throw new Error("Invalid embedding map data");
  }

  const nodes = data.nodes;
  const nodeById = new Map(nodes.map((node) => [node.id, node]));
  const reducedMotion = window.matchMedia && window.matchMedia("(prefers-reduced-motion: reduce)").matches;
  const state = {
    filter: "all",
    query: "",
    selectedId: null,
    hoveredId: null,
    showLinks: true,
    autoRotate: !reducedMotion,
    loading: false,
    three: null,
  };

  root.replaceChildren();
  root.dataset.embeddingReady = "true";

  const shell = element("div", "embedding-shell");
  const meta = element("div", "embedding-meta");
  const metaLeft = element("div", "embedding-meta");
  metaLeft.style.marginBottom = "0";
  metaLeft.style.justifyContent = "flex-start";
  const cacheBadge = element("span", "embedding-cache-badge", `${data.model} · ${data.dimension}d ${String(data.dtype).toUpperCase()} · cached`);
  cacheBadge.title = `${data.modelId} embeddings are precomputed and stored in ${data.cache}`;
  const metaNote = element("span", "embedding-meta-note", "Precomputed · no model download");
  metaLeft.append(cacheBadge, metaNote);

  const legend = element("div", "embedding-legend");
  for (const [type, label] of [["company", "Companies"], ["education", "Education"], ["skill", "Skills"]]) {
    const item = element("span");
    item.append(element("span", `embedding-legend-dot ${type}`), document.createTextNode(label));
    legend.appendChild(item);
  }
  meta.append(metaLeft, legend);
  shell.appendChild(meta);

  const toolbar = element("div", "embedding-toolbar");
  const filters = element("div", "embedding-filters");
  filters.setAttribute("role", "group");
  filters.setAttribute("aria-label", "Filter nodes by type");
  const filterButtons = new Map();
  for (const [value, label] of [["all", "All"], ["company", "Companies"], ["education", "Education"], ["skill", "Skills"]]) {
    const button = element("button", "embedding-filter", label);
    button.type = "button";
    button.dataset.filter = value;
    button.setAttribute("aria-pressed", String(value === state.filter));
    button.addEventListener("click", () => applyFilters(value, state.query));
    filterButtons.set(value, button);
    filters.appendChild(button);
  }
  toolbar.appendChild(filters);

  const actions = element("div", "embedding-actions");
  const linksLabel = element("label", "embedding-toggle");
  const linksToggle = document.createElement("input");
  linksToggle.type = "checkbox";
  linksToggle.checked = state.showLinks;
  linksToggle.disabled = true;
  linksToggle.setAttribute("aria-label", "Show semantic links");
  linksToggle.addEventListener("change", () => {
    state.showLinks = linksToggle.checked;
    updateThreeVisibility();
  });
  linksLabel.append(linksToggle, document.createTextNode("Links"));
  actions.appendChild(linksLabel);

  const rotateButton = element("button", "embedding-action", "Auto-rotate");
  rotateButton.type = "button";
  rotateButton.disabled = true;
  rotateButton.setAttribute("aria-pressed", String(state.autoRotate));
  rotateButton.addEventListener("click", () => {
    if (!state.three) return;
    state.autoRotate = !state.autoRotate;
    state.three.controls.autoRotate = state.autoRotate;
    updateActionStates();
  });
  actions.appendChild(rotateButton);

  const resetButton = element("button", "embedding-action", "Reset view");
  resetButton.type = "button";
  resetButton.disabled = true;
  resetButton.addEventListener("click", () => {
    if (!state.three) return;
    state.three.camera.position.set(0, 0, 9.5);
    state.three.controls.target.set(0, 0, 0);
    state.three.controls.update();
  });
  actions.appendChild(resetButton);
  toolbar.appendChild(actions);
  shell.appendChild(toolbar);

  const layout = element("div", "embedding-layout");
  const visual = element("div", "embedding-visual");
  const canvasWrap = element("div", "embedding-canvas");
  const placeholder = element("div", "embedding-canvas-placeholder");
  placeholder.setAttribute("role", "status");
  const placeholderTitle = element("h3", null, "Explore the semantic sphere");
  const placeholderText = element("p", null, `${nodes.length} nodes and ${data.links.length} semantic links. Drag to rotate, scroll to zoom, and select a point for details.`);
  const loadButton = element("button", "btn btn-primary embedding-load", "Load interactive 3D map");
  loadButton.type = "button";
  const loadNote = element("small", null, options.autoload ? "Three.js loads near the viewport · embeddings are already cached" : "Three.js loads only on demand · embeddings are already cached");
  placeholder.append(placeholderTitle, placeholderText, loadButton, loadNote);
  const tooltip = element("div", "embedding-tooltip");
  tooltip.hidden = true;
  tooltip.setAttribute("role", "tooltip");
  canvasWrap.append(placeholder, tooltip);
  visual.appendChild(canvasWrap);
  layout.appendChild(visual);

  const sidebar = element("aside", "embedding-sidebar");
  sidebar.setAttribute("aria-label", "Embedding map nodes");
  const search = document.createElement("input");
  search.type = "search";
  search.className = "embedding-search-input";
  search.placeholder = "Find a company, school, or skill…";
  search.setAttribute("aria-label", "Search embedding nodes");
  search.addEventListener("input", () => applyFilters(state.filter, search.value));
  sidebar.appendChild(search);

  const details = element("div", "embedding-details");
  details.setAttribute("aria-live", "polite");
  sidebar.appendChild(details);
  const listCount = element("p", "embedding-list-count");
  sidebar.appendChild(listCount);
  const list = element("div", "embedding-list");
  sidebar.appendChild(list);
  layout.appendChild(sidebar);
  shell.appendChild(layout);

  const footnote = element("p", "embedding-footnote", `${data.dimension}-dimensional ${data.model} vectors, cached as signed ${data.dtype} and dequantized for cosine similarity → seeded three-component UMAP → L2 normalization onto a sphere. Nearby points suggest semantic similarity; the 3D projection is approximate.`);
  shell.appendChild(footnote);
  root.appendChild(shell);

  function filteredNodes() {
    return nodes.filter((node) => nodeMatches(node, state.filter, state.query));
  }

  function renderDetails() {
    details.replaceChildren();
    const node = nodeById.get(state.selectedId);
    if (!node) {
      const empty = element("div", "embedding-details-empty");
      empty.append(
        element("h3", null, "Select a node"),
        element("p", null, "Choose a point in the sphere or an item below to see its story and connections."),
      );
      details.appendChild(empty);
      return;
    }

    details.appendChild(element("span", "embedding-detail-type", TYPE_LABELS[node.type] || node.type));
    details.appendChild(element("h3", "embedding-detail-title", node.fullName || node.label));
    details.appendChild(element("p", "embedding-detail-group", node.group));
    details.appendChild(element("p", "embedding-detail-description", node.description));
    const url = safeExternalUrl(node.url);
    if (url) {
      const link = element("a", "embedding-detail-link", "Visit resource →");
      link.href = url;
      link.target = "_blank";
      link.rel = "noopener noreferrer";
      details.appendChild(link);
    }
  }

  function renderList() {
    const visible = filteredNodes();
    const scrollTop = list.scrollTop;
    list.replaceChildren();
    listCount.textContent = `${visible.length} of ${nodes.length} nodes`;
    if (visible.length === 0) {
      list.appendChild(element("p", "embedding-empty-list", "No nodes match this filter."));
      list.scrollTop = scrollTop;
      return;
    }
    for (const node of visible) {
      const button = element("button", "embedding-list-item");
      button.type = "button";
      button.dataset.nodeId = node.id;
      button.classList.toggle("is-selected", state.selectedId === node.id);
      button.setAttribute("aria-pressed", String(state.selectedId === node.id));
      const text = element("span");
      text.append(
        element("span", "embedding-list-label", node.label),
        element("span", "embedding-list-group", node.group),
      );
      button.append(element("span", `embedding-list-dot ${node.type}`), text);
      button.addEventListener("click", () => selectNode(node.id));
      list.appendChild(button);
    }
    list.scrollTop = scrollTop;
  }

  function selectNode(id) {
    state.selectedId = id;
    renderDetails();
    renderList();
    updateThreeVisibility();
  }

  function applyFilters(filter, query) {
    state.filter = filter;
    state.query = query;
    for (const [value, button] of filterButtons) {
      button.setAttribute("aria-pressed", String(value === filter));
    }
    const selected = nodeById.get(state.selectedId);
    if (selected && !nodeMatches(selected, filter, query)) state.selectedId = null;
    state.hoveredId = null;
    tooltip.hidden = true;
    renderDetails();
    renderList();
    updateThreeVisibility();
  }

  function updateActionStates() {
    const ready = Boolean(state.three);
    rotateButton.disabled = !ready;
    resetButton.disabled = !ready;
    linksToggle.disabled = !ready;
    rotateButton.setAttribute("aria-pressed", String(ready && state.autoRotate));
  }

  function updateThreeVisibility() {
    if (!state.three) return;
    const visibleIds = new Set(filteredNodes().map((node) => node.id));
    for (const item of state.three.nodeObjects) {
      const visible = visibleIds.has(item.node.id);
      const emphasized = state.selectedId === item.node.id || state.hoveredId === item.node.id;
      item.mesh.visible = visible;
      item.glow.visible = visible;
      item.label.visible = visible && (item.node.type !== "skill" || emphasized);
      item.labelBaseVisible = item.label.visible;
      const scale = item.baseSize * (state.selectedId === item.node.id ? 1.8 : state.hoveredId === item.node.id ? 1.45 : 1);
      item.mesh.scale.setScalar(scale);
    }
    for (const line of state.three.linkObjects) {
      line.visible = state.showLinks && visibleIds.has(line.userData.source) && visibleIds.has(line.userData.target);
    }
  }

  function makeGlowTexture(THREE, color) {
    const canvas = document.createElement("canvas");
    canvas.width = 128;
    canvas.height = 128;
    const context = canvas.getContext("2d");
    const gradient = context.createRadialGradient(64, 64, 0, 64, 64, 64);
    const hex = new THREE.Color(color).getHexString();
    gradient.addColorStop(0, `#${hex}cc`);
    gradient.addColorStop(0.25, `#${hex}66`);
    gradient.addColorStop(1, `#${hex}00`);
    context.fillStyle = gradient;
    context.fillRect(0, 0, 128, 128);
    return new THREE.CanvasTexture(canvas);
  }

  function makeLabelSprite(THREE, node, color) {
    const canvas = document.createElement("canvas");
    const context = canvas.getContext("2d");
    const font = "600 28px Inter, Arial, sans-serif";
    context.font = font;
    const width = Math.ceil(context.measureText(node.label).width) + 40;
    canvas.width = Math.max(96, width);
    canvas.height = 60;
    context.font = font;
    context.textAlign = "center";
    context.textBaseline = "middle";
    context.fillStyle = "rgba(2, 6, 23, 0.9)";
    context.strokeStyle = color;
    context.lineWidth = 2;
    roundedRect(context, 1, 1, canvas.width - 2, canvas.height - 2, 16);
    context.fill();
    context.stroke();
    context.fillStyle = "#ffffff";
    context.fillText(node.label, canvas.width / 2, canvas.height / 2 + 1);
    const texture = new THREE.CanvasTexture(canvas);
    texture.minFilter = THREE.LinearFilter;
    const material = new THREE.SpriteMaterial({
      map: texture,
      transparent: true,
      depthTest: false,
      depthWrite: false,
    });
    const sprite = new THREE.Sprite(material);
    const height = 0.34;
    sprite.scale.set(height * canvas.width / canvas.height, height, 1);
    sprite.renderOrder = 10;
    return sprite;
  }

  async function initializeThree() {
    if (state.loading || state.three) return;
    state.loading = true;
    loadButton.disabled = true;
    loadButton.textContent = "Loading Three.js…";
    placeholderText.textContent = "Loading the local 3D engine. No embedding model is being downloaded.";
    try {
      const [THREE, controlsModule] = await Promise.all([
        import("three"),
        import("three/addons/controls/OrbitControls.js"),
      ]);
      setupScene(THREE, controlsModule.OrbitControls);
    } catch (error) {
      console.error(error);
      if (state.three) state.three.renderer.setAnimationLoop(null);
      state.three = null;
      delete root.dataset.threeReady;
      updateActionStates();
      canvasWrap.classList.remove("is-loaded");
      canvasWrap.querySelectorAll("canvas").forEach((canvas) => canvas.remove());
      placeholderTitle.textContent = "The 3D view could not start";
      placeholderText.textContent = "Your browser may not support WebGL. The searchable node list below is still available.";
      loadButton.disabled = false;
      loadButton.textContent = "Try again";
    } finally {
      state.loading = false;
    }
  }

  function setupScene(THREE, OrbitControls) {
    const width = canvasWrap.clientWidth || 640;
    const height = canvasWrap.clientHeight || 540;
    const scene = new THREE.Scene();
    const colors = themeTypeColors();
    const camera = new THREE.PerspectiveCamera(42, width / height, 0.1, 100);
    camera.position.set(0, 0, 9.5);

    const renderer = new THREE.WebGLRenderer({ antialias: true, alpha: true, powerPreference: "low-power" });
    renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 2));
    renderer.setSize(width, height, false);
    renderer.outputColorSpace = THREE.SRGBColorSpace;
    renderer.domElement.className = "embedding-webgl";
    renderer.domElement.tabIndex = 0;
    renderer.domElement.setAttribute("role", "img");
    renderer.domElement.setAttribute("aria-label", "Interactive 3D embedding sphere. Use the searchable node list for keyboard access.");
    canvasWrap.appendChild(renderer.domElement);
    canvasWrap.classList.add("is-loaded");

    const controls = new OrbitControls(camera, renderer.domElement);
    controls.enableDamping = true;
    controls.dampingFactor = 0.06;
    controls.enablePan = false;
    controls.rotateSpeed = 0.55;
    controls.zoomSpeed = 0.7;
    controls.minDistance = 5.2;
    controls.maxDistance = 15;
    controls.autoRotate = state.autoRotate;
    controls.autoRotateSpeed = 0.55;
    controls.addEventListener("start", () => {
      if (!state.autoRotate) return;
      state.autoRotate = false;
      controls.autoRotate = false;
      updateActionStates();
    });

    const radius = 3.25;
    const sphere = new THREE.Mesh(
      new THREE.SphereGeometry(radius, 36, 24),
      new THREE.MeshBasicMaterial({
        color: new THREE.Color(colors.company),
        wireframe: true,
        transparent: true,
        opacity: 0.13,
        depthWrite: false,
      }),
    );
    scene.add(sphere);

    const nodeGroup = new THREE.Group();
    const linkGroup = new THREE.Group();
    scene.add(linkGroup, nodeGroup);
    const nodeGeometry = new THREE.SphereGeometry(1, 18, 18);
    const glowTextures = Object.fromEntries(
      Object.entries(colors).map(([type, color]) => [type, makeGlowTexture(THREE, color)]),
    );
    const nodeObjects = [];

    for (const node of nodes) {
      const position = new THREE.Vector3(...node.position).normalize().multiplyScalar(radius);
      const baseSize = node.type === "company" ? 0.105 : node.type === "education" ? 0.12 : 0.072;
      const material = new THREE.MeshBasicMaterial({ color: new THREE.Color(colors[node.type] || colors.skill) });
      const mesh = new THREE.Mesh(nodeGeometry, material);
      mesh.position.copy(position);
      mesh.scale.setScalar(baseSize);
      mesh.userData.nodeId = node.id;
      nodeGroup.add(mesh);

      const glow = new THREE.Sprite(new THREE.SpriteMaterial({
        map: glowTextures[node.type] || glowTextures.skill,
        transparent: true,
        opacity: 0.65,
        depthWrite: false,
        blending: THREE.AdditiveBlending,
      }));
      glow.position.copy(position);
      glow.scale.setScalar(baseSize * 6);
      nodeGroup.add(glow);

      const label = makeLabelSprite(THREE, node, colors[node.type] || colors.skill);
      label.position.copy(position).multiplyScalar(1.08);
      label.position.y += baseSize + 0.16;
      label.userData.normal = position.clone().normalize();
      nodeGroup.add(label);
      nodeObjects.push({ node, mesh, glow, label, baseSize, labelBaseVisible: false });
    }

    const linkObjects = [];
    for (const link of data.links) {
      const source = nodeById.get(link.source);
      const target = nodeById.get(link.target);
      if (!source || !target) continue;
      const start = new THREE.Vector3(...source.position).normalize().multiplyScalar(radius);
      const end = new THREE.Vector3(...target.position).normalize().multiplyScalar(radius);
      const geometry = new THREE.BufferGeometry().setFromPoints([start, end]);
      const material = new THREE.LineBasicMaterial({
        color: 0x94a3b8,
        transparent: true,
        opacity: 0.05 + Math.max(0, link.similarity) * 0.16,
        depthWrite: false,
      });
      const line = new THREE.Line(geometry, material);
      line.userData.source = link.source;
      line.userData.target = link.target;
      linkGroup.add(line);
      linkObjects.push(line);
    }

    state.three = { THREE, scene, camera, renderer, controls, sphere, nodeGroup, nodeObjects, linkObjects };
    root.dataset.threeReady = "true";
    updateActionStates();
    updateThreeVisibility();

    const raycaster = new THREE.Raycaster();
    const pointer = new THREE.Vector2();
    let pointerStart = null;

    function pickNode(event) {
      const rect = renderer.domElement.getBoundingClientRect();
      pointer.x = ((event.clientX - rect.left) / rect.width) * 2 - 1;
      pointer.y = -((event.clientY - rect.top) / rect.height) * 2 + 1;
      raycaster.setFromCamera(pointer, camera);
      const meshes = nodeObjects.filter((item) => item.mesh.visible).map((item) => item.mesh);
      const hits = raycaster.intersectObjects(meshes, false);
      return hits.length > 0 ? hits[0].object.userData.nodeId : null;
    }

    function showTooltip(event, id) {
      const node = nodeById.get(id);
      if (!node) {
        tooltip.hidden = true;
        return;
      }
      const rect = canvasWrap.getBoundingClientRect();
      tooltip.replaceChildren(
        element("strong", null, node.label),
        document.createTextNode(node.group),
      );
      tooltip.style.left = `${Math.max(8, Math.min(event.clientX - rect.left + 14, rect.width - 220))}px`;
      tooltip.style.top = `${Math.max(8, Math.min(event.clientY - rect.top + 14, rect.height - 90))}px`;
      tooltip.hidden = false;
    }

    renderer.domElement.addEventListener("pointerdown", (event) => {
      pointerStart = { x: event.clientX, y: event.clientY };
    });
    renderer.domElement.addEventListener("pointermove", (event) => {
      const id = pickNode(event);
      if (id !== state.hoveredId) {
        state.hoveredId = id;
        updateThreeVisibility();
      }
      renderer.domElement.style.cursor = id ? "pointer" : "grab";
      showTooltip(event, id);
    });
    renderer.domElement.addEventListener("pointerleave", () => {
      state.hoveredId = null;
      tooltip.hidden = true;
      updateThreeVisibility();
    });
    renderer.domElement.addEventListener("click", (event) => {
      if (pointerStart && Math.hypot(event.clientX - pointerStart.x, event.clientY - pointerStart.y) > 5) return;
      const id = pickNode(event);
      if (id) selectNode(id);
    });

    const resizeObserver = new ResizeObserver(() => {
      const nextWidth = canvasWrap.clientWidth;
      const nextHeight = canvasWrap.clientHeight;
      if (!nextWidth || !nextHeight) return;
      camera.aspect = nextWidth / nextHeight;
      camera.updateProjectionMatrix();
      renderer.setSize(nextWidth, nextHeight, false);
    });
    resizeObserver.observe(canvasWrap);

    const cameraDirection = new THREE.Vector3();
    const projected = new THREE.Vector3();

    function updateLabels() {
      const width = canvasWrap.clientWidth;
      const height = canvasWrap.clientHeight;
      const candidates = [];
      cameraDirection.copy(camera.position).normalize();

      for (const item of nodeObjects) {
        if (!item.labelBaseVisible) {
          item.label.visible = false;
          continue;
        }
        const emphasized = state.selectedId === item.node.id || state.hoveredId === item.node.id;
        const facing = item.label.userData.normal.dot(cameraDirection) > 0.02;
        if (!emphasized && !facing) {
          item.label.visible = false;
          continue;
        }

        projected.copy(item.label.position).project(camera);
        const distance = camera.position.distanceTo(item.label.position);
        const worldHeight = 2 * Math.tan(THREE.MathUtils.degToRad(camera.fov * 0.5)) * distance;
        const pixelsPerUnit = height / worldHeight;
        const labelWidth = item.label.scale.x * pixelsPerUnit;
        const labelHeight = item.label.scale.y * pixelsPerUnit;
        const x = (projected.x * 0.5 + 0.5) * width;
        const y = (-projected.y * 0.5 + 0.5) * height;
        if (projected.z < -1 || projected.z > 1 || x + labelWidth / 2 < 0 || x - labelWidth / 2 > width || y + labelHeight / 2 < 0 || y - labelHeight / 2 > height) {
          item.label.visible = false;
          continue;
        }
        candidates.push({
          item,
          emphasized,
          rect: {
            left: x - labelWidth / 2,
            right: x + labelWidth / 2,
            top: y - labelHeight / 2,
            bottom: y + labelHeight / 2,
          },
        });
      }

      candidates.sort((left, right) => Number(right.emphasized) - Number(left.emphasized));
      const accepted = [];
      const padding = 8;
      for (const candidate of candidates) {
        const rect = candidate.rect;
        const collides = accepted.some((other) => !(
          rect.right + padding < other.left ||
          rect.left - padding > other.right ||
          rect.bottom + padding < other.top ||
          rect.top - padding > other.bottom
        ));
        candidate.item.label.visible = !collides;
        if (!collides) accepted.push(rect);
      }
    }

    renderer.setAnimationLoop(() => {
      if (document.hidden) return;
      controls.update();
      updateLabels();
      renderer.render(scene, camera);
    });
  }

  function refreshTheme() {
    if (!state.three) return;
    const { THREE, sphere, nodeGroup, nodeObjects } = state.three;
    const colors = themeTypeColors();
    sphere.material.color.set(colors.company);
    for (const item of nodeObjects) {
      const color = colors[item.node.type] || colors.skill;
      item.mesh.material.color.set(color);
      item.glow.material.map.dispose();
      item.glow.material.map = makeGlowTexture(THREE, color);
      item.glow.material.needsUpdate = true;
      const label = makeLabelSprite(THREE, item.node, color);
      label.position.copy(item.label.position);
      label.scale.copy(item.label.scale);
      label.userData.normal = item.label.userData.normal.clone();
      label.visible = item.label.visible;
      nodeGroup.remove(item.label);
      item.label.material.map.dispose();
      item.label.material.dispose();
      nodeGroup.add(label);
      item.label = label;
    }
    updateThreeVisibility();
  }

  let viewportObserver = null;
  loadButton.addEventListener("click", initializeThree);
  window.addEventListener("cv:themechange", refreshTheme);
  if (options.autoload && "IntersectionObserver" in window) {
    viewportObserver = new IntersectionObserver((entries) => {
      if (!entries.some((entry) => entry.isIntersecting)) return;
      viewportObserver.disconnect();
      viewportObserver = null;
      initializeThree();
    }, { rootMargin: "360px 0px" });
    viewportObserver.observe(root);
  }
  renderDetails();
  renderList();
  updateActionStates();
  return {
    root,
    selectNode,
    applyFilters,
    initializeThree,
    destroy() {
      if (viewportObserver) viewportObserver.disconnect();
      window.removeEventListener("cv:themechange", refreshTheme);
      if (state.three) state.three.renderer.setAnimationLoop(null);
    },
  };
}
