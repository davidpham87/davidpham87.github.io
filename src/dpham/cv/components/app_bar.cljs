(ns dpham.cv.components.app-bar
  "Top navigation bar: panel tabs on the left, social links on the right."
  (:require
   [dpham.cv.components.core :as ui]
   [dpham.cv.components.icons :as icons]
   [re-frame.core :as rf]))

(def navigation-tabs
  [{:panel :welcome :label "Home" :icon icons/home-icon}
   {:panel :work :label "Professional Experience" :icon icons/work-icon}
   {:panel :education :label "Education" :icon icons/school-icon}
   {:panel :skills :label "Skills" :icon icons/code-icon}])

(def social-links
  [{:label "Email" :href "mailto:davidpham87@gmail.com" :icon icons/email-icon}
   {:label "Twitter" :href "https://twitter.com/LittleFunnyGeek" :icon icons/twitter-icon}
   {:label "LinkedIn" :href "https://www.linkedin.com/in/davidpham87/" :icon icons/linkedin-icon}])

(defn nav-button [{:keys [panel label icon]} active-panel]
  (let [active? (= panel active-panel)]
    [:button {:type "button"
              :title label
              :on-click #(rf/dispatch [:set-active-panel panel])
              :class (ui/cs "flex items-center gap-1 rounded px-3 py-2 text-sm font-medium"
                            (if active?
                              "bg-red-50 text-red-700"
                              "text-slate-500 hover:bg-slate-100 hover:text-red-700"))}
     [icon "h-5 w-5"]
     [:span {:class "hidden md:inline"} label]]))

(defn social-button [{:keys [label href icon]}]
  [:a {:href href
       :title label
       :target "_blank"
       :rel "noopener noreferrer"
       :class "rounded p-2 text-slate-500 hover:bg-slate-100 hover:text-red-700"}
   [icon "h-5 w-5"]])

(defn app-bar []
  (let [active-panel @(rf/subscribe [:active-panel])]
    [:header {:class "sticky top-0 z-40 bg-white shadow"}
     [:nav {:class "mx-auto flex max-w-6xl flex-wrap items-center gap-1 px-4 py-2"}
      (for [tab navigation-tabs]
        ^{:key (:panel tab)} [nav-button tab active-panel])
      [:span {:class "flex-1"}]
      [:h1 {:class "mr-2 hidden text-lg font-semibold text-red-700 lg:block"}
       "David Pham's CV"]
      (for [link social-links]
        ^{:key (:label link)} [social-button link])]]))
