(ns cv.cosmograph
  "Cosmograph Cosmos spherical graph with an automatic Three.js fallback."
  (:require [reagent.core :as r]
            [re-frame.core :as rf]
            [clojure.string :as str]
            ["@cosmograph/cosmos" :as cosmos]
            [cv.embedding-three :as three]
            [cv.theme :as theme]
            [cv.ui :as ui]
            [cv.util :as util]
            [cv.events :as events]
            [cv.subs :as subs]
            [cv.viz :as viz]))

(defonce ^:private engine
  (atom {:graph nil :renderer-type nil :nodes [] :index-by-id {}
         :links [] :last-selected nil :last-theme nil}))

(def type-labels {"company" "Company" "education" "Education" "skill" "Skill"})

(defn- css-var [name fallback]
  (let [v (.getPropertyValue (.getComputedStyle js/window (.-documentElement js/document)) name)]
    (if (str/blank? v) fallback (str/trim v))))

(defn theme-type-colors []
  {:company (css-var "--embedding-company" "#818cf8")
   :education (css-var "--embedding-education" "#fbbf24")
   :skill (css-var "--embedding-skill" "#2dd4bf")})

(defn- hex->rgba [hex alpha]
  (let [cleaned (str/replace (str hex) #"#" "")
        full (if (= 3 (count cleaned))
               (apply str (map (fn [c] (str c c)) cleaned))
               cleaned)
        n (js/parseInt full 16)]
    [(bit-and (unsigned-bit-shift-right n 16) 255)
     (bit-and (unsigned-bit-shift-right n 8) 255)
     (bit-and n 255)
     alpha]))

(defn- rgba-float [hex alpha]
  (let [[r g b a] (hex->rgba hex alpha)]
    [(/ r 255) (/ g 255) (/ b 255) a]))

(defn- js-rgba [hex alpha]
  (let [[r g b a] (rgba-float hex alpha)]
    #js [r g b a]))

(defn- link-rgb [theme-name]
  (if (theme/dark-theme? theme-name)
    [0.65 0.74 0.94]
    [0.24 0.34 0.54]))

(defn- link-alpha [visible? similarity theme-name]
  (let [dark? (theme/dark-theme? theme-name)]
    (if visible?
      (+ (if dark? 0.22 0.20) (* (max 0 (or similarity 0)) (if dark? 0.42 0.38)))
      0.01)))

(defn- base-size [node]
  (case (:type node)
    "company" 18
    "education" 20
    13))

(defn- node-color [colors node alpha]
  (rgba-float (get colors (keyword (:type node)) (:skill colors)) alpha))

(defn- spherical-color
  "Maps a unit-sphere position to an HSL-derived RGBA color.
   Longitude (atan2 z x) drives hue, latitude (y) drives lightness."
  [node alpha]
  (let [[x y z] (:position node)
        longitude (js/Math.atan2 (or z 0) (or x 0))
        hue (mod (+ (/ (* longitude 180) js/Math.PI) 360) 360)
        lat (max -1 (min 1 (or y 0)))
        lightness (+ 0.44 (* 0.14 lat))
        saturation 0.75
        c (* (- 1 (js/Math.abs (- (* 2 lightness) 1))) saturation)
        h' (/ hue 60)
        x' (* c (- 1 (js/Math.abs (- (mod h' 2) 1))))
        [r1 g1 b1] (cond
                     (< h' 1) [c x' 0]
                     (< h' 2) [x' c 0]
                     (< h' 3) [0 c x']
                     (< h' 4) [0 x' c]
                     (< h' 5) [x' 0 c]
                     :else [c 0 x'])
        m (- lightness (/ c 2))]
    [(+ r1 m) (+ g1 m) (+ b1 m) alpha]))

(defn- node-color-for-mode [colors color-mode node alpha]
  (if (= color-mode :spherical)
    (spherical-color node alpha)
    (node-color colors node alpha)))

(defn- fill-rgba! [^js arr idx rgba]
  (let [offset (* idx 4)]
    (aset arr offset (nth rgba 0))
    (aset arr (+ offset 1) (nth rgba 1))
    (aset arr (+ offset 2) (nth rgba 2))
    (aset arr (+ offset 3) (nth rgba 3))))

(defn- apply-point-style! [graph nodes map-state]
  (let [colors (theme-type-colors)
        color-mode (or (:color-mode map-state) :type)
        n (count nodes)
        point-colors (js/Float32Array. (* n 4))
        point-sizes (js/Float32Array. n)
        selected-id (:selected-id map-state)
        hovered-id (:hovered-id map-state)
        filter-type (:filter map-state)
        query (:query map-state)]
    (doseq [[idx node] (map-indexed vector nodes)]
      (let [visible (util/node-matches? node filter-type query)
            selected (= selected-id (:id node))
            hovered (= hovered-id (:id node))
            size (base-size node)
            alpha (if visible 1 0.1)]
        (fill-rgba! point-colors idx (node-color-for-mode colors color-mode node alpha))
        (aset point-sizes idx (cond selected (* size 1.9) hovered (* size 1.45) :else size))))
    (.setPointColors graph point-colors)
    (.setPointSizes graph point-sizes)))

(defn- apply-link-style! [graph nodes links map-state theme-name]
  (let [link-count (count links)
        link-colors (js/Float32Array. (* link-count 4))
        link-widths (js/Float32Array. link-count)
        [lr lg lb] (link-rgb theme-name)
        show-links (:show-links map-state)
        filter-type (:filter map-state)
        query (:query map-state)]
    (doseq [[idx link] (map-indexed vector links)]
      (let [source (get nodes (:source-idx link))
            target (get nodes (:target-idx link))
            visible (and show-links
                         (util/node-matches? source filter-type query)
                         (util/node-matches? target filter-type query))
            similarity (max 0 (or (:similarity link) 0))
            alpha (link-alpha visible similarity theme-name)]
        (fill-rgba! link-colors idx [lr lg lb alpha])
        (aset link-widths idx (if visible (+ 0.75 (* similarity 1.35)) 0.3))))
    (.setLinkColors graph link-colors)
    (.setLinkWidths graph link-widths)))

(defn- update-selection! [graph index-by-id selected-id last-selected]
  (when (not= selected-id last-selected)
    (if-let [idx (and selected-id (get index-by-id selected-id))]
      (do
        (.setConfigPartial graph #js {:highlightedPointIndices #js [idx]})
        (.zoomToPointByIndex graph idx 500 2.5))
      (.setConfigPartial graph #js {:highlightedPointIndices #js []}))))

(defn- update-visibility! [{:keys [map-state theme-name]}]
  (let [{:keys [graph nodes links index-by-id last-selected last-theme]} @engine]
    (when (and graph map-state)
      (apply-point-style! graph nodes map-state)
      (apply-link-style! graph nodes links map-state theme-name)
      (when (not= theme-name last-theme)
        (.setConfigPartial graph #js {:backgroundColor (css-var "--color-surface-sunken" "#f0f4f9")}))
      (update-selection! graph index-by-id (:selected-id map-state) last-selected)
      (.render graph)
      (swap! engine assoc :last-selected (:selected-id map-state) :last-theme theme-name))))

(defn- destroy! []
  (when-let [graph (:graph @engine)]
    (try
      (.destroy graph)
      (catch :default error
        (js/console.warn "Graph renderer cleanup failed:" error))))
  (reset! engine {:graph nil :renderer-type nil :nodes [] :index-by-id {}
                  :links [] :last-selected nil :last-theme nil}))

(declare start!)

(defn- handle-start-error! [canvas-el embedding-map callbacks renderer-type error]
  (destroy!)
  (if (= renderer-type :cosmos)
    (do
      (js/console.warn "Cosmograph unavailable; switching to Three.js." error)
      (start! canvas-el embedding-map callbacks :three))
    (do
      (js/console.error "Three.js graph initialization failed:" error)
      ((:on-status! callbacks) :error)
      (rf/dispatch [::events/map-set-renderer-type nil])
      (rf/dispatch [::events/map-set-status :error]))))

(defn- build-config [nodes on-tooltip! colors theme-name]
  (let [[lr lg lb] (link-rgb theme-name)]
    #js {:spaceDimensions 3
         :spaceSize 4096
         :backgroundColor (css-var "--color-surface-sunken" "#f0f4f9")
         :pointDefaultColor (js-rgba (:skill colors) 1)
         :pointDefaultSize 14
         :pointSizeScale 7.0
         :pointSphereShading true
         :pointDepthFade 0.45
         :pointDefaultStrokeWidth 1.2
         :scalePointsOnZoom true
         :renderHoveredPointRing true
         :hoveredPointCursor "pointer"
         :linkDefaultColor #js [lr lg lb 0.38]
         :linkDefaultWidth 1.4
         :linkOpacity 0.72
         :curvedLinks false
         :enableSimulation false
         :rescalePositions false
         :simulationGravity 0
         :simulationRepulsion 0
         :simulationRepulsionTheta 1.2
         :simulationLinkSpring 0
         :simulationLinkDistance 80
         :simulationFriction 1
         :enableDrag true
         :cameraFov 45
         :cameraRotationInertia true
         :fitViewOnInit true
         :fitViewDelay 250
         :fitViewDuration 500
         :fitViewPadding 0.22
         :randomSeed 42
         :attribution ""
         :onClick (fn [index _point _event]
                    (when (and (some? index) (>= index 0))
                      (rf/dispatch [::events/map-select (:id (get nodes index))])))
         :onPointMouseOver (fn [index _point event _h _o]
                             (when (and (some? index) (>= index 0))
                               (let [node (get nodes index)]
                                 (rf/dispatch [::events/map-hover (:id node)])
                                 (on-tooltip! node event))))
         :onPointMouseOut (fn [_event]
                            (rf/dispatch [::events/map-hover nil])
                            (on-tooltip! nil nil))
         :onBackgroundClick (fn [_event]
                              (rf/dispatch [::events/map-select nil]))}))

(defn- build-geometry [nodes links*]
  (let [sphere-radius 2000
        positions (js/Float32Array. (* (count nodes) 3))
        link-array (js/Float32Array. (* (count links*) 2))]
    (doseq [[idx node] (map-indexed vector nodes)]
      (let [[x y z] (:position node)
            offset (* idx 3)]
        (aset positions offset (* sphere-radius (or x 0)))
        (aset positions (+ offset 1) (* sphere-radius (or y 0)))
        (aset positions (+ offset 2) (* sphere-radius (or z 0)))))
    (doseq [[idx link] (map-indexed vector links*)]
      (aset link-array (* idx 2) (or (:source-idx link) 0))
      (aset link-array (+ (* idx 2) 1) (or (:target-idx link) 0)))
    {:positions positions :links link-array}))

(defn- start! [canvas-el embedding-map {:keys [on-status! on-tooltip! get-latest] :as callbacks} renderer-type]
  (destroy!)
  (.replaceChildren canvas-el)
  (on-status! :loading)
  (rf/dispatch [::events/map-set-renderer-type nil])
  (rf/dispatch [::events/map-set-status :loading])
  (try
    (let [nodes (:nodes embedding-map)
          links (:links embedding-map)
          index-by-id (into {} (map-indexed (fn [idx node] [(:id node) idx])) nodes)
          links* (mapv (fn [link]
                         (assoc link
                                :source-idx (get index-by-id (:source link))
                                :target-idx (get index-by-id (:target link))))
                       links)
          latest-state (or (when get-latest (get-latest)) {})
          theme-name (or (:theme-name latest-state) "gemini")
          map-state (or (:map-state latest-state) {:filter "all" :query "" :show-links true :color-mode :type})
          config (build-config nodes on-tooltip! (theme-type-colors) theme-name)
          graph (if (= renderer-type :three)
                  (three/create-graph canvas-el config)
                  (cosmos/Graph. canvas-el config))]
      (swap! engine assoc
             :nodes nodes
             :index-by-id index-by-id
             :links links*
             :graph graph
             :renderer-type renderer-type
             :last-theme theme-name)
      (-> (.-ready graph)
          (.then
           (fn []
             (let [{:keys [positions links]} (build-geometry nodes links*)]
               (.setPointPositions graph positions #js {:dimensions 3 :dontRescale true})
               (.setLinks graph links)
               (apply-point-style! graph nodes map-state)
               (apply-link-style! graph nodes links* map-state theme-name)
               (.render graph)
               (on-status! :ready)
               (rf/dispatch [::events/map-set-renderer-type renderer-type])
               (rf/dispatch [::events/map-set-status :ready]))))
          (.catch
           (fn [error]
             (handle-start-error! canvas-el embedding-map callbacks renderer-type error)))))
    (catch :default error
      (handle-start-error! canvas-el embedding-map callbacks renderer-type error))))

(defn- tooltip-view [tooltip]
  (when (:visible? @tooltip)
    (let [node (:node @tooltip)]
      [:div.cosmograph-tooltip
       {:style {:left (str (:x @tooltip) "px") :top (str (:y @tooltip) "px")}}
       [:strong (:label node)]
       [:span (:group node)]])))

(defn- graph-canvas [embedding-map autoload?]
  (let [status (r/atom (if autoload? :armed :idle))
        tooltip (r/atom {:visible? false})
        canvas-ref (atom nil)
        wrap-ref (atom nil)
        latest (atom nil)
        observer (atom nil)
        callbacks {:on-status! #(reset! status %)
                   :get-latest #(deref latest)
                   :on-tooltip! (fn [node event]
                                  (if (and node event @wrap-ref)
                                    (let [rect (.getBoundingClientRect @wrap-ref)]
                                      (reset! tooltip
                                              {:visible? true
                                               :node node
                                               :x (max 8 (min (+ (- (.-clientX event) (.-left rect)) 14)
                                                              (- (.-width rect) 220)))
                                               :y (max 8 (min (+ (- (.-clientY event) (.-top rect)) 14)
                                                              (- (.-height rect) 90)))}))
                                    (reset! tooltip {:visible? false})))}
        start-fn (fn [] (start! @canvas-ref embedding-map callbacks :cosmos))
        three-start-fn (fn [] (start! @canvas-ref embedding-map callbacks :three))]
    (r/create-class
     {:component-did-mount
      (fn []
        (when (and autoload? (exists? js/IntersectionObserver) @wrap-ref)
          (let [obs (js/IntersectionObserver.
                     (fn [entries obs-instance]
                       (when (some #(.-isIntersecting %) (array-seq entries))
                         (.disconnect obs-instance)
                         (reset! observer nil)
                         (start-fn)))
                     #js {:rootMargin "360px 0px"})]
            (reset! observer obs)
            (.observe obs @wrap-ref))))
      :component-did-update
      (fn [] (update-visibility! @latest))
      :component-will-unmount
      (fn []
        (when @observer (.disconnect @observer))
        (destroy!))
      :reagent-render
      (fn []
        (let [map-state @(rf/subscribe [::subs/map-state])
              theme-name @(rf/subscribe [::subs/theme])
              renderer-type (:renderer-type map-state)
              nodes (:nodes embedding-map)
              link-count (count (:links embedding-map))]
          (reset! latest {:map-state map-state :theme-name theme-name})
          [:div.cosmograph-visual {:ref (fn [el] (reset! wrap-ref el))}
           [:div.cosmograph-canvas {:ref (fn [el] (reset! canvas-ref el))}]
           (when (and (= @status :ready) renderer-type)
             [:button.cosmograph-action.cosmograph-renderer-switch
              {:type "button"
               :on-click (if (= renderer-type :three) start-fn three-start-fn)}
              (if (= renderer-type :three) "Use Cosmograph" "Use Three.js")])
           (when (contains? #{:idle :armed :loading :error} @status)
             [:div.cosmograph-canvas-placeholder {:role "status"}
              [:h3 (if (= @status :error)
                     "The 3D graph could not start"
                     "Explore the knowledge graph")]
              [:p (case @status
                    :error "Cosmograph and Three.js could not initialize WebGL. The searchable node list below is still available."
                    :loading "Initializing the GPU-accelerated graph engine and checking the Three.js fallback."
                    (str (count nodes) " nodes and " link-count " semantic links. Drag to orbit in 3D, scroll to zoom, and click a point for details."))]
              (when (contains? #{:idle :armed :error} @status)
                [:div.cosmograph-load-actions
                 [:button.btn.btn-primary.cosmograph-load
                  {:type "button" :on-click (if (= @status :error) three-start-fn start-fn)}
                  (if (= @status :error) "Try Three.js again" "Load 3D graph")]
                 [:button.btn.btn-secondary.cosmograph-three-start
                  {:type "button" :on-click (if (= @status :error) start-fn three-start-fn)}
                  (if (= @status :error) "Try Cosmograph" "Use Three.js")]])
              [:small (if autoload?
                        "Cosmograph loads near the viewport · automatic Three.js fallback"
                        "Choose Cosmograph or Three.js · GPU-accelerated spherical layout")]])
           [tooltip-view tooltip]]))})))

(defn- details-view []
  (let [node @(rf/subscribe [::subs/map-selected-node])]
    [:div.cosmograph-details {:aria-live "polite"}
     (if-not node
       [:div.cosmograph-details-empty
        [:h3 "Select a node"]
        [:p "Click a point in the 3D graph or an item below to see its story and connections."]]
       [:<>
        [:span.cosmograph-detail-type (get type-labels (:type node) (:type node))]
        [:h3.cosmograph-detail-title (or (:fullName node) (:label node))]
        [:p.cosmograph-detail-group (:group node)]
        [:p.cosmograph-detail-description (:description node)]
        (when-let [url (util/safe-external-url (:url node))]
          [:a.cosmograph-detail-link {:href url :target "_blank" :rel "noopener noreferrer"}
           "Visit resource →"])])]))

(defn- sidebar-view [embedding-map]
  (let [map-state @(rf/subscribe [::subs/map-state])
        filtered @(rf/subscribe [::subs/map-filtered-nodes])
        total (count (:nodes embedding-map))]
    [:aside.cosmograph-sidebar {:aria-label "Graph nodes"}
     [:input.cosmograph-search-input
      {:type "search"
       :placeholder "Search nodes…"
       :aria-label "Search graph nodes"
       :value (:query map-state)
       :on-change (fn [e] (rf/dispatch [::events/map-set-query (.. e -target -value)]))}]
     [details-view]
     [:p.cosmograph-list-count (str (count filtered) " of " total " nodes")]
     [:div.cosmograph-list
      (if (empty? filtered)
        [:p.cosmograph-empty-list "No nodes match this filter."]
        (for [node filtered]
          ^{:key (:id node)}
          [:button.cosmograph-list-item
           {:type "button"
            :class (when (= (:selected-id map-state) (:id node)) "is-selected")
            :aria-pressed (str (= (:selected-id map-state) (:id node)))
            :on-click #(rf/dispatch [::events/map-select (:id node)])}
           [:span {:class (str "cosmograph-list-dot " (:type node))}]
           [:span
            [:span.cosmograph-list-label (:label node)]
            [:span.cosmograph-list-group (:group node)]]]))]]))

(defn embedding-map-section [view]
  (let [embedding-map @(rf/subscribe [::subs/embedding-map])
        map-state @(rf/subscribe [::subs/map-state])
        autoload? (boolean (get-in view [:embedding :autoload]))]
    [:section#embedding-map.section.embedding-section
     [:div.container
      (ui/section-header view "embedding-map"
                         {:eyebrow "Semantic view"
                          :title "My career in embedding space"
                          :subtitle "Companies, education, and skills mapped from their meaning onto a 3D sphere—not from a hand-drawn org chart. Drag to orbit the sphere and select a node to learn more."})
      (if-not embedding-map
        [:p.embedding-error "The knowledge graph is temporarily unavailable."]
        [:div.cosmograph-shell
         [:div.cosmograph-meta
          [:div.cosmograph-meta-left
           [:span.cosmograph-cache-badge
            {:title (str (:modelId embedding-map) " embeddings precomputed · Cosmograph Cosmos with Three.js fallback")}
            (str (:model embedding-map) " · " (:dimension embedding-map) "d "
                 (str/upper-case (str (:dtype embedding-map))) " · GPU-accelerated")]
           [:span.cosmograph-meta-note
            (case (:renderer-type map-state)
              :three "Three.js · glowing nodes · spherical 3D"
              :cosmos "Cosmograph Cosmos · spherical 3D"
              "Cosmograph + Three.js fallback · spherical 3D")]]
          [:div.cosmograph-legend
           (for [[t label] [["company" "Companies"] ["education" "Education"] ["skill" "Skills"]]]
             ^{:key t}
             [:span [:span {:class (str "cosmograph-legend-dot " t)}] label])]]
         [:div.cosmograph-toolbar
          [:div.cosmograph-filters {:role "group" :aria-label "Filter nodes by type"}
           (for [[value label] [["all" "All"] ["company" "Companies"] ["education" "Education"] ["skill" "Skills"]]]
             ^{:key value}
             [:button.cosmograph-filter
              {:type "button"
               :aria-pressed (str (= value (:filter map-state)))
               :on-click #(rf/dispatch [::events/map-set-filter value])}
              label])]
          [:div.cosmograph-actions
           [:div.cosmograph-filters {:role "group" :aria-label "Color mode"}
            (for [[value label] [["type" "Type"] ["spherical" "Sphere"]]]
              ^{:key value}
              [:button.cosmograph-filter
               {:type "button"
                :aria-pressed (str (= (keyword value) (or (:color-mode map-state) :type)))
                :on-click #(rf/dispatch [::events/map-set-color-mode (keyword value)])}
               label])]
           [:label.cosmograph-toggle
            [:input {:type "checkbox"
                     :checked (:show-links map-state)
                     :aria-label "Show semantic links"
                     :on-change (fn [e] (rf/dispatch [::events/map-toggle-links (.. e -target -checked)]))}]
            "Links"]
           [:button.cosmograph-action
            {:type "button"
             :disabled (not= :ready (:status map-state))
             :on-click (fn [] (when-let [g (:graph @engine)] (.fitView g 600 0.15)))}
            "Reset view"]]]
         [:div.cosmograph-layout
          [graph-canvas embedding-map autoload?]
          [sidebar-view embedding-map]]
         [:p.cosmograph-footnote
          (str (:dimension embedding-map) "-dimensional " (:model embedding-map)
               " vectors → 3-component UMAP projected onto a unit sphere → rendered with Cosmograph Cosmos or Three.js. "
               "Larger glowing nodes and fine semantic links stay on the spherical surface; drag to orbit, scroll to zoom, click nodes for details. "
               "Switch between type-based and spherical (position-hue) coloring in the toolbar.")]])]]))

(viz/register-section! "embedding-map" embedding-map-section)
