(ns cv.events
  (:require [re-frame.core :as rf]
            [cv.db :as db]
            [cv.data :as data]
            [cv.theme :as theme]))

(rf/reg-fx ::apply-theme
           (fn [[theme-name available-themes]]
             (theme/apply-theme! theme-name available-themes)))

(rf/reg-fx ::set-title
           (fn [title] (set! (.-title js/document) title)))

(rf/reg-event-fx ::initialize
                 (fn [_ _]
                   (let [stored (theme/stored-theme!)]
                     {:db (merge db/default-db
                                 (when stored {:theme stored}))
                      :dispatch [::set-theme (or stored "gemini")]})))

(rf/reg-event-fx ::set-theme
                 (fn [{:keys [db]} [_ theme-name]]
                   (let [available (:available-themes db)
                         selected (theme/normalize-theme theme-name available)]
                     {:db (assoc db :theme selected)
                      ::apply-theme [selected available]})))

(rf/reg-event-db ::settings-open
                 (fn [db _] (assoc db :settings-open? true)))

(rf/reg-event-db ::settings-close
                 (fn [db _] (assoc db :settings-open? false)))

(rf/reg-event-fx ::load-data
                 (fn [_ _]
                   (-> (data/load-all!)
                       (.then (fn [results]
                                (rf/dispatch [::data-loaded (aget results 0) (aget results 1)])))
                       (.catch (fn [error]
                                 (js/console.error error)
                                 (rf/dispatch [::data-failed]))))
                   {}))

(rf/reg-event-fx ::data-loaded
                 (fn [{:keys [db]} [_ view embedding-map]]
                   (let [style (:style view)
                         available (or (:available-themes style) ["gemini"])
                         selected (theme/normalize-theme (:theme db) available)]
                     {:db (merge db
                                 {:view view
                                  :embedding-map embedding-map
                                  :load-error? false
                                  :available-themes available
                                  :theme selected}
                                 (when (and embedding-map (get-in view [:embedding :autoload]))
                                   {:map (assoc (:map db) :status :armed)}))
                      ::set-title (str (get-in view [:person :name])
                                       " — "
                                       (get-in view [:person :job-title]))})))

(rf/reg-event-db ::data-failed
                 (fn [db _] (assoc db :load-error? true)))

;; ---- Embedding map events ----

(rf/reg-event-db ::map-set-filter
                 (fn [db [_ filter-type]]
                   (update db :map merge {:filter filter-type :hovered-id nil})))

(rf/reg-event-db ::map-set-query
                 (fn [db [_ query]]
                   (update db :map merge {:query query :hovered-id nil})))

(rf/reg-event-db ::map-select
                 (fn [db [_ node-id]]
                   (update db :map assoc :selected-id node-id)))

(rf/reg-event-db ::map-hover
                 (fn [db [_ node-id]]
                   (update db :map assoc :hovered-id node-id)))

(rf/reg-event-db ::map-toggle-links
                 (fn [db [_ show?]]
                   (update db :map assoc :show-links show?)))

(rf/reg-event-db ::map-set-color-mode
                 (fn [db [_ mode]]
                   (update db :map assoc :color-mode mode)))

(rf/reg-event-db ::map-set-renderer-type
                 (fn [db [_ renderer-type]]
                   (update db :map assoc :renderer-type renderer-type)))

(rf/reg-event-db ::map-set-status
                 (fn [db [_ status]]
                   (update db :map assoc :status status)))
