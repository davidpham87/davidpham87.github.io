(ns dpham.cv.components.core
  "Shared Tailwind-styled building blocks used by every panel."
  (:require
   [clojure.string :as str]
   [dpham.cv.components.icons :as icons]))

(defn cs
  "Joins class names, dropping nil and blank entries."
  [& classes]
  (str/join " " (remove str/blank? classes)))

(defn card [& children]
  (into [:div {:class "overflow-hidden rounded-lg bg-white shadow-md"}] children))

(defn section-title [text]
  [:h2 {:class "rounded-lg bg-white px-4 py-3 text-xl font-semibold text-red-700 shadow-md"}
   text])

(defn loading []
  [:div {:class "flex justify-center p-10"}
   [:p {:class "animate-pulse text-lg text-slate-500"} "Loading..."]])

(defn external-link [{:keys [href class]} & children]
  (into [:a {:href href
             :target "_blank"
             :rel "noopener noreferrer"
             :class (cs "text-red-700 hover:underline" class)}]
        children))

(defn toggle-button [{:keys [expanded? on-toggle]}]
  (let [label (if expanded? "Hide" "Show more")
        icon (if expanded? icons/expand-less-icon icons/expand-more-icon)]
    [:button {:type "button"
              :title label
              :on-click on-toggle
              :class "ml-auto flex items-center gap-1 rounded px-2 py-1 text-sm font-medium text-red-700 hover:bg-red-50"}
     label
     [icon "w-5 h-5"]]))

(defn tab-bar [{:keys [tabs active-tab on-select]}]
  [:div {:class "flex flex-wrap gap-1 border-b border-slate-200 bg-slate-50 px-2 pt-2"}
   (for [{:keys [id label]} tabs]
     ^{:key id}
     [:button {:type "button"
               :on-click #(on-select id)
               :class (cs "rounded-t px-4 py-2 text-sm font-medium"
                          (if (= id active-tab)
                            "bg-white text-red-700 shadow"
                            "text-slate-500 hover:text-red-700"))}
      label])])

(defn detail-list [items]
  [:ul {:class "space-y-2 border-t border-slate-200 px-5 py-4"}
   (for [text items]
     ^{:key text}
     [:li {:class "flex items-start gap-2"}
      [icons/arrow-right-icon "mt-1 h-4 w-4 shrink-0 text-red-700"]
      [:span {:class "text-sm text-slate-700"} text]])])

(defn modal [{:keys [open? title on-close]} & children]
  (when open?
    [:div {:class "fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4"}
     [:div {:class "w-full max-w-lg rounded-lg bg-white shadow-xl"}
      [:div {:class "flex items-center justify-between border-b border-slate-200 px-5 py-3"}
       [:h3 {:class "text-lg font-semibold text-slate-800"} title]
       [:button {:type "button"
                 :title "Close"
                 :on-click on-close
                 :class "rounded p-1 text-slate-500 hover:bg-slate-100 hover:text-red-700"}
        [icons/close-icon "h-5 w-5"]]]
      (into [:div {:class "max-h-96 overflow-y-auto px-5 py-4"}] children)]]))
