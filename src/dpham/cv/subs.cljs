(ns dpham.cv.subs
  (:require [re-frame.core :as rf]))

(rf/reg-sub
 :active-panel
 (fn [db _]
   (:active-panel db)))

(rf/reg-sub
 :data
 (fn [db _]
   (:data db)))

(rf/reg-sub
 :data-by-id
 :<- [:data]
 (fn [data [_ data-id]]
   (get data data-id)))

(rf/reg-sub
 :ui-states
 (fn [db _]
   (:ui-states db)))

(rf/reg-sub
 :ui-state
 :<- [:ui-states]
 (fn [ui-states [_ state-key]]
   (get ui-states state-key)))

(rf/reg-sub
 :ui/expanded?
 :<- [:ui-states]
 (fn [ui-states [_ state-key item-id]]
   (contains? (get ui-states state-key) item-id)))

(rf/reg-sub
 :work-desc-by-company
 :<- [:data-by-id :work-desc]
 (fn [rows _]
   (when rows
     (into {}
           (map (fn [{:keys [company html-text]}] [company html-text]))
           rows))))

(rf/reg-sub
 :grades-by-school
 :<- [:data-by-id :grades]
 (fn [rows _]
   (when rows
     (group-by :school rows))))

(rf/reg-sub
 :skills-section
 (fn [_ _]
   [(rf/subscribe [:data-by-id :skills])
    (rf/subscribe [:ui-state :skills-tab])])
 (fn [[skills active-tab] _]
   (when skills
     (get skills active-tab (get skills :languages)))))
