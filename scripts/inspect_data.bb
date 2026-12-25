#!/usr/bin/env bb
;; Dev helper: inspect the generated CV EDN data shapes used by the CLJS app.
;; Usage: bb scripts/inspect_data.bb
(require '[clojure.edn :as edn])

(let [m (edn/read-string (slurp "data/embedding-map.edn"))]
  (println "== embedding-map.edn ==")
  (println "top keys:" (keys m))
  (println "node keys:" (keys (first (:nodes m))))
  (println "first node:" (dissoc (first (:nodes m)) :embedding-hash))
  (println "first link:" (first (:links m)))
  (println "nodes:" (count (:nodes m)) "links:" (count (:links m))))

(let [m (edn/read-string (slurp "data/cv.generated.edn"))]
  (println "\n== cv.generated.edn ==")
  (println "top keys:" (keys m))
  (println "person keys:" (keys (:person m)))
  (println "style:" (:style m))
  (println "section ids:" (keys (:sections m)))
  (println "experience section:" (get (:sections m) :experience))
  (println "first work-xp:" (first (:work-xp m)))
  (println "first work-desc:" (first (:work-desc m)))
  (println "companies sample:" (first (:companies m)))
  (println "first formal-edu:" (first (:formal-edu m)))
  (println "first continuing-edu:" (first (:continuing-edu m)))
  (println "skills-data keys:" (keys (:skills-data m)))
  (println "first hard-skill:" (first (:hard-skills m)))
  (println "first prog node:" (first (get-in m [:prog-skills :nodes])))
  (println "section-order:" (:section-order m)))
