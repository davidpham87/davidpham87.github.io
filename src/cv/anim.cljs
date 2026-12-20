(ns cv.anim
  "Scroll-triggered reveal animations, skill bars, and nav highlighting.")

(defonce ^:private observers (atom nil))
(defonce ^:private observed (atom #{}))

(defn- make-observer [f options]
  (when (exists? js/IntersectionObserver)
    (js/IntersectionObserver. f (clj->js options))))

(defn setup! []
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
      (reset! observers {:reveal reveal :bars bars :nav nav}))))

(defn scan!
  "Observes any newly rendered .reveal, .skill-bars, and section[id] nodes.
   Safe to call after every render; already-observed nodes are skipped."
  []
  (when-let [{:keys [reveal bars nav]} @observers]
    (doseq [[selector observer] [[".reveal:not(.visible)" reveal]
                                 [".skill-bars" bars]
                                 ["section[id]" nav]]]
      (when observer
        (doseq [node (array-seq (.querySelectorAll js/document selector))]
          (when-not (contains? @observed node)
            (.observe observer node)
            (swap! observed conj node)))))))
