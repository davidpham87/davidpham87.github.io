(ns cv.background
  "Google-style animated ThreeJS background: floating wireframe geometry and particles."
  (:require ["three/src/Three.js" :as THREE]
            [clojure.string :as str]))

(defonce ^:private state
  (atom {:renderer nil :scene nil :camera nil :shapes [] :animation-id nil
         :running? false :time 0 :on-theme-change nil}))

(defn- css-var [name fallback]
  (let [v (.getPropertyValue (.getComputedStyle js/window (.-documentElement js/document)) name)]
    (if (str/blank? v) fallback (str/trim v))))

(defn- hex->rgb [hex]
  (let [cleaned (str/replace (str hex) #"#" "")
        full (if (= 3 (count cleaned))
               (apply str (map (fn [c] (str c c)) cleaned))
               cleaned)
        n (js/parseInt full 16)]
    [(/ (bit-and (unsigned-bit-shift-right n 16) 255) 255)
     (/ (bit-and (unsigned-bit-shift-right n 8) 255) 255)
     (/ (bit-and n 255) 255)]))

(defn- palette []
  [(hex->rgb (css-var "--color-primary" "#4285f4"))
   (hex->rgb (css-var "--color-accent" "#9b72cb"))
   [0.957 0.612 0.071]
   [0.094 0.502 0.220]
   [0.851 0.259 0.216]])

(defn- reduced-motion? []
  (and (exists? js/matchMedia)
       (.-matches (.matchMedia js/window "(prefers-reduced-motion: reduce)"))))

(defn- build-shapes [scene]
  (let [colors (palette)
        geometries [(THREE/IcosahedronGeometry. 1 0)
                    (THREE/OctahedronGeometry. 1 0)
                    (THREE/TetrahedronGeometry. 1 0)
                    (THREE/TorusGeometry. 0.8 0.3 8 16)
                    (THREE/BoxGeometry. 1 1 1)]
        shapes (atom [])]
    (dotimes [i 24]
      (let [geometry (nth geometries (mod i (count geometries)))
            color (nth colors (mod i (count colors)))
            material (THREE/MeshBasicMaterial.
                      #js {:color (THREE/Color. (nth color 0) (nth color 1) (nth color 2))
                           :wireframe true
                           :transparent true
                           :opacity (+ 0.08 (* (js/Math.random) 0.12))})
            mesh (THREE/Mesh. geometry material)]
        (.set (.-position mesh)
              (* (- (js/Math.random) 0.5) 80)
              (* (- (js/Math.random) 0.5) 60)
              (- (* (- (js/Math.random) 0.5) 40) 10))
        (.set (.-rotation mesh)
              (* (js/Math.random) js/Math.PI)
              (* (js/Math.random) js/Math.PI)
              (* (js/Math.random) js/Math.PI))
        (.setScalar (.-scale mesh) (+ 0.5 (* (js/Math.random) 2.5)))
        (set! (.-userData mesh)
              #js {:rotationSpeed #js {:x (* (- (js/Math.random) 0.5) 0.003)
                                       :y (* (- (js/Math.random) 0.5) 0.003)
                                       :z (* (- (js/Math.random) 0.5) 0.002)}
                   :floatSpeed (+ 0.2 (* (js/Math.random) 0.5))
                   :floatOffset (* (js/Math.random) js/Math.PI 2)
                   :baseY (.. mesh -position -y)
                   :driftSpeed (* (- (js/Math.random) 0.5) 0.01)})
        (.add scene mesh)
        (swap! shapes conj mesh)))
    ;; Particle field
    (let [particle-count 200
          positions (js/Float32Array. (* particle-count 3))
          color-arr (js/Float32Array. (* particle-count 3))]
      (dotimes [i particle-count]
        (aset positions (* i 3) (* (- (js/Math.random) 0.5) 100))
        (aset positions (+ (* i 3) 1) (* (- (js/Math.random) 0.5) 80))
        (aset positions (+ (* i 3) 2) (- (* (- (js/Math.random) 0.5) 50) 20))
        (let [color (nth colors (mod i (count colors)))]
          (aset color-arr (* i 3) (nth color 0))
          (aset color-arr (+ (* i 3) 1) (nth color 1))
          (aset color-arr (+ (* i 3) 2) (nth color 2))))
      (let [geometry (THREE/BufferGeometry.)
            material (THREE/PointsMaterial. #js {:size 0.15
                                                 :vertexColors true
                                                 :transparent true
                                                 :opacity 0.4
                                                 :sizeAttenuation true})
            particles (THREE/Points. geometry material)]
        (.setAttribute geometry "position" (THREE/BufferAttribute. positions 3))
        (.setAttribute geometry "color" (THREE/BufferAttribute. color-arr 3))
        (set! (.-userData particles) #js {:isParticles true})
        (.add scene particles)
        (swap! shapes conj particles)))
    @shapes))

(defn- animate! []
  (let [{:keys [renderer scene camera shapes running?]} @state]
    (when running?
      (swap! state assoc :animation-id (js/requestAnimationFrame animate!))
      (when-not (.-hidden js/document)
        (swap! state update :time + 0.005)
        (let [time (:time @state)]
          (doseq [shape shapes]
            (if (.. shape -userData -isParticles)
              (do (set! (.. shape -rotation -y) (* time 0.05))
                  (set! (.. shape -rotation -x) (* time 0.02)))
              (let [data (.-userData shape)
                    rot-speed (.-rotationSpeed data)]
                (set! (.. shape -rotation -x) (+ (.. shape -rotation -x) (.-x rot-speed)))
                (set! (.. shape -rotation -y) (+ (.. shape -rotation -y) (.-y rot-speed)))
                (set! (.. shape -rotation -z) (+ (.. shape -rotation -z) (.-z rot-speed)))
                (set! (.. shape -position -y)
                      (+ (.-baseY data)
                         (* (js/Math.sin (+ (* time (.-floatSpeed data)) (.-floatOffset data))) 3)))
                (set! (.. shape -position -x) (+ (.. shape -position -x) (.-driftSpeed data)))
                (when (> (.. shape -position -x) 50) (set! (.. shape -position -x) -50))
                (when (< (.. shape -position -x) -50) (set! (.. shape -position -x) 50)))))
          (set! (.. camera -position -x) (* (js/Math.sin (* time 0.1)) 3))
          (set! (.. camera -position -y) (* (js/Math.cos (* time 0.13)) 2))
          (.lookAt camera (.-position scene))
          (.render renderer scene camera))))))

(defn- on-resize! []
  (let [{:keys [renderer camera]} @state]
    (when (and renderer camera)
      (let [w (.-innerWidth js/window)
            h (.-innerHeight js/window)]
        (set! (.. camera -aspect) (/ w h))
        (.updateProjectionMatrix camera)
        (.setSize renderer w h false)))))

(defn- refresh-theme! []
  (let [{:keys [scene shapes]} @state]
    (when scene
      (set! (.-fog scene)
            (THREE/FogExp2. (THREE/Color. (css-var "--color-bg" "#f8fafd")) 0.015))
      (let [colors (palette)]
        (doseq [[idx shape] (map-indexed vector (filter #(not (.. % -userData -isParticles)) shapes))]
          (let [color (nth colors (mod idx (count colors)))]
            (.setRGB (.. shape -material -color) (nth color 0) (nth color 1) (nth color 2))))))))

(defn start! [canvas]
  (when (and canvas (not (reduced-motion?)) (not (:running? @state)))
    (let [w (.-innerWidth js/window)
          h (.-innerHeight js/window)
          scene (THREE/Scene.)
          camera (THREE/PerspectiveCamera. 60 (/ w h) 0.1 1000)
          renderer (THREE/WebGLRenderer. #js {:canvas canvas
                                              :alpha true
                                              :antialias false
                                              :powerPreference "low-power"})]
      (set! (.-fog scene) (THREE/FogExp2. (THREE/Color. (css-var "--color-bg" "#f8fafd")) 0.015))
      (set! (.. camera -position -z) 30)
      (.setPixelRatio renderer (min (or (.-devicePixelRatio js/window) 1) 1.5))
      (.setSize renderer w h false)
      (set! (.-outputColorSpace renderer) THREE/SRGBColorSpace)
      (let [shapes (build-shapes scene)
            theme-listener (fn [_] (refresh-theme!))]
        (.addEventListener js/window "resize" on-resize!)
        (.addEventListener js/window "cv:themechange" theme-listener)
        (swap! state assoc
               :renderer renderer :scene scene :camera camera :shapes shapes
               :running? true :time 0 :on-theme-change theme-listener)
        (animate!)))))

(defn stop! []
  (let [{:keys [renderer shapes animation-id on-theme-change running?]} @state]
    (when running?
      (swap! state assoc :running? false)
      (when animation-id (js/cancelAnimationFrame animation-id))
      (.removeEventListener js/window "resize" on-resize!)
      (when on-theme-change (.removeEventListener js/window "cv:themechange" on-theme-change))
      (doseq [shape shapes]
        (when (.-geometry shape) (.dispose (.-geometry shape)))
        (when (.-material shape) (.dispose (.-material shape))))
      (when renderer (.dispose renderer))
      (reset! state {:renderer nil :scene nil :camera nil :shapes []
                     :animation-id nil :running? false :time 0 :on-theme-change nil}))))
