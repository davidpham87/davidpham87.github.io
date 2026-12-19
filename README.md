# myOnlineCv — ClojureScript source

Source of [davidpham87.github.io](https://github.com/davidpham87/davidpham87.github.io),
rebuilt with **ClojureScript**, **re-frame**, **Reagent** and **Tailwind CSS**.
The previous Material-UI (re-mui) based implementation was removed.

## Stack

- [shadow-cljs](https://shadow-cljs.github.io/) for builds
- [re-frame](https://day8.github.io/re-frame/) for all application state
  (data loading, active panel, expanded cards, tabs, modals)
- [Reagent](https://reagent-project.github.io/) + React 19 for views
- [Tailwind CSS v4](https://tailwindcss.com/) (with the typography plugin) for styling
- [marked](https://marked.js.org/) for markdown content, [Papa Parse](https://www.papaparse.com/) for CSV data
- Plain SVG components for the skills radial chart and the programming
  skills network (no react-vis / react-d3-graph anymore)

## Prerequisites

- Node.js (v20+)
- A JDK (v17+), required by shadow-cljs

## Commands

```bash
npm install        # install JS dependencies
npm run dev        # build CSS once, then shadow-cljs watch app (http://localhost:8080)
npm run css:watch  # rebuild CSS on change (run alongside the dev watcher)
npm run release    # production build: CSS + advanced-compiled JS into public/
```

The app is self-contained in `public/` (`index.html`, `data/`, `images/`).
To deploy, copy the contents of `public/` (including the generated `js/` and
`css/app.css`) to the `master` branch of this repository, which serves the site.

## Code style

- Functions are at most 20 lines, namespaces at most 500 lines.
- No code golfing: descriptive names and explicit intermediate bindings.
