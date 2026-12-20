(ns cv.subs
  (:require [re-frame.core :as rf]
            [cv.util :as util]))

(rf/reg-sub ::view (fn [db _] (:view db)))
(rf/reg-sub ::embedding-map (fn [db _] (:embedding-map db)))
(rf/reg-sub ::load-error? (fn [db _] (:load-error? db)))
(rf/reg-sub ::theme (fn [db _] (:theme db)))
(rf/reg-sub ::available-themes (fn [db _] (:available-themes db)))
(rf/reg-sub ::settings-open? (fn [db _] (:settings-open? db)))
(rf/reg-sub ::map-state (fn [db _] (:map db)))

(rf/reg-sub ::map-nodes
            :<- [::embedding-map]
            (fn [embedding-map _] (or (:nodes embedding-map) [])))

(rf/reg-sub ::map-filtered-nodes
            :<- [::map-nodes]
            :<- [::map-state]
            (fn [[nodes map-state] _]
              (filter #(util/node-matches? % (:filter map-state) (:query map-state)) nodes)))

(rf/reg-sub ::map-selected-node
            :<- [::map-nodes]
            :<- [::map-state]
            (fn [[nodes map-state] _]
              (when-let [id (:selected-id map-state)]
                (first (filter #(= id (:id %)) nodes)))))
