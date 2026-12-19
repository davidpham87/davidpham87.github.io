(ns dpham.cv.panels.education
  (:require
   [dpham.cv.components.core :as ui]
   [dpham.cv.components.icons :as icons]
   [dpham.cv.components.markdown :refer [markdown]]
   [re-frame.core :as rf]))

(defn school-header [{:keys [name location website graduation-date]}]
  [:div {:class "flex flex-wrap items-start justify-between gap-2"}
   [:p {:class "font-semibold text-slate-800"}
    [ui/external-link {:href website} name]
    [:span {:class "font-normal text-slate-500"} (str ", " location)]]
   [:span {:class "text-sm text-slate-500"} graduation-date]])

(defn grades-button [{:keys [key]}]
  [:button {:type "button"
            :on-click #(rf/dispatch [:ui/set-state :grades-school key])
            :class "rounded px-2 py-1 text-sm font-medium text-red-700 hover:bg-red-50"}
   "Grades"])

(defn education-card [{:keys [key degree gpa description media] :as education}]
  (let [expanded? @(rf/subscribe [:ui/expanded? :expanded-education key])]
    [ui/card
     [:img {:src (str "/" media) :alt degree :class "h-44 w-full object-cover"}]
     [:div {:class "flex flex-col gap-2 p-5"}
      [:p {:class "font-medium text-slate-800"} degree]
      [school-header education]
      [:div {:class "flex items-center justify-between"}
       [:div {:class "text-sm text-slate-600"}
        [:i "GPA: "] [markdown gpa]]
       [grades-button education]]
      [ui/toggle-button
       {:expanded? expanded?
        :on-toggle #(rf/dispatch [:ui/toggle-expanded :expanded-education key])}]]
     (when expanded?
       [ui/detail-list description])]))

(defn continuing-header [{:keys [name plateform website graduation-date]}]
  [:div {:class "flex flex-col gap-2"}
   [:p {:class "font-semibold text-slate-800"} name]
   [:div {:class "flex flex-wrap items-start justify-between gap-2"}
    [ui/external-link {:href website :class "text-sm"} plateform]
    [:span {:class "text-sm text-slate-500"} graduation-date]]])

(defn certificate-link [verification-link]
  (when verification-link
    [:a {:href verification-link
         :target "_blank"
         :rel "noopener noreferrer"
         :title "Link to certificate"
         :class "rounded p-1 text-slate-500 hover:bg-slate-100 hover:text-red-700"}
     [icons/link-icon "h-5 w-5"]]))

(defn continuing-education-card [{:keys [key description verification-link] :as education}]
  (let [expanded? @(rf/subscribe [:ui/expanded? :expanded-continuing key])
        toggle #(rf/dispatch [:ui/toggle-expanded :expanded-continuing key])]
    [ui/card
     [:div {:class "flex h-full flex-col gap-2 p-5"}
      [continuing-header education]
      [:div {:class "flex items-center"}
       [certificate-link verification-link]
       [ui/toggle-button {:expanded? expanded? :on-toggle toggle}]]]
     (when expanded?
       [ui/detail-list description])]))

(defn grades-modal [formal-education]
  (let [school-key @(rf/subscribe [:ui-state :grades-school])
        grades-by-school @(rf/subscribe [:grades-by-school])
        school (first (filter #(= (:key %) school-key) formal-education))
        grades (get grades-by-school school-key)]
    [ui/modal
     {:open? (boolean school-key)
      :title (str "Grades at " (or (:name school) school-key))
      :on-close #(rf/dispatch [:ui/set-state :grades-school nil])}
     [:ul {:class "list-disc space-y-1 pl-5 text-sm text-slate-700"}
      (for [{:keys [lectures]} grades]
        ^{:key lectures} [:li lectures])]]))

(defn root []
  (let [formal-education @(rf/subscribe [:data-by-id :formal-education])
        continuing-education @(rf/subscribe [:data-by-id :continuing-education])]
    (if (or (nil? formal-education) (nil? continuing-education))
      [ui/loading]
      [:section {:class "space-y-6"}
       [ui/section-title "Education"]
       [:div {:class "grid items-start gap-6 md:grid-cols-2 lg:grid-cols-3"}
        (for [education formal-education]
          ^{:key (:key education)} [education-card education])]
       [ui/section-title "Continuing Education"]
       [:div {:class "grid items-start gap-6 md:grid-cols-2 lg:grid-cols-3"}
        (for [education continuing-education]
          ^{:key (:key education)} [continuing-education-card education])]
       [grades-modal formal-education]])))
