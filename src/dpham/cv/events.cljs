(ns dpham.cv.events
  (:require
   ["papaparse" :as papa]
   [ajax.core :as ajax]
   [clojure.string :as str]
   [day8.re-frame.http-fx]
   [dpham.cv.db :refer [default-db]]
   [re-frame.core :as rf]))

(def local-datasets
  "Datasets fetched once when the application starts."
  [{:id :work-xp :filename "work_xp.csv"}
   {:id :work-desc :filename "work_desc.json"}
   {:id :formal-education :filename "formal_education.json"}
   {:id :continuing-education :filename "continuing_education.json"}
   {:id :grades :filename "grades.csv"}
   {:id :hard-skills :filename "hard_skills.csv"}
   {:id :skills :filename "skills.json"}
   {:id :programming-skills :filename "programming_skills.json"}])

(defn filename-extension [filename]
  (-> filename (str/split #"\.") last keyword))

(defn response-format-for [filename]
  (if (= :csv (filename-extension filename))
    (ajax/text-response-format)
    (ajax/json-response-format {:keywords? true})))

(defn parse-csv [text]
  (let [result (papa/parse text #js {:skipEmptyLines true})
        [headers & rows] (js->clj (.-data result))
        keys (mapv (comp keyword str/trim) headers)]
    (mapv (fn [row] (zipmap keys (mapv str/trim row))) rows)))

(defn parse-response [extension result]
  (if (= :csv extension) (parse-csv result) result))

(rf/reg-event-fx
 :initialise-db
 (fn [_ _]
   {:db default-db
    :dispatch [:load-local-data]}))

(rf/reg-event-fx
 :load-local-data
 (fn [_ _]
   {:dispatch-n
    (mapv (fn [{:keys [id filename]}]
            [:request-local-data id filename])
          local-datasets)}))

(rf/reg-event-fx
 :request-local-data
 (fn [{:keys [db]} [_ data-id filename]]
   (if (contains? (:data db) data-id)
     {:db db}
     {:db db
      :http-xhrio
      {:method :get
       :uri (str "data/" filename)
       :format (ajax/json-request-format)
       :response-format (response-format-for filename)
       :on-success [:request-local-data-success data-id (filename-extension filename)]
       :on-failure [:api-request-error data-id]}})))

(rf/reg-event-fx
 :request-local-data-success
 (fn [{:keys [db]} [_ data-id extension result]]
   {:db (assoc-in db [:data data-id] (parse-response extension result))}))

(rf/reg-event-fx
 :api-request-error
 (fn [{:keys [db]} [_ data-id response]]
   {:db (update-in db [:errors data-id] (fnil conj []) response)}))

(rf/reg-event-db
 :set-active-panel
 (fn [db [_ panel]]
   (assoc db :active-panel panel)))

(rf/reg-event-db
 :ui/set-state
 (fn [db [_ state-key value]]
   (assoc-in db [:ui-states state-key] value)))

(rf/reg-event-db
 :ui/toggle-expanded
 (fn [db [_ state-key item-id]]
   (update-in db [:ui-states state-key]
              (fn [expanded]
                (let [expanded (or expanded #{})]
                  (if (contains? expanded item-id)
                    (disj expanded item-id)
                    (conj expanded item-id)))))))
