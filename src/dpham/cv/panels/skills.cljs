(ns dpham.cv.panels.skills
  (:require
   [dpham.cv.components.charts :as charts]
   [dpham.cv.components.core :as ui]
   [dpham.cv.components.markdown :refer [markdown]]
   [dpham.cv.components.network :as network]
   [re-frame.core :as rf]))

(def plot-tabs
  [{:id :hard-skills :label "Summary"}
   {:id :programming-skills :label "Programming"}])

(def skill-tabs
  [{:id :languages :label "Languages"}
   {:id :personality :label "Personality"}
   {:id :data-analysis :label "Data analysis"}
   {:id :software-engineering :label "Software Engineering"}])

(defn plots-panel []
  (let [plots-tab @(rf/subscribe [:ui-state :plots-tab])
        hard-skills @(rf/subscribe [:data-by-id :hard-skills])
        programming-skills @(rf/subscribe [:data-by-id :programming-skills])]
    [ui/card
     [ui/tab-bar {:tabs plot-tabs
                  :active-tab plots-tab
                  :on-select #(rf/dispatch [:ui/set-state :plots-tab %])}]
     [:div {:class "p-5"}
      (cond
        (and (= plots-tab :hard-skills) hard-skills)
        [charts/skills-chart-card hard-skills]

        (and (= plots-tab :programming-skills) programming-skills)
        [network/network-card programming-skills]

        :else [ui/loading])]]))

(defn section-card [{:keys [section description]}]
  [:div {:class "border-b border-slate-100 py-3 last:border-b-0"}
   [:h3 {:class "pb-1 font-semibold text-slate-800"} section]
   [markdown description]])

(defn skills-section-content [section-data]
  [:div {:class "p-5"}
   [:h2 {:class "text-lg font-semibold text-red-700"} (:title section-data)]
   [markdown (:subheader section-data)]
   [:div {:class "mt-2 divide-y divide-slate-100"}
    (for [{:keys [section] :as item} (:sections section-data)]
      ^{:key section} [section-card item])]])

(defn skills-panel []
  (let [skills-tab @(rf/subscribe [:ui-state :skills-tab])
        section-data @(rf/subscribe [:skills-section])]
    [ui/card
     [ui/tab-bar {:tabs skill-tabs
                  :active-tab skills-tab
                  :on-select #(rf/dispatch [:ui/set-state :skills-tab %])}]
     (if (nil? section-data)
       [ui/loading]
       [skills-section-content section-data])]))

(defn root []
  [:section {:class "grid items-start gap-6 lg:grid-cols-2"}
   [plots-panel]
   [skills-panel]])
