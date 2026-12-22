(ns cv.embedding-three
  "Three.js spherical graph renderer with a Cosmograph-compatible adapter."
  (:require ["three/src/scenes/Scene.js" :refer [Scene]]
            ["three/src/cameras/PerspectiveCamera.js" :refer [PerspectiveCamera]]
            ["three/src/renderers/WebGLRenderer.js" :refer [WebGLRenderer]]
            ["three/src/math/Color.js" :refer [Color]]
            ["three/src/math/Vector2.js" :refer [Vector2]]
            ["three/src/math/Vector3.js" :refer [Vector3]]
            ["three/src/scenes/FogExp2.js" :refer [FogExp2]]
            ["three/src/geometries/SphereGeometry.js" :refer [SphereGeometry]]
            ["three/src/materials/MeshBasicMaterial.js" :refer [MeshBasicMaterial]]
            ["three/src/materials/LineBasicMaterial.js" :refer [LineBasicMaterial]]
            ["three/src/materials/SpriteMaterial.js" :refer [SpriteMaterial]]
            ["three/src/objects/Mesh.js" :refer [Mesh]]
            ["three/src/objects/LineSegments.js" :refer [LineSegments]]
            ["three/src/objects/Sprite.js" :refer [Sprite]]
            ["three/src/core/BufferGeometry.js" :refer [BufferGeometry]]
            ["three/src/core/BufferAttribute.js" :refer [BufferAttribute]]
            ["three/src/core/Raycaster.js" :refer [Raycaster]]
            ["three/src/textures/CanvasTexture.js" :refer [CanvasTexture]]
            ["three/src/constants.js" :refer [SRGBColorSpace AdditiveBlending]]
            [clojure.string :as str]))

(def ^:private position-scale 0.002)
(def ^:private node-scale 0.025)
(def ^:private camera-distance 9.5)
(def ^:private min-radius 2.4)
(def ^:private max-radius 22.0)

(defn- css-var [name fallback]
  (let [v (.getPropertyValue (.getComputedStyle js/window (.-documentElement js/document)) name)]
    (if (str/blank? v) fallback (str/trim v))))

(defn- reduced-motion? []
  (and (exists? js/matchMedia)
       (.-matches (.matchMedia js/window "(prefers-reduced-motion: reduce)"))))

(defn- make-node-texture []
  (let [canvas (.createElement js/document "canvas")
        ctx (.getContext canvas "2d")]
    (set! (.-width canvas) 128)
    (set! (.-height canvas) 128)
    (when-not ctx
      (throw (js/Error. "A 2D canvas is required for graph nodes")))
    (let [gradient (.createRadialGradient ctx 64 64 3 64 64 62)]
      (.addColorStop gradient 0 "rgba(255,255,255,1)")
      (.addColorStop gradient 0.28 "rgba(255,255,255,1)")
      (.addColorStop gradient 0.55 "rgba(255,255,255,0.72)")
      (.addColorStop gradient 1 "rgba(255,255,255,0)")
      (set! (.-fillStyle ctx) gradient)
      (.fillRect ctx 0 0 128 128))
    (CanvasTexture. canvas)))

(defn- update-node-visuals! [state]
  (let [s @state]
    (doseq [[idx sprite] (map-indexed vector (:sprites s))]
      (let [material (.-material sprite)
            colors (:point-colors s)
            sizes (:point-sizes s)
            color-idx (* idx 4)
            r (if colors (aget colors color-idx) 1)
            g (if colors (aget colors (+ color-idx 1)) 1)
            b (if colors (aget colors (+ color-idx 2)) 1)
            alpha (if colors (aget colors (+ color-idx 3)) 1)
            size (if sizes (aget sizes idx) 11)]
        (.setRGB (.-color material) r g b)
        (set! (.-opacity material) alpha)
        (.setScalar (.-scale sprite) (* size node-scale))))))

(defn- rebuild-nodes! [state]
  (let [s @state
        positions (:positions s)]
    (doseq [sprite (:sprites s)]
      (.remove (:scene s) sprite)
      (.dispose (.-material sprite)))
    (let [sprites (atom [])
          texture (:texture s)]
      (when positions
        (dotimes [idx (quot (.-length positions) 3)]
          (let [offset (* idx 3)
                material (SpriteMaterial.
                          #js {:map texture
                               :color 0xffffff
                               :transparent true
                               :opacity 1
                               :alphaTest 0.01
                               :depthWrite false
                               :blending AdditiveBlending})
                sprite (Sprite. material)]
            (.set (.-position sprite)
                  (* position-scale (aget positions offset))
                  (* position-scale (aget positions (+ offset 1)))
                  (* position-scale (aget positions (+ offset 2))))
            (set! (.-userData sprite) #js {:nodeIndex idx})
            (.add (:scene s) sprite)
            (swap! sprites conj sprite))))
      (swap! state assoc :sprites @sprites))
    (update-node-visuals! state)))

(defn- update-link-visuals! [state]
  (let [s @state
        colors (:link-colors s)
        widths (:link-widths s)
        color-array (:link-color-array s)]
    (when (and colors color-array)
      (dotimes [idx (quot (.-length colors) 4)]
        (let [offset (* idx 4)
              alpha (aget colors (+ offset 3))
              width (if widths (aget widths idx) 0.5)
              strength (* alpha (max 0.2 width))
              r (* (aget colors offset) strength)
              g (* (aget colors (+ offset 1)) strength)
              b (* (aget colors (+ offset 2)) strength)]
          (dotimes [endpoint 2]
            (let [target (* (+ (* idx 2) endpoint) 3)]
              (aset color-array target r)
              (aset color-array (+ target 1) g)
              (aset color-array (+ target 2) b)))))
      (set! (.-needsUpdate (:link-color-attribute s)) true))))

(defn- rebuild-links! [state]
  (let [s @state
        indices (:link-indices s)
        positions (:positions s)]
    (when (and indices positions)
      (when-let [old (:links-object s)]
        (.remove (:scene s) old)
        (.dispose (.-geometry old)))
      (let [link-count (quot (.-length indices) 2)
            line-positions (js/Float32Array. (* 6 link-count))
            line-colors (js/Float32Array. (* 6 link-count))]
        (dotimes [idx link-count]
          (let [source (aget indices (* idx 2))
                target (aget indices (+ (* idx 2) 1))
                source-offset (* source 3)
                target-offset (* target 3)
                output-offset (* idx 6)]
            (aset line-positions output-offset (* position-scale (aget positions source-offset)))
            (aset line-positions (+ output-offset 1) (* position-scale (aget positions (+ source-offset 1))))
            (aset line-positions (+ output-offset 2) (* position-scale (aget positions (+ source-offset 2))))
            (aset line-positions (+ output-offset 3) (* position-scale (aget positions target-offset)))
            (aset line-positions (+ output-offset 4) (* position-scale (aget positions (+ target-offset 1))))
            (aset line-positions (+ output-offset 5) (* position-scale (aget positions (+ target-offset 2))))))
        (let [geometry (BufferGeometry.)
              color-attribute (BufferAttribute. line-colors 3)
              line (LineSegments. geometry (:link-material s))]
          (.setAttribute geometry "position" (BufferAttribute. line-positions 3))
          (.setAttribute geometry "color" color-attribute)
          (.add (:scene s) line)
          (swap! state assoc
                 :links-object line
                 :link-color-array line-colors
                 :link-color-attribute color-attribute)
          (update-link-visuals! state))))))

(defn- resize! [state]
  (let [s @state
        width (max 1 (.-clientWidth (:container s)))
        height (max 1 (.-clientHeight (:container s)))]
    (set! (.. (:camera s) -aspect) (/ width height))
    (.updateProjectionMatrix (:camera s))
    (.setSize (:renderer s) width height false)))

(defn- update-camera! [state]
  (let [s @state
        target (:target s)
        theta (:theta s)
        phi (:phi s)
        radius (:radius s)]
    (.set (.-position (:camera s))
          (+ (.-x target) (* radius (js/Math.sin phi) (js/Math.sin theta)))
          (+ (.-y target) (* radius (js/Math.cos phi)))
          (+ (.-z target) (* radius (js/Math.sin phi) (js/Math.cos theta))))
    (.lookAt (:camera s) target)))

(defn- render-once! [state]
  (update-camera! state)
  (.render (:renderer @state) (:scene @state) (:camera @state)))

(defn- clamp-radius [radius]
  (max min-radius (min max-radius radius)))

(defn- zoom-by! [state factor]
  (let [next (clamp-radius (* (:radius @state) factor))]
    (swap! state assoc :radius next)
    (render-once! state)))

(defn- reset-view! [state]
  (swap! state assoc
         :theta 0
         :phi (/ js/Math.PI 2)
         :radius camera-distance)
  (.set (:target @state) 0 0 0)
  (render-once! state))

(defn- focus-node! [state idx]
  (let [s @state
        positions (:positions s)]
    (when (and positions (>= idx 0) (< idx (quot (.-length positions) 3)))
      (let [offset (* idx 3)
            x (* position-scale (aget positions offset))
            y (* position-scale (aget positions (+ offset 1)))
            z (* position-scale (aget positions (+ offset 2)))]
        (.set (:target s) x y z)
        (swap! state assoc :radius 5.5)
        (render-once! state)))))

(declare animate!)

(defn- animate! [state]
  (let [s @state]
    (when (:running? s)
      (swap! state assoc :animation-id (js/requestAnimationFrame #(animate! state)))
      (when (and (not (.-hidden js/document)) (not= false (:in-view? s)))
        (when (and (:auto-rotate? s) (not (:dragging? s)))
          (swap! state update :theta + 0.001))
        (render-once! state)))))

(defn- start-render! [state]
  (when-not (:running? @state)
    (swap! state assoc :running? true)
    (animate! state)))

(defn- pick-node [state event]
  (let [s @state
        rect (.getBoundingClientRect (:dom s))
        width (max 1 (.-width rect))
        height (max 1 (.-height rect))
        x (* 2 (/ (- (.-clientX event) (.-left rect)) width))
        y (* -2 (/ (- (.-clientY event) (.-top rect)) height))]
    (.set (:pointer s) (- x 1) (+ y 1))
    (.setFromCamera (:raycaster s) (:pointer s) (:camera s))
    (let [hits (.intersectObjects (:raycaster s) (:sprites s) false)]
      (when (pos? (.-length hits))
        (.-nodeIndex (.-userData (.-object (aget hits 0))))))))

(defn- hover-node! [state event]
  (let [idx (pick-node state event)
        previous (:hovered-index @state)
        config (:config @state)]
    (swap! state assoc :hovered-index idx)
    (set! (.. (:dom @state) -style -cursor) (if (some? idx) "pointer" "grab"))
    (cond
      (some? idx)
      (when-let [callback (.-onPointMouseOver config)]
        (callback idx nil event nil nil))

      (some? previous)
      (when-let [callback (.-onPointMouseOut config)]
        (callback event)))))

(defn- pinch-distance [pointers]
  (let [[[x1 y1] [x2 y2]] (take 2 (vals pointers))]
    (js/Math.hypot (- x2 x1) (- y2 y1))))

(defn- pointer-move! [state event]
  (let [pid (.-pointerId event)
        pointers (get @state :pointers {})]
    (when (contains? pointers pid)
      (swap! state assoc-in [:pointers pid] [(.-clientX event) (.-clientY event)]))
    (let [updated (get @state :pointers {})]
      (cond
        (>= (count updated) 2)
        (let [dist (pinch-distance updated)
              prev (:pinch-distance @state)]
          (when (and prev (pos? prev) (pos? dist))
            (zoom-by! state (/ prev dist)))
          (swap! state assoc :pinch-distance dist :dragging? true))

        (:dragging? @state)
        (let [last (:last-pointer @state)
              dx (- (.-clientX event) (.-x last))
              dy (- (.-clientY event) (.-y last))]
          (swap! state assoc
                 :theta (- (:theta @state) (* dx 0.005))
                 :phi (max 0.15 (min (- js/Math.PI 0.15)
                                     (- (:phi @state) (* dy 0.005))))
                 :last-pointer #js {:x (.-clientX event) :y (.-clientY event)})
          (set! (.. (:dom @state) -style -cursor) "grabbing")
          (render-once! state)
          (when (some? (:hovered-index @state))
            (when-let [callback (.-onPointMouseOut (:config @state))]
              (callback event))
            (swap! state assoc :hovered-index nil)))

        :else
        (hover-node! state event)))))

(defn- pointer-leave! [state event]
  (when (some? (:hovered-index @state))
    (when-let [callback (.-onPointMouseOut (:config @state))]
      (callback event)))
  (when (empty? (get @state :pointers {}))
    (swap! state assoc :hovered-index nil :dragging? false :pinch-distance nil)
    (set! (.. (:dom @state) -style -cursor) "grab")))

(defn- pointer-down! [state event]
  (let [pid (.-pointerId event)
        dom (:dom @state)]
    (when (fn? (.-setPointerCapture dom))
      (try (.setPointerCapture dom pid) (catch :default _)))
    (swap! state update :pointers assoc pid [(.-clientX event) (.-clientY event)])
    (let [pointers (get @state :pointers {})]
      (if (>= (count pointers) 2)
        (swap! state assoc :pinch-distance (pinch-distance pointers) :dragging? true)
        (swap! state assoc
               :pointer-down #js {:x (.-clientX event) :y (.-clientY event)}
               :last-pointer #js {:x (.-clientX event) :y (.-clientY event)}
               :pinch-distance nil
               :dragging? true)))
    (set! (.. dom -style -cursor) "grabbing")))

(defn- pointer-up! [state event]
  (let [pid (.-pointerId event)
        dom (:dom @state)]
    (when (fn? (.-releasePointerCapture dom))
      (try (.releasePointerCapture dom pid) (catch :default _)))
    (swap! state update :pointers dissoc pid)
    (let [remaining (get @state :pointers {})]
      (if (empty? remaining)
        (do
          (swap! state assoc :dragging? false :pinch-distance nil)
          (set! (.. dom -style -cursor) "grab"))
        (let [[x y] (first (vals remaining))]
          (swap! state assoc :pinch-distance nil :last-pointer #js {:x x :y y}))))))

(defn- wheel! [state event]
  (.preventDefault event)
  (let [unit (case (.-deltaMode event) 1 16 2 100 1)
        delta (* (.-deltaY event) unit)]
    (zoom-by! state (js/Math.exp (* delta 0.0012)))))

(defn- key-down! [state event]
  (case (.-key event)
    ("+" "=") (do (.preventDefault event) (zoom-by! state 0.8))
    ("-" "_") (do (.preventDefault event) (zoom-by! state 1.25))
    "0" (do (.preventDefault event) (reset-view! state))
    "ArrowLeft" (do (.preventDefault event) (swap! state update :theta - 0.12) (render-once! state))
    "ArrowRight" (do (.preventDefault event) (swap! state update :theta + 0.12) (render-once! state))
    "ArrowUp" (do (.preventDefault event) (swap! state update :phi #(max 0.15 (- % 0.12))) (render-once! state))
    "ArrowDown" (do (.preventDefault event) (swap! state update :phi #(min (- js/Math.PI 0.15) (+ % 0.12))) (render-once! state))
    nil))

(defn- click! [state event]
  (let [down (:pointer-down @state)
        movement (if down
                   (js/Math.hypot (- (.-clientX event) (.-x down))
                                  (- (.-clientY event) (.-y down)))
                   0)]
    (when (< movement 5)
      (if-let [idx (pick-node state event)]
        (when-let [callback (.-onClick (:config @state))]
          (callback idx nil event))
        (when-let [callback (.-onBackgroundClick (:config @state))]
          (callback event))))))

(defn- destroy! [state]
  (let [s @state]
    (swap! state assoc :running? false)
    (when-let [animation-id (:animation-id s)]
      (js/cancelAnimationFrame animation-id))
    (when-let [vis-observer (:visibility-observer s)]
      (.disconnect vis-observer))
    (when-let [observer (:resize-observer s)]
      (.disconnect observer))
    (when-let [listener (:resize-listener s)]
      (.removeEventListener js/window "resize" listener))
    (doseq [[event-name handler] (:listeners s)]
      (.removeEventListener (:dom s) (name event-name) handler))
    (doseq [sprite (:sprites s)]
      (.remove (:scene s) sprite)
      (.dispose (.-material sprite)))
    (when-let [links (:links-object s)]
      (.remove (:scene s) links)
      (.dispose (.-geometry links)))
    (.dispose (:link-material s))
    (.remove (:scene s) (:sphere s))
    (.dispose (.-geometry (:sphere s)))
    (.dispose (.-material (:sphere s)))
    (.dispose (:texture s))
    (.dispose (:renderer s))
    (.replaceChildren (:container s))
    (reset! state {:running? false})))

(defn create-graph [container config]
  (let [width (max 1 (.-clientWidth container))
        height (max 1 (.-clientHeight container))
        scene (Scene.)
        camera (PerspectiveCamera. 45 (/ width height) 0.1 100)
        renderer (WebGLRenderer. #js {:antialias true
                                      :alpha true
                                      :powerPreference "high-performance"})
        dom (.-domElement renderer)
        texture (make-node-texture)
        sphere (Mesh. (SphereGeometry. 4 32 20)
                      (MeshBasicMaterial.
                       #js {:color (Color. (css-var "--color-primary" "#818cf8"))
                            :wireframe true
                            :transparent true
                            :opacity 0.14
                            :depthWrite false}))
        link-material (LineBasicMaterial.
                       #js {:vertexColors true
                            :transparent true
                            :opacity 0.68
                            :linewidth 0.5
                            :depthWrite false
                            :blending AdditiveBlending})
        background (css-var "--color-bg" "#0a0a0f")
        state (atom {:renderer renderer
                     :scene scene
                     :camera camera
                     :target (Vector3.)
                     :theta 0
                     :phi (/ js/Math.PI 2)
                     :radius camera-distance
                     :auto-rotate? (not (reduced-motion?))
                     :in-view? true
                     :dragging? false
                     :pointers {}
                     :pinch-distance nil
                     :container container
                     :dom dom
                     :config config
                     :texture texture
                     :sphere sphere
                     :link-material link-material
                     :sprites []
                     :raycaster (Raycaster.)
                     :pointer (Vector2.)
                     :running? false})]
    (.appendChild container dom)
    (.setPixelRatio renderer (min (or (.-devicePixelRatio js/window) 1) 2))
    (.setSize renderer width height false)
    (set! (.-outputColorSpace renderer) SRGBColorSpace)
    (.setClearColor renderer (Color. background) 0)
    (set! (.-fog scene) (FogExp2. (Color. background) 0.025))
    (set! (.. dom -style -touchAction) "none")
    (set! (.. dom -style -cursor) "grab")
    (set! (.-tabIndex dom) 0)
    (.setAttribute dom "aria-label" "Interactive 3D spherical embedding graph. Drag to orbit, scroll or pinch to zoom, use arrow keys to rotate, plus and minus to zoom, 0 to reset.")
    (.add scene sphere)
    (reset-view! state)
    (let [resize-listener #(resize! state)
          resize-observer (when (exists? js/ResizeObserver)
                            (js/ResizeObserver. resize-listener))
          visibility-observer (when (exists? js/IntersectionObserver)
                                (js/IntersectionObserver.
                                 (fn [entries _]
                                   (swap! state assoc :in-view?
                                          (boolean (some #(.-isIntersecting %) (array-seq entries)))))
                                 #js {:rootMargin "120px 0px"}))
          listeners {:pointermove #(pointer-move! state %)
                     :pointerleave #(pointer-leave! state %)
                     :pointerdown #(pointer-down! state %)
                     :pointerup #(pointer-up! state %)
                     :pointercancel #(pointer-up! state %)
                     :keydown #(key-down! state %)
                     :wheel #(wheel! state %)
                     :click #(click! state %)}]
      (if resize-observer
        (.observe resize-observer container)
        (.addEventListener js/window "resize" resize-listener))
      (when visibility-observer
        (.observe visibility-observer container))
      (doseq [[event-name handler] listeners]
        (if (= event-name :wheel)
          (.addEventListener dom "wheel" handler #js {:passive false})
          (.addEventListener dom (name event-name) handler)))
      (swap! state assoc
             :resize-observer resize-observer
             :visibility-observer visibility-observer
             :resize-listener (when-not resize-observer resize-listener)
             :listeners listeners))
    (let [api #js {:ready (js/Promise.resolve)
                   :setPointPositions (fn [positions & _opts]
                                        (swap! state assoc :positions positions)
                                        (rebuild-nodes! state)
                                        (rebuild-links! state))
                   :setPointColors (fn [colors]
                                     (swap! state assoc :point-colors colors)
                                     (update-node-visuals! state))
                   :setPointSizes (fn [sizes]
                                    (swap! state assoc :point-sizes sizes)
                                    (update-node-visuals! state))
                   :setLinks (fn [indices]
                               (swap! state assoc :link-indices indices)
                               (rebuild-links! state))
                   :setLinkColors (fn [colors]
                                    (swap! state assoc :link-colors colors)
                                    (update-link-visuals! state))
                   :setLinkWidths (fn [widths]
                                    (swap! state assoc :link-widths widths)
                                    (update-link-visuals! state))
                   :setConfigPartial (fn [partial]
                                       (when-let [value (.-backgroundColor partial)]
                                         (.setClearColor renderer (Color. value) 0)
                                         (set! (.-fog scene) (FogExp2. (Color. value) 0.025)))
                                       (when-let [indices (.-highlightedPointIndices partial)]
                                         (swap! state assoc :highlighted-indices indices)))
                   :zoomToPointByIndex (fn [idx & _] (focus-node! state idx))
                   :zoomBy (fn [factor] (zoom-by! state (or factor 1)))
                   :fitView (fn [& _] (reset-view! state))
                   :render (fn [] (start-render! state))
                   :destroy (fn [] (destroy! state))}]
      (.render renderer scene camera)
      api)))
