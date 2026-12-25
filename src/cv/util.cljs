(ns cv.util
  (:require [clojure.string :as str]))

(def ^:private combining-marks (js/RegExp. "[\\u0300-\\u036f]" "g"))

(defn index-by [k coll]
  (into {} (map (fn [item] [(get item k) item])) coll))

(defn company-initials [short-name]
  (->> (str/split (str short-name) #"\s+")
       (map first)
       (apply str)
       (#(subs % 0 (min 3 (count %))))
       str/upper-case))

(defn xp-label [xp]
  (cond
    (nil? xp) nil
    (>= xp 1) (str xp (if (= xp 1) " yr" " yrs"))
    :else (str (Math/round (* xp 12)) " mo")))

(defn sort-by-xp-desc [nodes]
  (sort-by (fn [node] (- (or (:xp node) 0))) nodes))

(defn normalize-search [value]
  (-> (str value)
      (.normalize "NFD")
      (.replace combining-marks "")
      str/lower-case))

(defn node-matches?
  "Matches a graph node (keywordized keys) against a type filter and search query."
  [node filter-type query]
  (let [type-match (or (= filter-type "all") (= (name (:type node)) filter-type))
        normalized (normalize-search (str/trim (or query "")))]
    (and type-match
         (or (str/blank? normalized)
             (some #(str/includes? (normalize-search %) normalized)
                   (filter some? [(:label node) (:full-name node)
                                  (:group node) (:description node)]))))))

(defn safe-external-url [value]
  (when (seq value)
    (try
      (let [url (js/URL. value (.-href js/location))]
        (when (contains? #{"http:" "https:"} (.-protocol url))
          (.-href url)))
      (catch :default _ nil))))
