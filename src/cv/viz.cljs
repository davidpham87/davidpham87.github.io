(ns cv.viz
  "Lazy loader + registry for the heavy 3D visualizations (the three.js background
   and the Cosmograph graph). Those namespaces live in a separate :viz module that
   is fetched on demand via shadow.loader, keeping the initial bundle small.
   cv.cosmograph / cv.background register themselves here once the module loads."
  (:require [reagent.core :as r]
            [shadow.loader :as loader]))

(defonce section-renderers (r/atom {}))
(defonce background-start (atom nil))
(def loaded? (r/atom false))
(defonce loading? (atom false))

(defn register-section! [id render-fn]
  (swap! section-renderers assoc id render-fn))

(defn register-background! [start-fn]
  (reset! background-start start-fn))

(defn- start-background! []
  (when-let [start @background-start]
    (try
      (start (js/document.getElementById "bg-canvas"))
      (catch :default e
        (js/console.warn "Background animation unavailable:" e)))))

(defn ensure-loaded!
  "Fetch the :viz module once. When it arrives the graph section re-renders (via the
   section-renderers ratom) and the background starts. Safe to call repeatedly.

   A host page may set `window.__cvVizExternal` to true to indicate it provides the
   viz module out-of-band (custom bundling, tests); in that case we skip the network
   fetch and just mark ready. The name is extern'd so :advanced keeps it stable."
  []
  (when (and (not @loaded?) (not @loading?))
    (if (and (exists? js/window) (.-__cvVizExternal js/window))
      (do (reset! loaded? true)
          (start-background!))
      (do
        (reset! loading? true)
        (.then (loader/load :viz)
               (fn []
                 (reset! loaded? true)
                 (reset! loading? false)
                 (start-background!))
               (fn [err]
                 (reset! loading? false)
                 (js/console.warn "3D visualization module failed to load:" err)))))))
