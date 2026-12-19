(ns dpham.cv.views
  (:require
   [dpham.cv.components.app-bar :refer [app-bar]]
   [dpham.cv.panels.education :as education]
   [dpham.cv.panels.skills :as skills]
   [dpham.cv.panels.welcome :as welcome]
   [dpham.cv.panels.work :as work]
   [re-frame.core :as rf]))

(defmulti active-panel identity :default :welcome)

(defmethod active-panel :welcome [_] [welcome/root])
(defmethod active-panel :work [_] [work/root])
(defmethod active-panel :education [_] [education/root])
(defmethod active-panel :skills [_] [skills/root])

(defn app []
  (let [panel @(rf/subscribe [:active-panel])]
    [:div {:class "min-h-screen"}
     [app-bar]
     [:main {:class "mx-auto max-w-6xl px-4 py-6"}
      [active-panel panel]]]))
