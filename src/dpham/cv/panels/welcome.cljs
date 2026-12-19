(ns dpham.cv.panels.welcome
  (:require
   [dpham.cv.components.app-bar :refer [navigation-tabs]]
   [dpham.cv.components.core :as ui]
   [dpham.cv.components.markdown :refer [markdown]]
   [re-frame.core :as rf]))

(def welcome-text
  "# Welcome to my online resume!

This simple website is built with `ClojureScript`, `re-frame`, `React` and
`Tailwind CSS`.")

(def why-text
  "It demonstrates my ability to create dashboards with `React` and my ability
to compose text with `markdown`. The two tabs professional experience and
education are derived from data, while the *skills* panel shows
cross-filtering between a plot and information.

Although my core skills rely on data analysis, the expectations around my
output increased considerably and it would be impossible to meet them without
different type of technologies. This project aims to show that I can learn
skills outside of core skills.")

(defn picture []
  [:img {:src "/images/photo_casual.jpg"
         :alt "David Pham"
         :title "If you want to see me in a suit, visit my LinkedIn profile :-)"
         :class "h-64 w-64 rounded-3xl object-cover shadow-lg"}])

(defn explore-button [{:keys [panel label icon]}]
  [:button {:type "button"
            :on-click #(rf/dispatch [:set-active-panel panel])
            :class "flex items-center gap-2 rounded-lg bg-red-700 px-4 py-2 text-sm font-medium text-white shadow hover:bg-red-800"}
   [icon "h-5 w-5"]
   label])

(defn why-card []
  [ui/card
   [:div {:class "space-y-3 p-5"}
    [:h2 {:class "text-xl font-semibold text-red-700"} "Why?"]
    [markdown why-text "text-base"]
    [:div {:class "flex flex-wrap gap-3 pt-2"}
     (for [tab (rest navigation-tabs)]
       ^{:key (:panel tab)} [explore-button tab])]]])

(defn root []
  [:section {:class "space-y-6"}
   [ui/card
    [:div {:class "flex flex-col items-center gap-6 p-6 md:flex-row"}
     [picture]
     [markdown welcome-text "text-base"]]]
   [why-card]])
