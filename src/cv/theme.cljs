(ns cv.theme)

(def storage-key "cv-theme")

(def theme-details
  {"gemini"    {:name "Gemini"
                :description "Google-inspired tonal surfaces, expressive color, and rounded controls."}
   "apple"     {:name "Apple"
                :description "Apple-inspired neutrals, system typography, and restrained translucency."}
   "cyberpunk" {:name "Cyberpunk"
                :description "Dark neon-drenched interface with monospace type and glowing accents."}
   "mono"      {:name "Mono"
                :description "Stark black-and-white brutalism with hard shadows and sharp edges."}
   "sunset"    {:name "Sunset"
                :description "Warm dark gradients with orange, purple, and pink glowing highlights."}})

(def dark-themes #{"cyberpunk" "sunset"})

(defn dark-theme? [theme]
  (contains? dark-themes theme))

(defn normalize-theme [value available-themes]
  (let [themes (vec (filter #(contains? theme-details %) available-themes))]
    (if (and (string? value) (some #(= value %) themes))
      value
      (or (first themes) "gemini"))))

(defn stored-theme! []
  (try
    (.getItem js/localStorage storage-key)
    (catch :default _ nil)))

(defn- sync-color-scheme-meta! [scheme]
  (when (and (exists? js/document) (fn? (.-querySelector js/document)))
    (when-let [meta (.querySelector js/document "meta[name=\"color-scheme\"]")]
      (set! (.-content meta) scheme))))

(defn apply-theme!
  "Applies `theme` to the document root, persists it, and emits a
   `cv:themechange` DOM event. Returns the normalized theme name."
  [theme available-themes]
  (let [selected (normalize-theme theme available-themes)
        scheme (if (dark-theme? selected) "dark" "light")
        root (.-documentElement js/document)]
    (set! (.. root -dataset -theme) selected)
    (set! (.. root -style -colorScheme) scheme)
    (sync-color-scheme-meta! scheme)
    (try
      (.setItem js/localStorage storage-key selected)
      (catch :default _))
    (.dispatchEvent js/window (js/CustomEvent. "cv:themechange" #js {:detail #js {:theme selected}}))
    selected))
