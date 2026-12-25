#!/usr/bin/env bb
(ns scripts.json-to-edn
  "Convert davidpham87.github.io CV JSON files to Clojure-compatible EDN."
  (:require [cheshire.core :as json]
            [clojure.pprint :as pp]
            [clojure.string :as str]))

(defn camel->kebab
  "Convert camelCase identifier to kebab-case, preserving namespace slash."
  [s]
  (-> s
      (str/replace #"([a-z0-9])([A-Z])" "$1-$2")
      (str/replace #"([A-Z]+)([A-Z][a-z])" "$1-$2")
      str/lower-case))

(def ^:private preserve-string-key-parents
  "Parent map keys whose child keys are dynamic names or hashes."
  #{:companies :entries})

(defn normalize-key
  "Convert a JSON map key to a Clojure-compatible kebab-case keyword."
  [parent-k k]
  (cond
    (preserve-string-key-parents parent-k) (str k)
    (re-matches #"^[0-9a-f]{32,}$" (str k)) (str k)
    (str/includes? (str k) " ") (str k)
    :else (let [norm (camel->kebab (str k))]
            (if-let [idx (str/index-of norm "/")]
              (keyword (subs norm 0 idx) (subs norm (inc idx)))
              (keyword norm)))))

(defn clojureize
  "Recursively convert parsed JSON data to Clojure-compatible EDN values."
  ([x] (clojureize nil x))
  ([parent-k x]
   (cond
     (map? x)
     (into (sorted-map)
           (map (fn [[k v]]
                  (let [nk (normalize-key parent-k k)]
                    [nk (clojureize nk v)])))
           x)
     (sequential? x) (mapv #(clojureize parent-k %) x)
     :else x)))

(defn convert-file!
  "Read JSON from in-path and write pretty-printed EDN to out-path."
  [in-path out-path]
  (let [raw (json/parse-string (slurp in-path) false)
        data (clojureize raw)]
    (spit out-path
          (binding [*print-namespace-maps* false]
            (with-out-str (pp/pprint data))))
    (println (str "Converted " in-path " -> " out-path))))

(def ^:private default-targets
  [["data/cv.config.json" "data/cv.config.edn"]
   ["data/cv.generated.json" "data/cv.generated.edn"]
   ["data/embedding-map.json" "data/embedding-map.edn"]
   ["data/embedding-cache.json" "data/embedding-cache.edn"]])

(defn -main
  [& args]
  (if (= 2 (count args))
    (apply convert-file! args)
    (doseq [[src dst] default-targets]
      (convert-file! src dst))))

(when (= *file* (System/getProperty "babashka.file"))
  (apply -main *command-line-args*))
