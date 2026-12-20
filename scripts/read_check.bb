#!/usr/bin/env bb
;; Reads each CLJS file with the Clojure reader to catch delimiter/syntax errors fast.
;; Usage: bb scripts/read_check.bb file...
(require '[clojure.string :as str])

(def data-readers {'js (fn [x] x) 'object (fn [x] x) 'js* (fn [x] x)})

(doseq [path *command-line-args*]
  (let [text (str/replace (slurp path) #"::" ":")
        r (clojure.lang.LineNumberingPushbackReader. (java.io.StringReader. text))]
    (try
      (binding [*data-readers* data-readers *read-eval* false]
        (loop [n 0]
          (let [form (read {:eof ::eof :read-cond :allow} r)]
            (if (= ::eof form)
              (println "OK  " path "(" n "forms )")
              (recur (inc n))))))
      (catch Exception e
        (println "FAIL" path "line" (.getLineNumber r) "->" (.getMessage e)))
      (finally
        (.close r)))))
