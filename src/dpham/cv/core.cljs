(ns dpham.cv.core
  (:require
   [dpham.cv.events]
   [dpham.cv.subs]
   [dpham.cv.views :refer [app]]
   [re-frame.core :as rf]
   [reagent.dom.client :as dom-client]))

(defonce react-root
  (dom-client/create-root (.getElementById js/document "app")))

(defn ^:export main []
  (rf/dispatch-sync [:initialise-db])
  (dom-client/render react-root [app]))

(defn ^:dev/after-load start []
  (dom-client/render react-root [app]))
