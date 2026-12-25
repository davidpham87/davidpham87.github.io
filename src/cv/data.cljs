(ns cv.data
  (:require [cljs.reader :as reader]))

(defn fetch-edn [url]
  (-> (js/fetch url)
      (.then (fn [response]
               (if (.-ok response)
                 (.text response)
                 (throw (js/Error. (str "Failed to load " url))))))
      (.then reader/read-string)))

(defn load-all!
  "Fetches the generated CV view and the embedding map as EDN.
   Resolves to a vector [view embedding-map]; embedding-map may be nil."
  []
  (js/Promise.all
   #js [(fetch-edn "data/cv.generated.edn")
        (-> (fetch-edn "data/embedding-map.edn")
            (.catch (fn [_] nil)))]))
