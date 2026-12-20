(ns cv.core
  "Entry point: boots the re-frame app, mounts Reagent views, starts the background."
  (:require [reagent.dom.client :as rdom]
            [re-frame.core :as rf]
            [cv.events :as events]
            [cv.subs]
            [cv.views :as views]
            [cv.anim :as anim]
            [cv.viz :as viz]))

(defonce react-root (atom nil))

(defn render! []
  (when-let [el (.getElementById js/document "app")]
    (if-let [root @react-root]
      (rdom/render root [views/app])
      (let [root (rdom/create-root el)]
        (reset! react-root root)
        (rdom/render root [views/app])))))

(defn ^:dev/after-load refresh []
  (rf/clear-subscription-cache!)
  (render!))

(defn init []
  (anim/setup!)
  (rf/dispatch-sync [::events/initialize])
  (rf/dispatch [::events/load-data])
  (render!)
  ;; Defer the heavy viz module so the first render and data fetch are not
  ;; competing with the multi-MB three.js/cosmos download.
  (js/setTimeout #(viz/ensure-loaded!) 0))
