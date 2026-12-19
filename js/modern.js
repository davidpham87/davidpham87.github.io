/* ==========================================================================
   Modern CV — Data loading & rendering
   ========================================================================== */

(function () {
  "use strict";

  /* ---------- Utilities ---------- */

  function el(tag, className, text) {
    const node = document.createElement(tag);
    if (className) node.className = className;
    if (text != null) node.textContent = text;
    return node;
  }

  function escapeHtml(str) {
    return String(str)
      .replace(/&/g, "&amp;")
      .replace(/</g, "&lt;")
      .replace(/>/g, "&gt;")
      .replace(/"/g, "&quot;");
  }

  // Convert lightweight markup in data strings to safe HTML.
  // Supports: [text](url), *italic*, **bold**, `code`, newlines, - bullets
  function richText(str) {
    if (!str) return "";
    let s = escapeHtml(str);

    // Links: [text](url)
    s = s.replace(/\[([^\]]+)\]\(([^)]+)\)/g, function (_, text, url) {
      const safeUrl = escapeHtml(url.trim());
      return '<a href="' + safeUrl + '" target="_blank" rel="noopener noreferrer">' + text + "</a>";
    });

    // Bold: **text**
    s = s.replace(/\*\*([^*]+)\*\*/g, "<strong>$1</strong>");

    // Italic: *text* (single asterisk, not part of bold)
    s = s.replace(/(^|[^*])\*([^*\n]+)\*(?!\*)/g, "$1<em>$2</em>");

    // Inline code: `text`
    s = s.replace(/`([^`]+)`/g, "<code>$1</code>");

    // Preserve newlines
    s = s.replace(/\n/g, "<br>");

    return s;
  }

  function parseCsv(text) {
    const rows = [];
    let current = [];
    let field = "";
    let inQuotes = false;

    for (let i = 0; i < text.length; i++) {
      const ch = text[i];
      if (inQuotes) {
        if (ch === '"') {
          if (text[i + 1] === '"') {
            field += '"';
            i++;
          } else {
            inQuotes = false;
          }
        } else {
          field += ch;
        }
      } else if (ch === '"') {
        inQuotes = true;
      } else if (ch === ",") {
        current.push(field);
        field = "";
      } else if (ch === "\n" || ch === "\r") {
        if (ch === "\r" && text[i + 1] === "\n") i++;
        current.push(field);
        field = "";
        if (current.length > 1 || current[0] !== "") rows.push(current);
        current = [];
      } else {
        field += ch;
      }
    }
    if (field !== "" || current.length > 0) {
      current.push(field);
      rows.push(current);
    }

    if (rows.length === 0) return [];
    const headers = rows[0].map(function (h) { return h.trim(); });
    return rows.slice(1).map(function (row) {
      const obj = {};
      headers.forEach(function (h, idx) {
        obj[h] = (row[idx] || "").trim();
      });
      return obj;
    });
  }

  function fetchJson(url) {
    return fetch(url).then(function (r) {
      if (!r.ok) throw new Error("Failed to load " + url);
      return r.json();
    });
  }

  function fetchText(url) {
    return fetch(url).then(function (r) {
      if (!r.ok) throw new Error("Failed to load " + url);
      return r.text();
    });
  }

  /* ---------- Icons (inline SVG) ---------- */

  var ICONS = {
    mail: '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect width="20" height="16" x="2" y="4" rx="2"/><path d="m22 7-8.97 5.7a1.94 1.94 0 0 1-2.06 0L2 7"/></svg>',
    linkedin: '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="currentColor"><path d="M20.447 20.452h-3.554v-5.569c0-1.328-.027-3.037-1.852-3.037-1.853 0-2.136 1.445-2.136 2.939v5.667H9.351V9h3.414v1.561h.046c.477-.9 1.637-1.85 3.37-1.85 3.601 0 4.267 2.37 4.267 5.455v6.286zM5.337 7.433a2.062 2.062 0 1 1 0-4.125 2.062 2.062 0 0 1 0 4.125zM7.119 20.452H3.555V9h3.564v11.452z"/></svg>',
    twitter: '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="currentColor"><path d="M18.244 2.25h3.308l-7.227 8.26 8.502 11.24H16.17l-5.214-6.817L4.99 21.75H1.68l7.73-8.835L1.254 2.25H8.08l4.713 6.231zm-1.161 17.52h1.833L7.084 4.126H5.117z"/></svg>',
    github: '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="currentColor"><path d="M12 .297c-6.63 0-12 5.373-12 12 0 5.303 3.438 9.8 8.205 11.385.6.113.82-.258.82-.577 0-.285-.01-1.04-.015-2.04-3.338.724-4.042-1.61-4.042-1.61C4.422 18.07 3.633 17.7 3.633 17.7c-1.087-.744.084-.729.084-.729 1.205.084 1.838 1.236 1.838 1.236 1.07 1.835 2.809 1.305 3.495.998.108-.776.417-1.305.76-1.605-2.665-.3-5.466-1.332-5.466-5.93 0-1.31.465-2.38 1.235-3.22-.135-.303-.54-1.523.105-3.176 0 0 1.005-.322 3.3 1.23.96-.267 1.98-.399 3-.405 1.02.006 2.04.138 3 .405 2.28-1.552 3.285-1.23 3.285-1.23.645 1.653.24 2.873.12 3.176.765.84 1.23 1.91 1.23 3.22 0 4.61-2.805 5.625-5.475 5.92.42.36.81 1.096.81 2.22 0 1.606-.015 2.896-.015 3.286 0 .315.21.69.825.57C20.565 22.092 24 17.592 24 12.297c0-6.627-5.373-12-12-12"/></svg>',
    globe: '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"/><path d="M12 2a14.5 14.5 0 0 0 0 20 14.5 14.5 0 0 0 0-20"/><path d="M2 12h20"/></svg>',
    mapPin: '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M20 10c0 6-8 12-8 12s-8-6-8-12a8 8 0 0 1 16 0Z"/><circle cx="12" cy="10" r="3"/></svg>',
    calendar: '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M8 2v4"/><path d="M16 2v4"/><rect width="18" height="18" x="3" y="4" rx="2"/><path d="M3 10h18"/></svg>',
    award: '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="8" r="6"/><path d="M15.477 12.89 17 22l-5-3-5 3 1.523-9.11"/></svg>',
    graduation: '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M21.42 10.922a1 1 0 0 0-.019-1.838L12.83 5.18a2 2 0 0 0-1.66 0L2.6 9.08a1 1 0 0 0 0 1.832l8.57 3.908a2 2 0 0 0 1.66 0z"/><path d="M22 10v6"/><path d="M6 12.5V16a6 3 0 0 0 12 0v-3.5"/></svg>',
    briefcase: '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M16 20V4a2 2 0 0 0-2-2h-4a2 2 0 0 0-2 2v16"/><rect width="20" height="14" x="2" y="6" rx="2"/></svg>',
    code: '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polyline points="16 18 22 12 16 6"/><polyline points="8 6 2 12 8 18"/></svg>',
    chart: '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M3 3v16a2 2 0 0 0 2 2h16"/><path d="M18 17V9"/><path d="M13 17V5"/><path d="M8 17v-3"/></svg>',
    heart: '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M19 14c1.49-1.46 3-3.21 3-5.5A5.5 5.5 0 0 0 16.5 3c-1.76 0-3 .5-4.5 2-1.5-1.5-2.74-2-4.5-2A5.5 5.5 0 0 0 2 8.5c0 2.3 1.5 4.05 3 5.5l7 7Z"/></svg>',
    shield: '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M20 13c0 5-3.5 7.5-7.66 8.95a1 1 0 0 1-.67-.01C7.5 20.5 4 18 4 13V6a1 1 0 0 1 1-1c2 0 4.5-1.2 6.24-2.72a1.17 1.17 0 0 1 1.52 0C14.51 3.81 17 5 19 5a1 1 0 0 1 1 1z"/><path d="m9 12 2 2 4-4"/></svg>',
    check: '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M21.801 10A10 10 0 1 1 17 3.335"/><path d="m9 11 3 3L22 4"/></svg>',
    external: '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M15 3h6v6"/><path d="M10 14 21 3"/><path d="M18 13v6a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h6"/></svg>',
    download: '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/><polyline points="7 10 12 15 17 10"/><line x1="12" x2="12" y1="15" y2="3"/></svg>',
    arrowRight: '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M5 12h14"/><path d="m12 5 7 7-7 7"/></svg>',
    sparkles: '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="m12 3-1.912 5.813a2 2 0 0 1-1.275 1.275L3 12l5.813 1.912a2 2 0 0 1 1.275 1.275L12 21l1.912-5.813a2 2 0 0 1 1.275-1.275L21 12l-5.813-1.912a2 2 0 0 1-1.275-1.275L12 3Z"/><path d="M5 3v4"/><path d="M19 17v4"/><path d="M3 5h4"/><path d="M17 19h4"/></svg>',
    user: '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M19 21v-2a4 4 0 0 0-4-4H9a4 4 0 0 0-4 4v2"/><circle cx="12" cy="7" r="4"/></svg>',
    layers: '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="m12.83 2.18 a2 2 0 0 0-1.66 0L2.6 6.08a1 1 0 0 0 0 1.83l8.58 3.91a2 2 0 0 0 1.66 0l8.58-3.9a1 1 0 0 0 0-1.83Z"/><path d="m22 17.65-9.17 4.16a2 2 0 0 1-1.66 0L2 17.65"/><path d="m22 12.65-9.17 4.16a2 2 0 0 1-1.66 0L2 12.65"/></svg>',
  };

  function icon(name, className) {
    const span = el("span", className || "");
    span.innerHTML = ICONS[name] || "";
    return span;
  }

  /* ---------- Section Renderers ---------- */

  function renderHero() {
    const hero = el("header", "hero");
    hero.id = "top";

    const container = el("div", "container");
    const grid = el("div", "hero-grid");

    // Content column
    const content = el("div", "hero-content");

    const greeting = el("div", "hero-greeting", "Open to new opportunities");
    content.appendChild(greeting);

    const name = el("h1", "hero-name");
    name.innerHTML = 'David <span class="accent">Pham</span>';
    content.appendChild(name);

    const title = el("p", "hero-title",
      "Quantitative Analyst & Software Engineer — turning data into decisions, and ideas into working software.");
    content.appendChild(title);

    const bio = el("p", "hero-bio",
      "Mathematician by training, engineer by craft. I build statistical models, automate workflows, and craft interactive experiences — always with a focus on clarity, reliability, and impact.");
    content.appendChild(bio);

    const actions = el("div", "hero-actions");

    const contactBtn = el("a", "btn btn-primary");
    contactBtn.href = "#contact";
    contactBtn.innerHTML = ICONS.mail + "<span>Get in touch</span>";
    actions.appendChild(contactBtn);

    const expBtn = el("a", "btn btn-secondary");
    expBtn.href = "#experience";
    expBtn.innerHTML = "<span>View experience</span>" + ICONS.arrowRight;
    actions.appendChild(expBtn);

    content.appendChild(actions);

    const social = el("div", "hero-social");
    const socialLinks = [
      { icon: "linkedin", href: "https://ch.linkedin.com/in/davidpham87/", label: "LinkedIn" },
      { icon: "github", href: "https://github.com/davidpham87", label: "GitHub" },
      { icon: "twitter", href: "https://twitter.com/LittleFunnyGeek", label: "Twitter" },
      { icon: "mail", href: "mailto:davidpham87@gmail.com", label: "Email" },
    ];
    socialLinks.forEach(function (s) {
      const a = el("a", "social-link");
      a.href = s.href;
      a.setAttribute("aria-label", s.label);
      a.setAttribute("title", s.label);
      if (s.href.startsWith("http")) {
        a.target = "_blank";
        a.rel = "noopener noreferrer";
      }
      a.innerHTML = ICONS[s.icon];
      social.appendChild(a);
    });
    content.appendChild(social);

    grid.appendChild(content);

    // Photo column
    const photoWrapper = el("div", "hero-photo-wrapper");
    const photo = el("img", "hero-photo");
    photo.src = "images/photo_casual.jpg";
    photo.alt = "David Pham";
    photo.width = 256;
    photo.height = 256;
    photoWrapper.appendChild(photo);

    const badge = el("div", "hero-photo-badge");
    badge.innerHTML = '<span class="dot"></span><span>Based in Zurich, CH</span>';
    photoWrapper.appendChild(badge);

    grid.appendChild(photoWrapper);
    container.appendChild(grid);
    hero.appendChild(container);

    return hero;
  }

  function renderNav() {
    const nav = el("nav", "nav");
    const container = el("div", "container");
    const inner = el("div", "nav-inner");

    const brand = el("a", "nav-brand");
    brand.href = "#top";
    brand.innerHTML = "David<span>.</span>Pham";
    inner.appendChild(brand);

    const links = el("ul", "nav-links");
    const items = [
      { href: "#experience", label: "Experience" },
      { href: "#education", label: "Education" },
      { href: "#skills", label: "Skills" },
      { href: "#embedding-map", label: "3D map" },
      { href: "#about", label: "About" },
    ];
    items.forEach(function (item) {
      const li = el("li");
      const a = el("a", "nav-link", item.label);
      a.href = item.href;
      li.appendChild(a);
      links.appendChild(li);
    });
    inner.appendChild(links);

    const cta = el("a", "nav-cta");
    cta.href = "#contact";
    cta.innerHTML = ICONS.mail + "<span>Contact</span>";
    inner.appendChild(cta);

    container.appendChild(inner);
    nav.appendChild(container);
    return nav;
  }

  function sectionHeader(eyebrow, title, subtitle) {
    const header = el("div", "section-header reveal");
    if (eyebrow) header.appendChild(el("span", "section-eyebrow", eyebrow));
    header.appendChild(el("h2", "section-title", title));
    if (subtitle) header.appendChild(el("p", "section-subtitle", subtitle));
    return header;
  }

  function renderExperience(workXp, workDesc, companies) {
    const section = el("section", "section");
    section.id = "experience";
    const container = el("div", "container");

    container.appendChild(
      sectionHeader(
        "Career",
        "Professional Experience",
        "A track record of applying quantitative methods and software engineering in finance, research, and technology."
      )
    );

    // Build a lookup for descriptions by company name
    const descMap = {};
    workDesc.forEach(function (d) {
      descMap[d.company] = d["html-text"] || [];
    });

    const timeline = el("div", "timeline");

    workXp.forEach(function (job, idx) {
      const item = el("div", "timeline-item reveal");
      const isCurrent = job["job-date"] && job["job-date"].indexOf("- ,") === -1 &&
        job["job-date"].trim().endsWith("-") === false &&
        job["job-date"].indexOf("12.2017") === 0;
      if (idx === 0) item.classList.add("current");

      item.appendChild(el("div", "timeline-marker"));

      const card = el("div", "timeline-card");

      const header = el("div", "timeline-header");
      const identity = el("div", "timeline-identity");
      const companyMeta = companies[job.company] || {};
      const shortName = companyMeta.shortName || job.company;
      const logoWrap = el("span", "company-logo");
      const initials = shortName.split(/\s+/).map(function (part) { return part[0]; }).join("").slice(0, 3);
      logoWrap.appendChild(el("span", "company-logo-fallback", initials.toUpperCase()));
      if (companyMeta.logo) {
        const logo = el("img", "company-logo-image");
        logo.src = companyMeta.logo;
        logo.alt = shortName + " logo";
        logo.width = 48;
        logo.height = 48;
        logo.loading = "lazy";
        logo.addEventListener("error", function () {
          logoWrap.classList.add("is-fallback");
        });
        logoWrap.appendChild(logo);
      } else {
        logoWrap.classList.add("is-fallback");
      }
      identity.appendChild(logoWrap);

      const company = el("h3", "timeline-company");
      if (job.website && job.website.startsWith("http")) {
        const a = el("a", null, job.company);
        a.href = job.website;
        a.target = "_blank";
        a.rel = "noopener noreferrer";
        company.appendChild(a);
      } else {
        company.textContent = job.company;
      }
      identity.appendChild(company);
      header.appendChild(identity);
      header.appendChild(el("span", "timeline-date", job["job-date"] || ""));
      card.appendChild(header);

      card.appendChild(el("p", "timeline-role", job["job-dsc"] || ""));
      if (job.location) {
        card.appendChild(el("p", "timeline-location", job.location));
      }

      // Details from work_desc.json
      const details = descMap[job.company] || [];
      if (details.length > 0) {
        const ul = el("ul", "timeline-details");
        details.forEach(function (d) {
          const li = el("li");
          li.innerHTML = richText(d);
          ul.appendChild(li);
        });
        card.appendChild(ul);
      }

      // Skills tags
      if (job["gain-skills"]) {
        const skills = el("div", "timeline-skills");
        job["gain-skills"].split(",").forEach(function (skill) {
          const s = skill.trim();
          if (s) skills.appendChild(el("span", "tag", s));
        });
        card.appendChild(skills);
      }

      item.appendChild(card);
      timeline.appendChild(item);
    });

    container.appendChild(timeline);
    section.appendChild(container);
    return section;
  }

  function renderEducation(formalEdu) {
    const section = el("section", "section");
    section.id = "education";
    section.style.background = "var(--color-surface-sunken)";
    const container = el("div", "container");

    container.appendChild(
      sectionHeader(
        "Foundation",
        "Education",
        "Rigorous mathematical training at leading European and Canadian institutions."
      )
    );

    const grid = el("div", "edu-grid");

    formalEdu.forEach(function (edu) {
      const card = el("article", "edu-card reveal");

      const header = el("div", "edu-banner");
      if (edu.media) {
        const banner = el("img", "edu-banner-image");
        banner.src = edu.media;
        banner.alt = edu.name + " campus";
        banner.loading = "lazy";
        header.appendChild(banner);
      }
      const headerText = el("div", "edu-banner-content");
      const instName = el("h3", "edu-institution");
      if (edu.website) {
        const a = el("a", null, edu.name);
        a.href = edu.website;
        a.target = "_blank";
        a.rel = "noopener noreferrer";
        instName.appendChild(a);
      } else {
        instName.textContent = edu.name;
      }
      headerText.appendChild(instName);
      headerText.appendChild(el("p", "edu-location", edu.location || ""));
      header.appendChild(headerText);
      card.appendChild(header);

      const body = el("div", "edu-card-body");
      body.appendChild(el("p", "edu-degree", edu.degree));

      const meta = el("div", "edu-meta");
      if (edu["graduation-date"]) {
        const yearSpan = el("span", "edu-meta-item");
        yearSpan.innerHTML = ICONS.calendar + "<span>Class of " + edu["graduation-date"] + "</span>";
        meta.appendChild(yearSpan);
      }
      if (edu.gpa) {
        const gpaSpan = el("span", "edu-meta-item");
        gpaSpan.innerHTML = ICONS.award + "<span>GPA: " + escapeHtml(edu.gpa) + "</span>";
        meta.appendChild(gpaSpan);
      }
      body.appendChild(meta);

      if (edu.description && edu.description.length > 0) {
        const ul = el("ul", "edu-description");
        edu.description.forEach(function (d) {
          const li = el("li");
          li.innerHTML = richText(d);
          ul.appendChild(li);
        });
        body.appendChild(ul);
      }

      card.appendChild(body);
      grid.appendChild(card);
    });

    container.appendChild(grid);
    section.appendChild(container);
    return section;
  }

  function renderCertifications(continuingEdu) {
    const section = el("section", "section-sm");
    const container = el("div", "container");

    container.appendChild(
      sectionHeader(
        "Continuous Learning",
        "Certifications & Courses",
        "Always sharpening the toolkit — verified credentials in machine learning, finance, and data science."
      )
    );

    const grid = el("div", "cert-grid");

    continuingEdu.forEach(function (cert) {
      const card = el("article", "cert-card reveal");

      const header = el("div", "cert-header");
      const headerLeft = el("div");
      const name = el("h3", "cert-name");
      if (cert.website) {
        const a = el("a", null, cert.name);
        a.href = cert.website;
        a.target = "_blank";
        a.rel = "noopener noreferrer";
        name.appendChild(a);
      } else {
        name.textContent = cert.name;
      }
      headerLeft.appendChild(name);
      if (cert.plateform) {
        headerLeft.appendChild(el("p", "cert-platform", cert.plateform));
      }
      header.appendChild(headerLeft);
      if (cert["graduation-date"]) {
        header.appendChild(el("span", "cert-year", String(cert["graduation-date"])));
      }
      card.appendChild(header);

      if (cert.description && cert.description.length > 0) {
        const ul = el("ul", "cert-description");
        cert.description.forEach(function (d) {
          const li = el("li");
          li.innerHTML = richText(d);
          ul.appendChild(li);
        });
        card.appendChild(ul);
      }

      if (cert["verification-link"]) {
        const verify = el("a", "cert-verify");
        verify.href = cert["verification-link"];
        verify.target = "_blank";
        verify.rel = "noopener noreferrer";
        verify.innerHTML = ICONS.check + "<span>Verify credential</span>" + ICONS.external;
        card.appendChild(verify);
      }

      grid.appendChild(card);
    });

    container.appendChild(grid);
    section.appendChild(container);
    return section;
  }

  function renderHardSkills(hardSkills) {
    const section = el("section", "section-sm");
    section.style.background = "var(--color-surface-sunken)";
    const container = el("div", "container");

    container.appendChild(
      sectionHeader(
        "Expertise",
        "Core Competencies",
        "A honest self-assessment of where I deliver the most value."
      )
    );

    const wrapper = el("div", "card reveal");
    wrapper.style.maxWidth = "48rem";
    wrapper.style.margin = "0 auto";
    const bars = el("div", "skill-bars");

    hardSkills.forEach(function (skill) {
      const level = parseInt(skill.level, 10) || 0;
      const item = el("div", "skill-bar-item");

      const header = el("div", "skill-bar-header");
      header.appendChild(el("span", "skill-bar-name", skill.subject));
      header.appendChild(el("span", "skill-bar-level", level + "%"));
      item.appendChild(header);

      const track = el("div", "skill-bar-track");
      const fill = el("div", "skill-bar-fill");
      fill.style.width = "0%";
      fill.dataset.width = level + "%";
      track.appendChild(fill);
      item.appendChild(track);

      if (skill.desc) {
        const desc = el("p", "skill-bar-desc");
        desc.innerHTML = richText(skill.desc.replace(/<br\s*\/?>/gi, "\n"));
        item.appendChild(desc);
      }

      bars.appendChild(item);
    });

    wrapper.appendChild(bars);
    container.appendChild(wrapper);
    section.appendChild(container);
    return section;
  }

  function renderSkills(skillsData) {
    const section = el("section", "section");
    section.id = "skills";
    const container = el("div", "container");

    container.appendChild(
      sectionHeader(
        "What I Bring",
        "Skills & Expertise",
        "Beyond tools and technologies — the thinking, values, and communication that shape how I work."
      )
    );

    const grid = el("div", "skills-grid");

    // Category icons
    const categoryIcons = {
      "data-analysis": "chart",
      "software-engineering": "code",
      languages: "globe",
      personality: "heart",
    };

    Object.keys(skillsData).forEach(function (key) {
      const category = skillsData[key];
      const card = el("article", "skill-category reveal");

      const header = el("div", "skill-category-header");
      const titleRow = el("div");
      titleRow.style.display = "flex";
      titleRow.style.alignItems = "center";
      titleRow.style.gap = "var(--space-3)";
      titleRow.style.marginBottom = "var(--space-2)";

      const iconWrap = el("span", "about-icon");
      iconWrap.style.width = "2.5rem";
      iconWrap.style.height = "2.5rem";
      iconWrap.style.marginBottom = "0";
      iconWrap.style.borderRadius = "var(--radius-lg)";
      iconWrap.innerHTML = ICONS[categoryIcons[key]] || ICONS.sparkles;
      const iconSvg = iconWrap.querySelector("svg");
      if (iconSvg) {
        iconSvg.style.width = "1.25rem";
        iconSvg.style.height = "1.25rem";
      }
      titleRow.appendChild(iconWrap);
      titleRow.appendChild(el("h3", "skill-category-title", category.title));
      header.appendChild(titleRow);

      if (category.subheader) {
        header.appendChild(el("p", "skill-category-subtitle", category.subheader));
      }
      card.appendChild(header);

      const items = el("div", "skill-items");
      (category.sections || []).forEach(function (s) {
        const item = el("div", "skill-item");
        item.appendChild(el("h4", "skill-item-name", s.section));
        const desc = el("p", "skill-item-desc");
        desc.innerHTML = richText(s.description);
        item.appendChild(desc);
        items.appendChild(item);
      });
      card.appendChild(items);

      grid.appendChild(card);
    });

    container.appendChild(grid);
    section.appendChild(container);
    return section;
  }

  function renderProgramming(progSkills) {
    const section = el("section", "section-sm");
    section.style.background = "var(--color-surface-sunken)";
    const container = el("div", "container");

    container.appendChild(
      sectionHeader(
        "Toolbox",
        "Programming Languages",
        "Languages I reach for, with years of hands-on experience and the ecosystems I know best."
      )
    );

    const grid = el("div", "prog-grid");

    // Sort by experience descending
    const nodes = (progSkills.nodes || []).slice().sort(function (a, b) {
      return (b.xp || 0) - (a.xp || 0);
    });

    nodes.forEach(function (node) {
      const card = el("article", "prog-card reveal");

      const header = el("div", "prog-card-header");
      header.appendChild(el("h3", "prog-name", node.name));
      if (node.xp != null) {
        const xpLabel = node.xp >= 1
          ? node.xp + (node.xp === 1 ? " yr" : " yrs")
          : Math.round(node.xp * 12) + " mo";
        header.appendChild(el("span", "prog-xp", xpLabel));
      }
      card.appendChild(header);

      if (node.projects) {
        const proj = el("p", "prog-detail");
        proj.innerHTML = "<strong>Projects:</strong> " + escapeHtml(node.projects);
        card.appendChild(proj);
      }

      if (node.level) {
        const level = el("p", "prog-detail");
        var levelHtml = "<strong>Level:</strong> " + escapeHtml(node.level);
        if (node.levelUrl) {
          levelHtml += ' <a href="' + escapeHtml(node.levelUrl) + '" target="_blank" rel="noopener noreferrer" style="color:var(--color-primary);font-weight:500;">Reference</a>';
        }
        level.innerHTML = levelHtml;
        card.appendChild(level);
      }

      if (node.packages) {
        const pkgs = el("div", "prog-packages");
        node.packages.split(",").forEach(function (p) {
          const trimmed = p.trim();
          if (trimmed) pkgs.appendChild(el("span", "prog-package", trimmed));
        });
        card.appendChild(pkgs);
      }

      grid.appendChild(card);
    });

    container.appendChild(grid);
    section.appendChild(container);
    return section;
  }

  function renderEmbeddingMap() {
    const section = el("section", "section embedding-section");
    section.id = "embedding-map";
    const container = el("div", "container");

    container.appendChild(
      sectionHeader(
        "Semantic view",
        "My career in embedding space",
        "Companies, education, and skills mapped from their meaning—not from a hand-drawn org chart. Drag to explore the sphere and select a node to learn more."
      )
    );

    const root = el("div", "embedding-map");
    root.id = "embedding-map-root";
    root.innerHTML = '<div class="embedding-loading"><div class="loading-spinner"></div><p>Preparing the embedding map…</p></div>';
    container.appendChild(root);
    section.appendChild(container);
    return section;
  }

  function renderAbout(skillsData) {
    const section = el("section", "section");
    section.id = "about";
    const container = el("div", "container");

    container.appendChild(
      sectionHeader(
        "Beyond the Resume",
        "How I Work",
        "The values and traits that define my approach — because we are more than our titles."
      )
    );

    // Personality cards from skills data
    const personality = skillsData.personality;
    if (personality && personality.sections) {
      const grid = el("div", "about-grid");
      const icons = { Authentic: "shield", Helpful: "heart", Sound: "check" };

      personality.sections.forEach(function (s) {
        const card = el("article", "about-card reveal");
        const iconWrap = el("div", "about-icon");
        iconWrap.innerHTML = ICONS[icons[s.section]] || ICONS.user;
        card.appendChild(iconWrap);
        card.appendChild(el("h3", "about-card-title", s.section));
        const desc = el("p", "about-card-desc");
        desc.innerHTML = richText(s.description);
        card.appendChild(desc);
        grid.appendChild(card);
      });

      container.appendChild(grid);
    }

    // Languages
    const languages = skillsData.languages;
    if (languages && languages.sections) {
      const langHeader = el("div", "section-header reveal");
      langHeader.style.marginTop = "var(--space-16)";
      langHeader.appendChild(el("span", "section-eyebrow", "Communication"));
      langHeader.appendChild(el("h2", "section-title", "Languages"));
      langHeader.appendChild(el("p", "section-subtitle", languages.subheader || ""));
      container.appendChild(langHeader);

      const flagMap = {
        French: "🇫🇷",
        English: "🇬🇧",
        German: "🇩🇪",
        Vietnamese: "🇻🇳",
      };

      const langGrid = el("div", "lang-grid");
      languages.sections.forEach(function (s) {
        const card = el("div", "lang-card reveal");
        card.appendChild(el("span", "lang-flag", flagMap[s.section] || "🌐"));
        const textWrap = el("div");
        textWrap.appendChild(el("h3", "lang-name", s.section));
        const level = el("p", "lang-level");
        level.innerHTML = richText(s.description);
        textWrap.appendChild(level);
        card.appendChild(textWrap);
        langGrid.appendChild(card);
      });
      container.appendChild(langGrid);
    }

    section.appendChild(container);
    return section;
  }

  function renderContact() {
    const section = el("section", "contact");
    section.id = "contact";
    const container = el("div", "container");
    const inner = el("div", "contact-inner");

    inner.appendChild(el("h2", "contact-title", "Let's build something meaningful"));
    inner.appendChild(el("p", "contact-subtitle",
      "I'm always happy to discuss new opportunities, interesting problems, or just have a good conversation about data, code, and everything in between."));

    const actions = el("div", "contact-actions");

    const emailBtn = el("a", "btn btn-primary");
    emailBtn.href = "mailto:davidpham87@gmail.com";
    emailBtn.innerHTML = ICONS.mail + "<span>davidpham87@gmail.com</span>";
    actions.appendChild(emailBtn);

    const linkedinBtn = el("a", "btn btn-secondary");
    linkedinBtn.href = "https://ch.linkedin.com/in/davidpham87/";
    linkedinBtn.target = "_blank";
    linkedinBtn.rel = "noopener noreferrer";
    linkedinBtn.innerHTML = ICONS.linkedin + "<span>Connect on LinkedIn</span>";
    actions.appendChild(linkedinBtn);

    inner.appendChild(actions);

    const social = el("div", "contact-social");
    const socialLinks = [
      { icon: "github", href: "https://github.com/davidpham87", label: "GitHub" },
      { icon: "twitter", href: "https://twitter.com/LittleFunnyGeek", label: "Twitter" },
      { icon: "linkedin", href: "https://ch.linkedin.com/in/davidpham87/", label: "LinkedIn" },
      { icon: "globe", href: "http://littlegeekland.blogspot.com", label: "Blog" },
    ];
    socialLinks.forEach(function (s) {
      const a = el("a", "social-link");
      a.href = s.href;
      a.target = "_blank";
      a.rel = "noopener noreferrer";
      a.setAttribute("aria-label", s.label);
      a.setAttribute("title", s.label);
      a.innerHTML = ICONS[s.icon];
      social.appendChild(a);
    });
    inner.appendChild(social);

    container.appendChild(inner);
    section.appendChild(container);
    return section;
  }

  function renderFooter() {
    const footer = el("footer", "footer");
    const container = el("div", "container");
    const inner = el("div", "footer-inner");

    inner.appendChild(el("p", "footer-text",
      "© " + new Date().getFullYear() + " David Pham. Designed & built with care."));

    const links = el("ul", "footer-links");
    const items = [
      { href: "#top", label: "Back to top" },
      { href: "https://github.com/davidpham87/davidpham87.github.io", label: "Source on GitHub", external: true },
    ];
    items.forEach(function (item) {
      const li = el("li");
      const a = el("a", "footer-link", item.label);
      a.href = item.href;
      if (item.external) {
        a.target = "_blank";
        a.rel = "noopener noreferrer";
      }
      li.appendChild(a);
      links.appendChild(li);
    });
    inner.appendChild(links);

    container.appendChild(inner);
    footer.appendChild(container);
    return footer;
  }

  /* ---------- Scroll Animations ---------- */

  function setupReveal() {
    const observer = new IntersectionObserver(
      function (entries) {
        entries.forEach(function (entry) {
          if (entry.isIntersecting) {
            entry.target.classList.add("visible");
            observer.unobserve(entry.target);
          }
        });
      },
      { threshold: 0.1, rootMargin: "0px 0px -40px 0px" }
    );

    document.querySelectorAll(".reveal").forEach(function (node) {
      observer.observe(node);
    });
  }

  function animateSkillBars() {
    const observer = new IntersectionObserver(
      function (entries) {
        entries.forEach(function (entry) {
          if (entry.isIntersecting) {
            const fills = entry.target.querySelectorAll(".skill-bar-fill");
            fills.forEach(function (fill, idx) {
              setTimeout(function () {
                fill.style.width = fill.dataset.width;
              }, idx * 100);
            });
            observer.unobserve(entry.target);
          }
        });
      },
      { threshold: 0.3 }
    );

    document.querySelectorAll(".skill-bars").forEach(function (node) {
      observer.observe(node);
    });
  }

  function setupNavHighlight() {
    const sections = document.querySelectorAll("section[id]");
    const navLinks = document.querySelectorAll(".nav-link");

    const observer = new IntersectionObserver(
      function (entries) {
        entries.forEach(function (entry) {
          if (entry.isIntersecting) {
            navLinks.forEach(function (link) {
              link.classList.toggle(
                "active",
                link.getAttribute("href") === "#" + entry.target.id
              );
            });
          }
        });
      },
      { rootMargin: "-20% 0px -60% 0px" }
    );

    sections.forEach(function (s) { observer.observe(s); });
  }

  /* ---------- Boot ---------- */

  function boot() {
    const app = document.getElementById("app");
    if (!app) return;

    app.innerHTML = "";
    app.appendChild(renderNav());

    const main = el("main");
    main.appendChild(renderHero());

    // Loading placeholder while data loads
    const loading = el("div", "loading");
    loading.innerHTML = '<div class="loading-spinner"></div><p>Loading…</p>';
    main.appendChild(loading);
    app.appendChild(main);

    Promise.all([
      fetchText("data/work_xp.csv").then(parseCsv),
      fetchJson("data/work_desc.json"),
      fetchJson("data/formal_education.json"),
      fetchJson("data/continuing_education.json"),
      fetchJson("data/skills.json"),
      fetchJson("data/programming_skills.json"),
      fetchText("data/hard_skills.csv").then(parseCsv),
      fetchJson("data/companies.json"),
      fetchJson("data/embedding-map.json").catch(function () { return null; }),
    ])
      .then(function (results) {
        const workXp = results[0];
        const workDesc = results[1];
        const formalEdu = results[2];
        const continuingEdu = results[3];
        const skillsData = results[4];
        const progSkills = results[5];
        const hardSkills = results[6];
        const companies = results[7];
        const embeddingMap = results[8];

        loading.remove();

        main.appendChild(renderExperience(workXp, workDesc, companies));
        main.appendChild(renderEducation(formalEdu));
        main.appendChild(renderCertifications(continuingEdu));
        main.appendChild(renderHardSkills(hardSkills));
        main.appendChild(renderSkills(skillsData));
        main.appendChild(renderProgramming(progSkills));
        main.appendChild(renderEmbeddingMap());
        main.appendChild(renderAbout(skillsData));
        main.appendChild(renderContact());

        app.appendChild(renderFooter());

        const mapRoot = document.getElementById("embedding-map-root");
        if (embeddingMap && mapRoot && typeof window !== "undefined") {
          import("/js/embedding-map.js")
            .then(function (module) { return module.mountEmbeddingMap(mapRoot, embeddingMap); })
            .catch(function (error) {
              console.error(error);
              mapRoot.innerHTML = '<p class="embedding-error">The 3D map could not be loaded. Please refresh the page to try again.</p>';
            });
        } else if (!embeddingMap && mapRoot) {
          mapRoot.innerHTML = '<p class="embedding-error">The embedding map is temporarily unavailable.</p>';
        }

        setupReveal();
        animateSkillBars();
        setupNavHighlight();
      })
      .catch(function (err) {
        console.error(err);
        loading.innerHTML =
          '<p style="color:var(--color-text-secondary);">Failed to load content. Please refresh the page.</p>';
      });
  }

  if (document.readyState === "loading") {
    document.addEventListener("DOMContentLoaded", boot);
  } else {
    boot();
  }
})();
