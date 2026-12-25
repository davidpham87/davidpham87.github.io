import { slugify, stripMarkup } from "./text-utils.mjs";

const DATE_PATTERN = /^\d{4}(-\d{2}(-\d{2})?)?$/;
const HISTORY_TYPES = new Set(["work", "education", "credential", "volunteer"]);

function requireCondition(condition, message, errors) {
  if (!condition) errors.push(message);
}

function validateBaseFields(config, errors) {
  requireCondition(typeof config["cv/id"] === "string" && config["cv/id"].length > 0, "cv/id is required", errors);
  requireCondition(typeof config["cv/title"] === "string" && config["cv/title"].length > 0, "cv/title is required", errors);
  requireCondition(Number.isInteger(config["cv/schema-version"]) && config["cv/schema-version"] > 0, "cv/schema-version must be a positive integer", errors);
  requireCondition(config["cv/person"] && typeof config["cv/person"]["person/name"] === "string", "cv/person.person/name is required", errors);
  requireCondition(config["cv/person"] && typeof config["cv/person"]["person/email"] === "string", "cv/person.person/email is required", errors);
  const style = config["cv/style"];
  requireCondition(style && typeof style.theme === "string", "cv/style.theme is required", errors);
  requireCondition(style && typeof style.layout === "string", "cv/style.layout is required", errors);
  requireCondition(style && style.font && typeof style.font === "object", "cv/style.font is required", errors);
  requireCondition(style && Array.isArray(style["available-themes"]) && style["available-themes"].includes(style.theme), "Default theme must be listed in cv/style.available-themes", errors);
  for (const key of ["cv/organizations", "cv/history", "cv/skills", "cv/sections", "cv/section-order"]) {
    requireCondition(Array.isArray(config[key]), `${key} must be an array`, errors);
  }
}

function validateEmbedding(embedding, errors) {
  requireCondition(embedding && embedding.dimension === 256, "cv/embedding.dimension must be 256", errors);
  requireCondition(embedding && embedding.dtype === "int8", "cv/embedding.dtype must be int8", errors);
  requireCondition(embedding && embedding.projection === "umap", "cv/embedding.projection must be umap", errors);
  requireCondition(embedding && typeof embedding.autoload === "boolean", "cv/embedding.autoload must be boolean", errors);
  requireCondition(embedding && embedding.umap && embedding.umap["n-components"] === 3, "UMAP must project to three components", errors);
  requireCondition(embedding && embedding.umap && embedding.umap.metric === "cosine", "UMAP metric must be cosine", errors);
  requireCondition(embedding && embedding.umap && Number.isInteger(embedding.umap["random-state"]), "UMAP random-state must be an integer", errors);
}

function validateRefs(config, errors) {
  const ids = new Set();
  for (const collection of ["cv/organizations", "cv/history", "cv/skills", "cv/sections"]) {
    for (const item of config[collection]) {
      requireCondition(typeof item["item/uuid"] === "string" && item["item/uuid"].length > 0, `${collection} item is missing item/uuid`, errors);
      requireCondition(!ids.has(item["item/uuid"]), `Duplicate item/uuid: ${item["item/uuid"]}`, errors);
      ids.add(item["item/uuid"]);
    }
  }
  const orgIds = new Set(config["cv/organizations"].map((org) => org["item/uuid"]));
  for (const org of config["cv/organizations"]) {
    requireCondition(typeof org["org/name"] === "string" && org["org/name"].length > 0, `Organization ${org["item/uuid"]} is missing org/name`, errors);
    requireCondition(typeof org["org/type"] === "string", `Organization ${org["item/uuid"]} is missing org/type`, errors);
  }
  for (const item of config["cv/history"]) {
    requireCondition(HISTORY_TYPES.has(item["history/type"]), `Unsupported history/type: ${item["history/type"]}`, errors);
    requireCondition(orgIds.has(item["history/organization"]), `History ${item["item/uuid"]} has an unknown organization reference`, errors);
    requireCondition(typeof item["history/title"] === "string" && item["history/title"].length > 0, `History ${item["item/uuid"]} is missing history/title`, errors);
    requireCondition(DATE_PATTERN.test(item["history/start-date"] || ""), `History ${item["item/uuid"]} has an invalid start date`, errors);
    requireCondition(!item["history/end-date"] || DATE_PATTERN.test(item["history/end-date"]), `History ${item["item/uuid"]} has an invalid end date`, errors);
  }
  for (const skill of config["cv/skills"]) {
    requireCondition(typeof skill["skill/name"] === "string" && skill["skill/name"].length > 0, `Skill ${skill["item/uuid"]} is missing skill/name`, errors);
    requireCondition(typeof skill["skill/category"] === "string", `Skill ${skill["item/uuid"]} is missing skill/category`, errors);
    requireCondition(typeof skill["skill/description"] === "string", `Skill ${skill["item/uuid"]} is missing skill/description`, errors);
  }
  const sectionIds = new Set(config["cv/sections"].map((s) => s["section/id"]));
  const ordered = new Set();
  for (const id of config["cv/section-order"]) {
    requireCondition(sectionIds.has(id), `Unknown section in cv/section-order: ${id}`, errors);
    requireCondition(!ordered.has(id), `Duplicate section in cv/section-order: ${id}`, errors);
    ordered.add(id);
  }
}

export function validateConfig(config) {
  const errors = [];
  requireCondition(config && typeof config === "object", "Config must be an object", errors);
  if (errors.length) throw new Error(errors.join("\n"));
  validateBaseFields(config, errors);
  if (errors.length) throw new Error(`Invalid CV config:\n- ${errors.join("\n- ")}`);
  validateRefs(config, errors);
  validateEmbedding(config["cv/embedding"], errors);
  if (errors.length) throw new Error(`Invalid CV config:\n- ${errors.join("\n- ")}`);
  return true;
}

function formatDate(value) {
  if (!value) return "";
  const parts = value.split("-");
  if (parts.length === 1) return parts[0];
  if (parts.length === 2) return `${parts[1]}.${parts[0]}`;
  return `${parts[2]}.${parts[1]}.${parts[0]}`;
}

function dateRange(item) {
  return `${formatDate(item["history/start-date"])} - ${formatDate(item["history/end-date"])}`.trim();
}

function year(value) {
  return value ? Number(value.slice(0, 4)) : null;
}

function cleanJoin(parts, separator = ". ") {
  const unique = Array.from(new Set(parts.filter(Boolean).map(String)));
  return stripMarkup(unique.join(separator)).replace(/\.{2,}/g, ".").trim();
}

function compileWork(history, orgByUuid) {
  const work = history.filter((item) => item["history/type"] === "work");
  const workXp = work.map((item) => {
    const org = orgByUuid.get(item["history/organization"]);
    return {
      company: org["org/name"],
      "job-dsc": item["history/title"],
      "job-date": dateRange(item),
      "gain-skills": (item["history/skills"] || []).join(", ") || item["history/description"] || "",
      location: item["history/location"] || org["org/location"] || "",
      website: org["org/url"] || "",
    };
  });
  const workDesc = work.map((item) => ({
    company: orgByUuid.get(item["history/organization"])["org/name"],
    "html-text": item["history/highlights"] || [],
  }));
  const companies = Object.fromEntries(work.map((item) => {
    const org = orgByUuid.get(item["history/organization"]);
    return [org["org/name"], {
      "short-name": org["org/short-name"] || org["org/name"],
      logo: org["org/logo"] || null,
    }];
  }));
  return { "work-xp": workXp, "work-desc": workDesc, companies };
}

function compileEducation(history, orgByUuid) {
  const formalEdu = history.filter((i) => i["history/type"] === "education").map((item) => {
    const org = orgByUuid.get(item["history/organization"]);
    return {
      degree: item["history/title"],
      description: item["history/highlights"] || [],
      gpa: item["history/gpa"] || item["history/description"] || "",
      grades: item["history/grades"] || [],
      "graduation-date": year(item["history/end-date"] || item["history/start-date"]),
      key: org["org/id"],
      location: item["history/location"] || org["org/location"] || "",
      media: item["history/image"] || org["org/image"] || null,
      name: org["org/name"],
      website: item["history/website"] || org["org/url"] || null,
    };
  });
  const continuingEdu = history.filter((i) => i["history/type"] === "credential").map((item) => {
    const org = orgByUuid.get(item["history/organization"]);
    return {
      description: item["history/highlights"] || [],
      grades: item["history/grades"] || [],
      "graduation-date": year(item["history/end-date"] || item["history/start-date"]),
      key: item["history/id"],
      name: item["history/title"],
      plateform: item["history/platform"] || org["org/name"],
      "verification-link": item["history/verification-url"] || null,
      website: item["history/website"] || org["org/url"] || null,
    };
  });
  return { "formal-edu": formalEdu, "continuing-edu": continuingEdu };
}

function compileSkills(config) {
  const skills = config["cv/skills"];
  const skillsData = Object.fromEntries(
    Object.entries(config["cv/skill-categories"] || {}).map(([cat, meta]) => [cat, {
      title: meta["skill-category/title"],
      subheader: meta["skill-category/subheader"],
      sections: skills
        .filter((s) => s["skill/category"] === cat && s["skill/kind"] === "expertise")
        .map((s) => ({ section: s["skill/name"], description: s["skill/description"] })),
    }]),
  );
  const progNodes = skills.filter((s) => s["skill/kind"] === "programming").map((s) => ({
    name: s["skill/name"],
    xp: s["skill/years"] || 0,
    value: s["skill/value"] || 0,
    packages: s["skill/packages"] || null,
    projects: s["skill/projects"] || null,
    level: s["skill/level"] || null,
    "level-url": s["skill/url"] || null,
  }));
  const hardSkills = skills.filter((s) => s["skill/kind"] === "competency").map((s) => ({
    subject: s["skill/name"],
    level: String(s["skill/level"] || 0),
    desc: s["skill/description"],
    section: s["skill/group"] || s["skill/category"],
  }));
  return { "skills-data": skillsData, "prog-skills": { nodes: progNodes }, "hard-skills": hardSkills };
}

export function compileCv(config) {
  validateConfig(config);
  const orgByUuid = new Map(config["cv/organizations"].map((org) => [org["item/uuid"], org]));
  const person = config["cv/person"];
  const names = person["person/name"].trim().split(/\s+/);
  const sections = Object.fromEntries(config["cv/sections"].map((s) => [s["section/id"], {
    eyebrow: s["section/eyebrow"],
    title: s["section/title"],
    subtitle: s["section/subtitle"],
    "nav-label": s["section/nav-label"] || null,
  }]));
  return {
    person: {
      name: person["person/name"],
      "first-name": names[0],
      "last-name": names.slice(1).join(" "),
      "job-title": person["person/job-title"],
      email: person["person/email"],
      website: person["person/website"],
      summary: person["person/summary"],
      location: person["person/location"],
      links: person["person/links"] || [],
    },
    hero: config["cv/hero"] || {},
    ...compileWork(config["cv/history"], orgByUuid),
    ...compileEducation(config["cv/history"], orgByUuid),
    ...compileSkills(config),
    sections,
    "section-order": config["cv/section-order"],
    style: config["cv/style"],
    embedding: config["cv/embedding"],
    config,
  };
}

function organizationJsonLd(org, type = "Organization") {
  const result = { "@type": type, name: org["org/name"] };
  if (org["org/url"]) result.url = org["org/url"];
  if (org["org/location"]) result.location = org["org/location"];
  if (org["org/logo"]) result.logo = org["org/logo"];
  return result;
}

export function toJsonLd(config) {
  validateConfig(config);
  const person = config["cv/person"];
  const orgByUuid = new Map(config["cv/organizations"].map((org) => [org["item/uuid"], org]));
  const history = config["cv/history"];
  const work = history.filter((item) => item["history/type"] === "work");
  const education = history.filter((item) => ["education", "credential"].includes(item["history/type"]));
  const alumni = Array.from(new Map(
    education.filter((i) => i["history/type"] === "education").map((item) => {
      const org = orgByUuid.get(item["history/organization"]);
      return [org["item/uuid"], organizationJsonLd(org, "EducationalOrganization")];
    }),
  ).values());
  return {
    "@context": "https://schema.org",
    "@type": "Person",
    name: person["person/name"],
    jobTitle: person["person/job-title"],
    email: person["person/email"],
    url: person["person/website"],
    description: person["person/summary"],
    address: { "@type": "PostalAddress", addressLocality: person["person/location"] },
    sameAs: (person["person/links"] || [])
      .map((link) => (typeof link === "string" ? link : link && link.url))
      .filter((url) => /^https?:\/\//.test(url)),
    knowsAbout: config["cv/skills"].map((skill) => skill["skill/name"]),
    worksFor: work.map((item) => {
      const org = orgByUuid.get(item["history/organization"]);
      const role = {
        "@type": "OrganizationRole",
        roleName: item["history/title"],
        startDate: item["history/start-date"],
        description: cleanJoin([item["history/description"], ...(item["history/highlights"] || []), (item["history/skills"] || []).join(", ")]),
        worksFor: organizationJsonLd(org),
      };
      if (item["history/end-date"]) role.endDate = item["history/end-date"];
      return role;
    }),
    alumniOf: alumni,
    hasCredential: education.map((item) => {
      const org = orgByUuid.get(item["history/organization"]);
      const credential = {
        "@type": "EducationalOccupationalCredential",
        credentialCategory: item["history/title"],
        about: cleanJoin([item["history/description"], ...(item["history/highlights"] || []), item["history/gpa"]]),
        startDate: item["history/start-date"],
        recognizedBy: organizationJsonLd(org, "EducationalOrganization"),
      };
      if (item["history/end-date"]) credential.endDate = item["history/end-date"];
      if (item["history/image"]) credential.image = item["history/image"];
      if (item["history/website"] || org["org/url"]) credential.url = item["history/website"] || org["org/url"];
      if (item["history/verification-url"]) credential.sameAs = item["history/verification-url"];
      return credential;
    }),
  };
}

function embeddingEntity(id, label, type, group, description, text, extra = {}) {
  return { id, label, type, group, description: stripMarkup(description), text: stripMarkup(text), ...extra };
}

function uniqueEntityId(seen, baseId, fallbackSuffix) {
  if (!seen.has(baseId)) {
    seen.add(baseId);
    return baseId;
  }
  const alt = `${baseId}:${slugify(fallbackSuffix || "item")}`;
  if (!seen.has(alt)) {
    seen.add(alt);
    return alt;
  }
  let idx = 2;
  while (seen.has(`${alt}-${idx}`)) idx += 1;
  const finalId = `${alt}-${idx}`;
  seen.add(finalId);
  return finalId;
}

const COMPETENCY_GROUPS = {
  personality: "Personality",
  languages: "Communication",
  "software-engineering": "Software Engineering",
  "data-analysis": "Data Analysis",
};

export function buildEmbeddingEntities(view) {
  const entities = [];
  const seenIds = new Set();
  const workDesc = view["work-desc"] || [];
  view["work-xp"].forEach((job, idx) => {
    const company = view.companies[job.company] || {};
    const details = (workDesc[idx] && workDesc[idx].company === job.company
      ? workDesc[idx]["html-text"]
      : []) || [];
    const description = cleanJoin([job["job-dsc"], job["gain-skills"], ...details]);
    const id = uniqueEntityId(seenIds, `company:${slugify(job.company)}`, job["job-dsc"]);
    entities.push(embeddingEntity(
      id,
      company["short-name"] || job.company,
      "company",
      "Professional experience",
      description,
      `${job.company}. ${description}`,
      { url: job.website || null, logo: company.logo || null, "full-name": job.company },
    ));
  });
  for (const education of view["formal-edu"]) {
    const description = cleanJoin([education.degree, ...(education.description || []), education.gpa]);
    const id = uniqueEntityId(seenIds, `education:${slugify(education.name)}`, education.degree);
    entities.push(embeddingEntity(
      id,
      education.name,
      "education",
      "Education",
      description,
      `${education.name}. ${description}`,
      { url: education.website || null, image: education.media || null, "full-name": education.name },
    ));
  }
  for (const credential of view["continuing-edu"]) {
    const description = cleanJoin([credential.name, credential.plateform, ...(credential.description || [])]);
    entities.push(embeddingEntity(
      `education:${slugify(credential.key)}`,
      credential.name,
      "education",
      "Certifications",
      description,
      `${credential.plateform}. ${description}`,
      { url: credential.website || null, "verification-url": credential["verification-link"] || null, "full-name": credential.name },
    ));
  }
  for (const [key, category] of Object.entries(view["skills-data"])) {
    for (const section of category.sections || []) {
      entities.push(embeddingEntity(
        `skill:${slugify(key)}:${slugify(section.section)}`,
        section.section,
        "skill",
        category.title,
        section.description,
        `${category.title}. ${section.section}. ${section.description}`,
      ));
    }
  }
  for (const skill of view["prog-skills"].nodes || []) {
    const description = cleanJoin([skill.projects, skill.packages ? `Packages: ${skill.packages}` : null, skill.level]) || `Experience with ${skill.name}.`;
    entities.push(embeddingEntity(
      `skill:programming:${slugify(skill.name)}`,
      skill.name,
      "skill",
      "Programming",
      description,
      `Programming language ${skill.name}. ${description}`,
      { url: skill["level-url"] || null },
    ));
  }
  for (const skill of view["hard-skills"]) {
    const group = COMPETENCY_GROUPS[skill.section] || skill.section;
    entities.push(embeddingEntity(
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
    if (ids.has(item.id)) throw new Error(`Duplicate embedding entity id: ${item.id}`);
    if (!item.text || !item.description) throw new Error(`Missing embedding content: ${item.id}`);
    ids.add(item.id);
  }
  return entities;
}
