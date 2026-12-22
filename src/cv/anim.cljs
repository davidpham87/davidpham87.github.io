(ns cv.anim
  "Scroll-triggered reveal animations, skill bars, and nav highlighting.")

(defonce ^:private observers (atom nil))
(defonce ^:private observed (atom #{}))

(defn- make-observer [f options]
  (when (exists? js/IntersectionObserver)
    (js/IntersectionObserver. f (clj->js options))))

(defn- update-progress! []
  (when-let [bar (js/document.querySelector ".nav-progress-bar")]
    (let [doc (.-documentElement js/document)
          max (- (.-scrollHeight doc) (.-clientHeight doc))
          y (.-scrollY js/window)
          ratio (if (pos? max) (min 1 (max 0 (/ y max))) 0)]
      (set! (.-transform (.-style bar)) (str "scaleX(" ratio ")")))))

(defn setup! []
  (.addEventListener js/window "scroll" update-progress! #js {:passive true})
  (update-progress!)
  (when (exists? js/IntersectionObserver)
    (let [reveal (make-observer
                  (fn [entries observer]
                    (doseq [entry (array-seq entries)]
                      (when (.-isIntersecting entry)
                        (-> entry .-target .-classList (.add "visible"))
                        (.unobserve observer (.-target entry)))))
                  {:threshold 0.1 :rootMargin "0px 0px -40px 0px"})
          bars (make-observer
                (fn [entries observer]
                  (doseq [entry (array-seq entries)]
                    (when (.-isIntersecting entry)
                      (let [fills (array-seq (.querySelectorAll (.-target entry) ".skill-bar-fill"))]
                        (doall
                         (map-indexed
                          (fn [idx fill]
                            (js/setTimeout
                             (fn [] (set! (.. fill -style -width) (.. fill -dataset -width)))
                             (* idx 100)))
                          fills)))
                      (.unobserve observer (.-target entry)))))
                {:threshold 0.3})
          nav (make-observer
               (fn [entries _]
                 (doseq [entry (array-seq entries)]
                   (when (.-isIntersecting entry)
                     (let [id (.-id (.-target entry))
                           links (array-seq (.querySelectorAll js/document ".nav-link"))]
                       (doseq [link links]
                         (.toggle (.-classList link) "active"
                                  (= (str "#" id) (.getAttribute link "href"))))))))
               {:rootMargin "-20% 0px -60% 0px"})]
      (reset! observers
              {:reveal reveal :bars bars :nav nav
               :flip (make-observer
                      (fn [entries observer]
                        (doseq [entry (array-seq entries)]
                          (let [target (.-target entry)]
                            (when (and (.-isIntersecting entry)
                                       (not (.contains (.-classList target) "is-manual")))
                              (.add (.-classList target) "is-flipped")
                              (.unobserve observer target)))))
                      {:threshold 0 :rootMargin "0px 0px -55% 0px"})}))))

(defn scan!
  "Observes any newly rendered .reveal, .skill-bars, section[id], and .flip-card nodes.
   Safe to call after every render; already-observed nodes are skipped."
  []
  (when-let [{:keys [reveal bars nav flip]} @observers]
    (doseq [[selector observer] [[".reveal:not(.visible)" reveal]
                                 [".skill-bars" bars]
                                 ["section[id]" nav]
                                 [".flip-card" flip]]]
      (when observer
        (doseq [node (array-seq (.querySelectorAll js/document selector))]
          (when-not (contains? @observed node)
            (.observe observer node)
            (swap! observed conj node)))))))
