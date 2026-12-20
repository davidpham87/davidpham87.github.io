#!/usr/bin/env bb
;; Dev helper: inspect the generated CV data shapes used by the CLJS app.
;; Usage: bb scripts/inspect_data.bb
(require '[cheshire.core :as json])

(let [m (json/parse-string (slurp "data/embedding-map.json") true)]
  (println "== embedding-map.json ==")
  (println "top keys:" (keys m))
  (println "node keys:" (keys (first (:nodes m))))
  (println "first node:" (dissoc (first (:nodes m)) :embeddingHash))
  (println "first link:" (first (:links m)))
  (println "nodes:" (count (:nodes m)) "links:" (count (:links m))))

(let [m (json/parse-string (slurp "data/cv.generated.json") true)]
  (println "\n== cv.generated.json ==")
  (println "top keys:" (keys m))
  (println "person keys:" (keys (:person m)))
  (println "style:" (:style m))
  (println "section ids:" (keys (:sections m)))
  (println "experience section:" (get (:sections m) :experience))
  (println "first workXp:" (first (:workXp m)))
  (println "first workDesc:" (first (:workDesc m)))
  (println "companies sample:" (first (:companies m)))
  (println "first formalEdu:" (first (:formalEdu m)))
  (println "first continuingEdu:" (first (:continuingEdu m)))
  (println "skillsData keys:" (keys (:skillsData m)))
  (println "first hardSkill:" (first (:hardSkills m)))
  (println "first prog node:" (first (get-in m [:progSkills :nodes])))
  (println "sectionOrder:" (:sectionOrder m)))
