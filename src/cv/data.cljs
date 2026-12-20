(ns cv.data)

(defn fetch-json [url]
  (-> (js/fetch url)
      (.then (fn [response]
               (if (.-ok response)
                 (.json response)
                 (throw (js/Error. (str "Failed to load " url))))))
      (.then (fn [data] (js->clj data :keywordize-keys true)))))

(defn load-all!
  "Fetches the generated CV view and the embedding map.
   Resolves to a vector [view embedding-map]; embedding-map may be nil."
  []
  (js/Promise.all
   #js [(fetch-json "data/cv.generated.json")
        (-> (fetch-json "data/embedding-map.json")
            (.catch (fn [_] nil)))]))
