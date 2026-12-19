(ns dpham.cv.panels.work
  (:require
   [dpham.cv.components.core :as ui]
   [dpham.cv.components.icons :as icons]
   [dpham.cv.components.markdown :refer [markdown]]
   [re-frame.core :as rf]))

(defn work-card-header [{:keys [company job-dsc job-date location website]}]
  [:div {:class "flex flex-wrap items-start justify-between gap-2"}
   [:div
    [:p {:class "font-semibold text-slate-800"}
     [ui/external-link {:href website} company]
     [:span {:class "font-normal text-slate-500"} (str ", " location)]]
    [:p {:class "text-sm font-medium text-slate-600"} job-dsc]]
   [:span {:class "text-sm text-slate-500"} job-date]])

(defn work-card-details [company details]
  (let [expanded? @(rf/subscribe [:ui/expanded? :expanded-work company])]
    (when (and expanded? (seq details))
      [:div {:class "border-t border-slate-200 px-5 py-4 space-y-2"}
       (for [text details]
         ^{:key text}
         [:div {:class "flex items-start gap-2"}
          [icons/arrow-right-icon "mt-1 h-4 w-4 shrink-0 text-red-700"]
          [markdown text]])])))

(defn work-card [{:keys [company gain-skills] :as job} descriptions]
  (let [details (get descriptions company)
        expanded? @(rf/subscribe [:ui/expanded? :expanded-work company])]
    [ui/card
     [:div {:class "flex h-full flex-col gap-2 p-5"}
      [work-card-header job]
      [:p {:class "text-sm text-slate-600"}
       [:i "Skills: "] gain-skills]
      (when (seq details)
        [ui/toggle-button
         {:expanded? expanded?
          :on-toggle #(rf/dispatch [:ui/toggle-expanded :expanded-work company])}])]
     [work-card-details company details]]))

(defn root []
  (let [work-xp @(rf/subscribe [:data-by-id :work-xp])
        descriptions @(rf/subscribe [:work-desc-by-company])]
    (if (nil? work-xp)
      [ui/loading]
      [:section {:class "grid items-start gap-6 md:grid-cols-2"}
       (for [job work-xp]
         ^{:key (:company job)} [work-card job descriptions])])))
