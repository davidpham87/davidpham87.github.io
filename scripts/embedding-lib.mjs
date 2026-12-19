import { createHash } from "node:crypto";

export const MODEL_ID = "onnx-community/embeddinggemma-2-ONNX";
export const SOURCE_MODEL_ID = "google/embeddinggemma-2";
export const EMBEDDING_DIMENSION = 128;
export const CLUSTERING_PREFIX = "task: clustering | query: ";

export function parseCsv(text) {
  const rows = [];
  let row = [];
  let field = "";
  let quoted = false;

  for (let index = 0; index < text.length; index += 1) {
    const character = text[index];
    if (quoted) {
      if (character === '"') {
        if (text[index + 1] === '"') {
          field += '"';
          index += 1;
        } else {
          quoted = false;
        }
      } else {
        field += character;
      }
    } else if (character === '"') {
      quoted = true;
    } else if (character === ",") {
      row.push(field);
      field = "";
    } else if (character === "\n" || character === "\r") {
      if (character === "\r" && text[index + 1] === "\n") index += 1;
      row.push(field);
      field = "";
      if (row.length > 1 || row[0] !== "") rows.push(row);
      row = [];
    } else {
      field += character;
    }
  }

  if (field !== "" || row.length > 0) {
    row.push(field);
    rows.push(row);
  }
  if (rows.length === 0) return [];

  const headers = rows[0].map((header) => header.trim());
  return rows.slice(1).map((values) => Object.fromEntries(
    headers.map((header, index) => [header, (values[index] || "").trim()]),
  ));
}

export function stripMarkup(value) {
  return String(value || "")
    .replace(/\[([^\]]+)\]\([^)]+\)/g, "$1")
    .replace(/<br\s*\/?>/gi, " ")
    .replace(/<[^>]+>/g, " ")
    .replace(/[*_`]/g, "")
    .replace(/\s+/g, " ")
    .trim();
}

export function slugify(value) {
  return String(value)
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "")
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, "-")
    .replace(/^-|-$/g, "");
}

function entity(id, label, type, group, description, text, extra = {}) {
  return { id, label, type, group, description: stripMarkup(description), text: stripMarkup(text), ...extra };
}

export function buildEntities({ workXp, workDesc, formalEdu, skillsData, progSkills, hardSkills, companies }) {
  const descriptions = Object.fromEntries(workDesc.map((item) => [item.company, item["html-text"] || []]));
  const entities = [];

  for (const job of workXp) {
    const company = companies[job.company] || {};
    const details = descriptions[job.company] || [];
    const description = [job["job-dsc"], job["gain-skills"], ...details].filter(Boolean).join(". ");
    entities.push(entity(
      `company:${slugify(job.company)}`,
      company.shortName || job.company,
      "company",
      "Professional experience",
      description,
      `${job.company}. ${description}`,
      { url: job.website || null, logo: company.logo || null, fullName: job.company },
    ));
  }

  for (const education of formalEdu) {
    const description = [education.degree, ...(education.description || [])].filter(Boolean).join(". ");
    entities.push(entity(
      `education:${slugify(education.name)}`,
      education.name,
      "education",
      "Education",
      description,
      `${education.name}. ${description}`,
      { url: education.website || null, image: education.media || null, fullName: education.name },
    ));
  }

  for (const [key, category] of Object.entries(skillsData)) {
    for (const section of category.sections || []) {
      const description = section.description;
      entities.push(entity(
        `skill:${slugify(key)}:${slugify(section.section)}`,
        section.section,
        "skill",
        category.title,
        description,
        `${category.title}. ${section.section}. ${description}`,
      ));
    }
  }

  for (const skill of progSkills.nodes || []) {
    const description = [
      skill.projects,
      skill.packages ? `Packages: ${skill.packages}` : null,
      skill.level,
    ].filter(Boolean).join(". ") || `Experience with ${skill.name}.`;
    entities.push(entity(
      `skill:programming:${slugify(skill.name)}`,
      skill.name,
      "skill",
      "Programming",
      description,
      `Programming language ${skill.name}. ${description}`,
      { url: skill.levelUrl || null },
    ));
  }

  const hardSkillGroups = {
    personality: "Personality",
    languages: "Communication",
    "software-engineering": "Software Engineering",
    "data-analysis": "Data Analysis",
  };
  for (const skill of hardSkills) {
    const group = hardSkillGroups[skill.section] || skill.section;
    entities.push(entity(
      `skill:competency:${slugify(skill.subject)}`,
      skill.subject,
      "skill",
      group,
      skill.desc,
      `${group}. ${skill.subject}. ${skill.desc}`,
      { level: Number(skill.level) || null },
    ));
  }

  const ids = new Set();
  for (const item of entities) {
    if (ids.has(item.id)) throw new Error(`Duplicate entity id: ${item.id}`);
    ids.add(item.id);
    if (!item.text) throw new Error(`Missing embedding text: ${item.id}`);
  }
  return entities;
}

export function embeddingHash(text, model = MODEL_ID, dimension = EMBEDDING_DIMENSION) {
  return createHash("sha256")
    .update(JSON.stringify([model, dimension, CLUSTERING_PREFIX, text]))
    .digest("hex");
}

export function normalizeVector(vector) {
  const values = Array.from(vector, Number);
  if (values.length === 0 || values.some((value) => !Number.isFinite(value))) {
    throw new Error("Embedding contains invalid values");
  }
  const norm = Math.hypot(...values);
  if (norm === 0) throw new Error("Cannot normalize a zero vector");
  return values.map((value) => value / norm);
}

export function truncateAndNormalize(vector, dimension = EMBEDDING_DIMENSION) {
  if (vector.length < dimension) throw new Error(`Expected at least ${dimension} dimensions`);
  return normalizeVector(vector.slice(0, dimension));
}

function dot(left, right) {
  let result = 0;
  for (let index = 0; index < left.length; index += 1) result += left[index] * right[index];
  return result;
}

function deterministicVector(dimension, component) {
  return normalizeVector(Array.from({ length: dimension }, (_, index) => (
    Math.sin((index + 1) * (component + 1) * 0.731) +
    Math.cos((index + 1) * (component + 2) * 0.377)
  )));
}

export function projectToSphere(vectors) {
  if (vectors.length < 4) throw new Error("At least four embeddings are required");
  const dimension = vectors[0].length;
  if (vectors.some((vector) => vector.length !== dimension)) throw new Error("Inconsistent embedding dimensions");

  const count = vectors.length;
  const mean = Array(dimension).fill(0);
  for (const vector of vectors) {
    for (let index = 0; index < dimension; index += 1) mean[index] += vector[index] / count;
  }
  const centered = vectors.map((vector) => vector.map((value, index) => value - mean[index]));
  let covariance = Array.from({ length: dimension }, () => Array(dimension).fill(0));
  for (const row of centered) {
    for (let left = 0; left < dimension; left += 1) {
      for (let right = left; right < dimension; right += 1) {
        covariance[left][right] += row[left] * row[right] / count;
      }
    }
  }
  for (let left = 0; left < dimension; left += 1) {
    for (let right = 0; right < left; right += 1) covariance[left][right] = covariance[right][left];
  }

  const totalVariance = covariance.reduce((sum, row, index) => sum + row[index], 0);
  const components = [];
  const variances = [];

  for (let component = 0; component < 3; component += 1) {
    let vector = deterministicVector(dimension, component);
    for (let iteration = 0; iteration < 300; iteration += 1) {
      const next = Array(dimension).fill(0);
      for (let row = 0; row < dimension; row += 1) {
        for (let column = 0; column < dimension; column += 1) {
          next[row] += covariance[row][column] * vector[column];
        }
      }
      for (const previous of components) {
        const projection = dot(next, previous);
        for (let index = 0; index < dimension; index += 1) next[index] -= projection * previous[index];
      }
      const norm = Math.hypot(...next);
      if (norm < 1e-12) break;
      for (let index = 0; index < dimension; index += 1) next[index] /= norm;
      const change = Math.hypot(...next.map((value, index) => value - vector[index]));
      vector = next;
      if (change < 1e-10) break;
    }

    const variance = Math.max(0, dot(vector, covariance.map((row) => dot(row, vector))));
    components.push(vector);
    variances.push(variance);
    for (let row = 0; row < dimension; row += 1) {
      for (let column = 0; column < dimension; column += 1) {
        covariance[row][column] -= variance * vector[row] * vector[column];
      }
    }
  }

  const positions = centered.map((row, rowIndex) => {
    const projected = components.map((component) => dot(row, component));
    const norm = Math.hypot(...projected);
    if (norm < 1e-12) return normalizeVector(vectors[rowIndex].slice(0, 3));
    return projected.map((value) => value / norm);
  });

  return {
    positions,
    explainedVariance: variances.map((value) => totalVariance > 0 ? value / totalVariance : 0),
  };
}

export function buildLinks(entities, vectors, nearest = 2) {
  const links = new Map();
  for (let source = 0; source < entities.length; source += 1) {
    const candidates = [];
    for (let target = 0; target < entities.length; target += 1) {
      if (source === target) continue;
      candidates.push({ source, target, similarity: dot(vectors[source], vectors[target]) });
    }
    candidates.sort((left, right) => right.similarity - left.similarity);
    for (const candidate of candidates.slice(0, nearest)) {
      const first = Math.min(candidate.source, candidate.target);
      const second = Math.max(candidate.source, candidate.target);
      const key = `${first}:${second}`;
      const existing = links.get(key);
      if (!existing || candidate.similarity > existing.similarity) links.set(key, candidate);
    }
  }
  return Array.from(links.values())
    .map((link) => ({
      source: entities[link.source].id,
      target: entities[link.target].id,
      similarity: Number(link.similarity.toFixed(4)),
    }))
    .sort((left, right) => right.similarity - left.similarity);
}

export function toMapNode(item, position) {
  const { text, ...node } = item;
  return {
    ...node,
    description: node.description.replace(/\.{2,}/g, "."),
    position: position.map((value) => Number(value.toFixed(6))),
  };
}
