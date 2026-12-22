(ns cv.logos
  "Colorful animated inline SVG logos for skill categories and programming languages."
  (:require [clojure.string :as str]
            [reagent.core :as r]))

(def skill-logos
  {"data-analysis"
   (str
    "<svg viewBox=\"0 0 48 48\" xmlns=\"http://www.w3.org/2000/svg\">"
    "<defs>"
    "<linearGradient id=\"sk-da-bg\" x1=\"0\" y1=\"0\" x2=\"1\" y2=\"1\">"
    "<stop offset=\"0\" stop-color=\"#1e1b4b\"/><stop offset=\"1\" stop-color=\"#2563eb\"/></linearGradient>"
    "<linearGradient id=\"sk-da-b1\" x1=\"0\" y1=\"1\" x2=\"0\" y2=\"0\">"
    "<stop offset=\"0\" stop-color=\"#8b5cf6\"/><stop offset=\"1\" stop-color=\"#c4b5fd\"/></linearGradient>"
    "<linearGradient id=\"sk-da-b2\" x1=\"0\" y1=\"1\" x2=\"0\" y2=\"0\">"
    "<stop offset=\"0\" stop-color=\"#06b6d4\"/><stop offset=\"1\" stop-color=\"#67e8f9\"/></linearGradient>"
    "<linearGradient id=\"sk-da-b3\" x1=\"0\" y1=\"1\" x2=\"0\" y2=\"0\">"
    "<stop offset=\"0\" stop-color=\"#10b981\"/><stop offset=\"1\" stop-color=\"#6ee7b7\"/></linearGradient>"
    "</defs>"
    "<rect width=\"48\" height=\"48\" rx=\"12\" fill=\"url(#sk-da-bg)\"/>"
    "<rect class=\"logo-bar logo-bar-1\" x=\"10\" y=\"26\" width=\"6\" height=\"12\" rx=\"2\" fill=\"url(#sk-da-b1)\"/>"
    "<rect class=\"logo-bar logo-bar-2\" x=\"21\" y=\"19\" width=\"6\" height=\"19\" rx=\"2\" fill=\"url(#sk-da-b2)\"/>"
    "<rect class=\"logo-bar logo-bar-3\" x=\"32\" y=\"13\" width=\"6\" height=\"25\" rx=\"2\" fill=\"url(#sk-da-b3)\"/>"
    "<path d=\"M11 22 L22 15 L31 18 L39 9\" fill=\"none\" stroke=\"#fde047\" stroke-width=\"2.4\" stroke-linecap=\"round\" stroke-linejoin=\"round\"/>"
    "<circle class=\"logo-pulse\" cx=\"39\" cy=\"9\" r=\"3.2\" fill=\"#fde047\"/>"
    "</svg>")

   "software-engineering"
   (str
    "<svg viewBox=\"0 0 48 48\" xmlns=\"http://www.w3.org/2000/svg\">"
    "<defs>"
    "<linearGradient id=\"sk-se-bg\" x1=\"0\" y1=\"0\" x2=\"1\" y2=\"1\">"
    "<stop offset=\"0\" stop-color=\"#0f172a\"/><stop offset=\"1\" stop-color=\"#6d28d9\"/></linearGradient>"
    "</defs>"
    "<rect width=\"48\" height=\"48\" rx=\"12\" fill=\"url(#sk-se-bg)\"/>"
    "<circle class=\"logo-pulse\" cx=\"37\" cy=\"11\" r=\"2.5\" fill=\"#38bdf8\"/>"
    "<path class=\"logo-bracket-l\" d=\"M17 16 L9 24 L17 32\" fill=\"none\" stroke=\"#22d3ee\" stroke-width=\"3.2\" stroke-linecap=\"round\" stroke-linejoin=\"round\"/>"
    "<path class=\"logo-bracket-r\" d=\"M31 16 L39 24 L31 32\" fill=\"none\" stroke=\"#f472b6\" stroke-width=\"3.2\" stroke-linecap=\"round\" stroke-linejoin=\"round\"/>"
    "<line x1=\"27\" y1=\"13\" x2=\"21\" y2=\"35\" stroke=\"#fde047\" stroke-width=\"2.8\" stroke-linecap=\"round\"/>"
    "</svg>")

   "languages"
   (str
    "<svg viewBox=\"0 0 48 48\" xmlns=\"http://www.w3.org/2000/svg\">"
    "<defs>"
    "<linearGradient id=\"sk-lg-bg\" x1=\"0\" y1=\"0\" x2=\"1\" y2=\"1\">"
    "<stop offset=\"0\" stop-color=\"#0e7490\"/><stop offset=\"1\" stop-color=\"#10b981\"/></linearGradient>"
    "</defs>"
    "<rect width=\"48\" height=\"48\" rx=\"12\" fill=\"url(#sk-lg-bg)\"/>"
    "<circle cx=\"24\" cy=\"24\" r=\"13\" fill=\"none\" stroke=\"#ffffff\" stroke-width=\"2.2\" opacity=\"0.95\"/>"
    "<ellipse class=\"logo-meridian\" cx=\"24\" cy=\"24\" rx=\"6\" ry=\"13\" fill=\"none\" stroke=\"#fde047\" stroke-width=\"2\"/>"
    "<line x1=\"11.5\" y1=\"24\" x2=\"36.5\" y2=\"24\" stroke=\"#a5f3fc\" stroke-width=\"1.8\"/>"
    "<path d=\"M14 17 Q24 21 34 17\" fill=\"none\" stroke=\"#a5f3fc\" stroke-width=\"1.5\" opacity=\"0.85\"/>"
    "<path d=\"M14 31 Q24 27 34 31\" fill=\"none\" stroke=\"#a5f3fc\" stroke-width=\"1.5\" opacity=\"0.85\"/>"
    "<circle class=\"logo-pulse\" cx=\"34\" cy=\"13\" r=\"2.8\" fill=\"#fde047\"/>"
    "</svg>")

   "personality"
   (str
    "<svg viewBox=\"0 0 48 48\" xmlns=\"http://www.w3.org/2000/svg\">"
    "<defs>"
    "<linearGradient id=\"sk-pe-bg\" x1=\"0\" y1=\"0\" x2=\"1\" y2=\"1\">"
    "<stop offset=\"0\" stop-color=\"#be185d\"/><stop offset=\"0.55\" stop-color=\"#e11d48\"/><stop offset=\"1\" stop-color=\"#fb923c\"/></linearGradient>"
    "</defs>"
    "<rect width=\"48\" height=\"48\" rx=\"12\" fill=\"url(#sk-pe-bg)\"/>"
    "<g class=\"logo-spin-slow\">"
    "<circle cx=\"24\" cy=\"8\" r=\"2\" fill=\"#fde047\"/>"
    "<circle cx=\"40\" cy=\"24\" r=\"1.8\" fill=\"#a5f3fc\"/>"
    "<circle cx=\"8\" cy=\"24\" r=\"1.8\" fill=\"#fbcfe8\"/></g>"
    "<path class=\"logo-heartbeat\" d=\"M24 34 C15 28 11 23 11 18 C11 14 14 11 18 11 C20.5 11 22.8 12.5 24 14.7 C25.2 12.5 27.5 11 30 11 C34 11 37 14 37 18 C37 23 33 28 24 34 Z\" fill=\"#ffffff\" opacity=\"0.96\"/>"
    "<circle class=\"logo-pulse\" cx=\"24\" cy=\"21\" r=\"3.2\" fill=\"#fb7185\"/>"
    "</svg>")})

(def prog-logos
  {"r"
   (str
    "<svg viewBox=\"0 0 40 40\" xmlns=\"http://www.w3.org/2000/svg\">"
    "<defs>"
    "<linearGradient id=\"pg-r-ring\" x1=\"0\" y1=\"0\" x2=\"1\" y2=\"1\">"
    "<stop offset=\"0\" stop-color=\"#cbd5e1\"/><stop offset=\"1\" stop-color=\"#64748b\"/></linearGradient>"
    "<linearGradient id=\"pg-r-fg\" x1=\"0\" y1=\"0\" x2=\"1\" y2=\"1\">"
    "<stop offset=\"0\" stop-color=\"#3b82f6\"/><stop offset=\"1\" stop-color=\"#1e40af\"/></linearGradient>"
    "</defs>"
    "<rect width=\"40\" height=\"40\" rx=\"10\" fill=\"#eff6ff\"/>"
    "<ellipse class=\"logo-float\" cx=\"18\" cy=\"19\" rx=\"13\" ry=\"9.5\" fill=\"url(#pg-r-ring)\"/>"
    "<ellipse cx=\"19.5\" cy=\"19\" rx=\"7.5\" ry=\"5\" fill=\"#eff6ff\"/>"
    "<path d=\"M16 14 H24 C28 14 30 16.5 30 19.5 C30 22 28.2 24 25.5 24.7 L31 32 H25.2 L20.8 25.5 H20 V32 H16 Z M20 18 V22 H23.5 C25 22 25.8 21.2 25.8 20 C25.8 18.8 25 18 23.5 18 Z\" fill=\"url(#pg-r-fg)\"/>"
    "</svg>")

   "python"
   (str
    "<svg viewBox=\"0 0 40 40\" xmlns=\"http://www.w3.org/2000/svg\">"
    "<defs>"
    "<linearGradient id=\"pg-py-b\" x1=\"0\" y1=\"0\" x2=\"1\" y2=\"1\">"
    "<stop offset=\"0\" stop-color=\"#3b82f6\"/><stop offset=\"1\" stop-color=\"#1d4ed8\"/></linearGradient>"
    "<linearGradient id=\"pg-py-y\" x1=\"0\" y1=\"0\" x2=\"1\" y2=\"1\">"
    "<stop offset=\"0\" stop-color=\"#fde047\"/><stop offset=\"1\" stop-color=\"#f59e0b\"/></linearGradient>"
    "</defs>"
    "<rect width=\"40\" height=\"40\" rx=\"10\" fill=\"#f8fafc\"/>"
    "<path class=\"logo-float\" d=\"M19.8 6 C13 6 13.4 9 13.4 9 L13.4 12.2 H20.1 V13.2 H10.8 C10.8 13.2 6.5 12.7 6.5 19.4 C6.5 26 10.2 25.8 10.2 25.8 H12.6 V22.4 C12.6 22.4 12.5 18.6 16.3 18.6 H22.8 C22.8 18.6 26.3 18.7 26.3 15.2 V9.7 C26.3 9.7 26.9 6 19.8 6 Z\" fill=\"url(#pg-py-b)\"/>"
    "<circle cx=\"16.2\" cy=\"9.4\" r=\"1.3\" fill=\"#ffffff\"/>"
    "<path class=\"logo-float-rev\" d=\"M20.2 34 C27 34 26.6 31 26.6 31 L26.6 27.8 H19.9 V26.8 H29.2 C29.2 26.8 33.5 27.3 33.5 20.6 C33.5 14 29.8 14.2 29.8 14.2 H27.4 V17.6 C27.4 17.6 27.5 21.4 23.7 21.4 H17.2 C17.2 21.4 13.7 21.3 13.7 24.8 V30.3 C13.7 30.3 13.1 34 20.2 34 Z\" fill=\"url(#pg-py-y)\"/>"
    "<circle cx=\"23.8\" cy=\"30.6\" r=\"1.3\" fill=\"#ffffff\"/>"
    "</svg>")

   "vba/excel"
   (str
    "<svg viewBox=\"0 0 40 40\" xmlns=\"http://www.w3.org/2000/svg\">"
    "<defs>"
    "<linearGradient id=\"pg-xl-bg\" x1=\"0\" y1=\"0\" x2=\"1\" y2=\"1\">"
    "<stop offset=\"0\" stop-color=\"#107c41\"/><stop offset=\"1\" stop-color=\"#22c55e\"/></linearGradient>"
    "</defs>"
    "<rect width=\"40\" height=\"40\" rx=\"10\" fill=\"#ecfdf5\"/>"
    "<rect x=\"15\" y=\"8\" width=\"19\" height=\"24\" rx=\"3\" fill=\"#86efac\" stroke=\"#15803d\" stroke-width=\"1.2\"/>"
    "<line x1=\"15\" y1=\"14\" x2=\"34\" y2=\"14\" stroke=\"#15803d\" stroke-width=\"1\"/>"
    "<line x1=\"15\" y1=\"20\" x2=\"34\" y2=\"20\" stroke=\"#15803d\" stroke-width=\"1\"/>"
    "<line x1=\"15\" y1=\"26\" x2=\"34\" y2=\"26\" stroke=\"#15803d\" stroke-width=\"1\"/>"
    "<line x1=\"24\" y1=\"8\" x2=\"24\" y2=\"32\" stroke=\"#15803d\" stroke-width=\"1\"/>"
    "<rect class=\"logo-float\" x=\"6\" y=\"10\" width=\"18\" height=\"20\" rx=\"3\" fill=\"url(#pg-xl-bg)\"/>"
    "<path d=\"M11 15 L19 25 M19 15 L11 25\" stroke=\"#ffffff\" stroke-width=\"2.6\" stroke-linecap=\"round\"/>"
    "</svg>")

   "c++"
   (str
    "<svg viewBox=\"0 0 40 40\" xmlns=\"http://www.w3.org/2000/svg\">"
    "<defs>"
    "<linearGradient id=\"pg-cpp\" x1=\"0\" y1=\"0\" x2=\"1\" y2=\"1\">"
    "<stop offset=\"0\" stop-color=\"#004482\"/><stop offset=\"1\" stop-color=\"#3b82f6\"/></linearGradient>"
    "</defs>"
    "<rect width=\"40\" height=\"40\" rx=\"10\" fill=\"#eff6ff\"/>"
    "<polygon class=\"logo-pulse\" points=\"20,5 33,12.5 33,27.5 20,35 7,27.5 7,12.5\" fill=\"url(#pg-cpp)\"/>"
    "<path d=\"M22.5 16 A6 6 0 1 0 22.5 24\" fill=\"none\" stroke=\"#ffffff\" stroke-width=\"3.2\" stroke-linecap=\"round\"/>"
    "<g stroke=\"#93c5fd\" stroke-width=\"1.8\" stroke-linecap=\"round\">"
    "<line x1=\"24.5\" y1=\"18\" x2=\"24.5\" y2=\"22\"/><line x1=\"22.5\" y1=\"20\" x2=\"26.5\" y2=\"20\"/>"
    "<line x1=\"29.5\" y1=\"18\" x2=\"29.5\" y2=\"22\"/><line x1=\"27.5\" y1=\"20\" x2=\"31.5\" y2=\"20\"/></g>"
    "</svg>")

   "javascript"
   (str
    "<svg viewBox=\"0 0 40 40\" xmlns=\"http://www.w3.org/2000/svg\">"
    "<rect width=\"40\" height=\"40\" rx=\"10\" fill=\"#f7df1e\"/>"
    "<text x=\"33\" y=\"31\" text-anchor=\"end\" font-family=\"system-ui,sans-serif\" font-weight=\"900\" font-size=\"18\" fill=\"#111827\">JS</text>"
    "<circle class=\"logo-pulse\" cx=\"10\" cy=\"10\" r=\"2.4\" fill=\"#111827\" opacity=\"0.16\"/>"
    "</svg>")

   "sql"
   (str
    "<svg viewBox=\"0 0 40 40\" xmlns=\"http://www.w3.org/2000/svg\">"
    "<defs>"
    "<linearGradient id=\"pg-sql\" x1=\"0\" y1=\"0\" x2=\"1\" y2=\"1\">"
    "<stop offset=\"0\" stop-color=\"#0284c7\"/><stop offset=\"1\" stop-color=\"#6366f1\"/></linearGradient>"
    "</defs>"
    "<rect width=\"40\" height=\"40\" rx=\"10\" fill=\"#f0f9ff\"/>"
    "<g class=\"logo-float\">"
    "<path d=\"M9 13 V27 C9 30.3 13.9 33 20 33 C26.1 33 31 30.3 31 27 V13 Z\" fill=\"url(#pg-sql)\"/>"
    "<ellipse cx=\"20\" cy=\"13\" rx=\"11\" ry=\"4.5\" fill=\"#38bdf8\" stroke=\"#ffffff\" stroke-width=\"1.2\"/>"
    "<path d=\"M9 19 C9 22 13.9 24.5 20 24.5 C26.1 24.5 31 22 31 19\" fill=\"none\" stroke=\"#bae6fd\" stroke-width=\"1.6\"/>"
    "<path d=\"M9 25 C9 28 13.9 30.5 20 30.5 C26.1 30.5 31 28 31 25\" fill=\"none\" stroke=\"#bae6fd\" stroke-width=\"1.6\"/></g>"
    "</svg>")

   "latex"
   (str
    "<svg viewBox=\"0 0 40 40\" xmlns=\"http://www.w3.org/2000/svg\">"
    "<defs>"
    "<linearGradient id=\"pg-tex\" x1=\"0\" y1=\"0\" x2=\"1\" y2=\"1\">"
    "<stop offset=\"0\" stop-color=\"#0f172a\"/><stop offset=\"1\" stop-color=\"#4338ca\"/></linearGradient>"
    "</defs>"
    "<rect width=\"40\" height=\"40\" rx=\"10\" fill=\"url(#pg-tex)\"/>"
    "<text x=\"6\" y=\"25\" font-family=\"Georgia,serif\" font-weight=\"700\" font-size=\"15\" fill=\"#ffffff\">T</text>"
    "<text class=\"logo-float\" x=\"14.5\" y=\"29\" font-family=\"Georgia,serif\" font-weight=\"700\" font-size=\"14\" fill=\"#fde047\">E</text>"
    "<text x=\"23.5\" y=\"25\" font-family=\"Georgia,serif\" font-weight=\"700\" font-size=\"15\" fill=\"#67e8f9\">X</text>"
    "</svg>")

   "clojure(script)"
   ;; Source: devicons/devicon icons/clojure/clojure-original.svg (MIT)
   (str
    "<svg viewBox=\"0 0 128 128\" xmlns=\"http://www.w3.org/2000/svg\">"
    "<rect width=\"128\" height=\"128\" rx=\"32\" fill=\"#f8fafc\"/>"
    "<g class=\"logo-spin-slow\" transform=\"translate(12 12) scale(0.8125)\" fill=\"none\">"
    "<path d=\"M64 0C28.712 0 0 28.6 0 63.751c0 35.155 28.712 63.753 64 63.753s64-28.598 64-63.753C128 28.6 99.288 0 64 0\" fill=\"#FFF\"/>"
    "<path d=\"M61.659 64.898a265.825 265.825 0 00-1.867 4.12c-2.322 5.241-4.894 11.62-5.834 15.706-.337 1.455-.546 3.258-.542 5.258 0 .79.043 1.622.11 2.469a30.74 30.74 0 0010.533 1.87 30.796 30.796 0 009.642-1.566 18.09 18.09 0 01-2.011-2.12c-4.11-5.221-6.403-12.872-10.031-25.737M46.485 38.96c-7.85 5.51-12.986 14.6-13.005 24.9.019 10.145 5.001 19.116 12.653 24.65 1.877-7.789 6.582-14.92 13.637-29.214a114.691 114.691 0 00-1.43-3.72c-1.955-4.884-4.776-10.556-7.294-13.124-1.283-1.342-2.84-2.502-4.561-3.492\" fill=\"#91DC47\"/>"
    "<path d=\"M90.697 98.798c-4.05-.506-7.392-1.116-10.317-2.144a36.708 36.708 0 01-16.32 3.807c-20.293 0-36.742-16.383-36.745-36.602 0-10.97 4.852-20.805 12.528-27.512-2.053-.495-4.194-.783-6.38-.779-10.782.101-22.162 6.044-26.9 22.095-.443 2.337-.337 4.103-.337 6.197 0 31.818 25.895 57.613 57.835 57.613 19.561 0 36.841-9.682 47.305-24.489-5.66 1.405-11.103 2.077-15.763 2.091-1.747 0-3.387-.093-4.906-.277\" fill=\"#63B132\"/>"
    "<path d=\"M79.829 87.634c.357.176 1.167.464 2.293.783 7.579-5.542 12.504-14.469 12.523-24.558h-.003c-.028-16.82-13.693-30.43-30.582-30.462a30.765 30.765 0 00-9.602 1.554c6.21 7.05 9.196 17.127 12.084 28.148l.005.013c.005.009.924 3.06 2.501 7.11 1.566 4.042 3.797 9.048 6.23 12.696 1.597 2.444 3.354 4.2 4.551 4.716\" fill=\"#90B4FE\"/>"
    "<path d=\"M17.057 30.311c5.463-3.408 11.04-4.637 15.908-4.593 6.722.02 12.008 2.096 14.544 3.516.612.352 1.194.73 1.764 1.12a36.714 36.714 0 0114.786-3.096c20.295.003 36.747 16.386 36.75 36.601-.003 10.192-4.188 19.408-10.934 26.044a45.3 45.3 0 005.225.29c6.406.004 13.329-1.404 18.52-5.753 3.384-2.84 6.22-6.998 7.792-13.233.307-2.408.484-4.856.484-7.347 0-31.817-25.892-57.614-57.835-57.614-19.372 0-36.508 9.5-47.004 24.065z\" fill=\"#5881D8\"/>"
    "</g></svg>")

   "matlab"
   ;; Source: devicons/devicon icons/matlab/matlab-original.svg (MIT)
   (str
    "<svg viewBox=\"0 0 128 128\" xmlns=\"http://www.w3.org/2000/svg\">"
    "<defs>"
    "<linearGradient id=\"pg-mat-a\" gradientUnits=\"userSpaceOnUse\" x1=\"16.803\" y1=\"16.631\" x2=\"15.013\" y2=\"22.411\" gradientTransform=\"matrix(4 0 0 -4 0 128)\">"
    "<stop offset=\"0\" stop-color=\"#512\"/><stop offset=\".23\" stop-color=\"#523\"/><stop offset=\".36\" stop-color=\"#534\"/>"
    "<stop offset=\".51\" stop-color=\"#645\"/><stop offset=\".66\" stop-color=\"#568\"/><stop offset=\".84\" stop-color=\"#29d\"/></linearGradient>"
    "<linearGradient id=\"pg-mat-b\" gradientUnits=\"userSpaceOnUse\" x1=\"29.71\" y1=\"18.983\" x2=\"11.71\" y2=\"14.563\" gradientTransform=\"scale(4)\">"
    "<stop offset=\".081\" stop-color=\"#c33\"/><stop offset=\".189\" stop-color=\"#de5239\"/><stop offset=\".313\" stop-color=\"#f06e3e\"/>"
    "<stop offset=\".421\" stop-color=\"#fa8042\"/><stop offset=\".5\" stop-color=\"#fe8643\"/><stop offset=\".58\" stop-color=\"#fa7f42\"/>"
    "<stop offset=\".696\" stop-color=\"#ef6c3e\"/><stop offset=\".833\" stop-color=\"#dc4c37\"/><stop offset=\".916\" stop-color=\"#cf3633\"/></linearGradient>"
    "</defs>"
    "<rect width=\"128\" height=\"128\" rx=\"32\" fill=\"#f0f9ff\"/>"
    "<g class=\"logo-float\" transform=\"translate(10 10) scale(0.84375)\">"
    "<path d=\"M8 70.2l31.879-12.88a82.62 82.62 0 0110.883-11.8c2.636-1.399 7.597-.641 16.68-11.918 8.796-11 11.597-20.403 15.718-20.403 6.52 0 11.32 14.082 18.602 35.403A461.75 461.75 0 00120 96.48c-7.602-7.082-14.078-14.718-21.48-14.52-6.88.161-14.52 8.321-22.88 18.802C69 109.16 60.2 114.922 56.763 114.8c0 0-8.883-25.121-16.32-29.2a10.563 10.563 0 00-9.563.797L8 70.16zm0 0\" fill=\"#49d\"/>"
    "<path d=\"M79.2 16.078c-2.68 3.602-5.92 10.203-11.76 17.524-9.082 11.277-14 10.52-16.68 11.918a78.673 78.673 0 00-10.882 11.8l13.2 9.64C64.28 51.68 70.28 35.122 74.96 24.399a54.649 54.649 0 014.238-8.32zm0 0\" fill=\"url(#pg-mat-a)\"/>"
    "<path d=\"M83.2 13.2c-8.72 0-14.68 45.921-46.88 71.562 9.04-1.48 16.88 20.957 20.48 30.039 16-2.723 28.802-33.32 41.72-32.84 7.402.277 13.878 7.437 21.48 14.52C102.64 60 94.52 13.198 83.2 13.198zm0 0\" fill=\"url(#pg-mat-b)\"/>"
    "</g></svg>")})

(defn- render-logo [markup class-name]
  [:span {:class class-name
          :aria-hidden "true"
          :dangerouslySetInnerHTML (r/unsafe-html markup)}])

(defn skill-logo [category-key]
  (let [markup (get skill-logos (name category-key) (get skill-logos "software-engineering"))]
    (render-logo markup "skill-logo")))

(defn prog-logo [lang-name]
  (let [key (str/lower-case (str/trim (str lang-name)))]
    (when-let [markup (get prog-logos key)]
      (render-logo markup "prog-logo"))))
