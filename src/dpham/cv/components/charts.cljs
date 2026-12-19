(ns dpham.cv.components.charts
  "Radial skills chart rendered as plain SVG (replaces react-vis)."
  (:require
   [dpham.cv.components.markdown :refer [markdown]]
   [re-frame.core :as rf]))

(def chart-center 200)

(def chart-palette
  ["#b91c1c" "#1d4ed8" "#a16207" "#c2410c" "#6d28d9"
   "#0f766e" "#be185d" "#4d7c0f" "#0e7490" "#9f1239"])

(defn polar->cartesian [radius angle]
  (let [radians (* 2 js/Math.PI (/ (- angle 90) 360))]
    [(+ chart-center (* radius (js/Math.cos radians)))
     (+ chart-center (* radius (js/Math.sin radians)))]))

(defn arc-segment-path
  "SVG path of a donut segment between start-angle and end-angle (degrees)."
  [inner-radius outer-radius start-angle end-angle]
  (let [[x1 y1] (polar->cartesian outer-radius start-angle)
        [x2 y2] (polar->cartesian outer-radius end-angle)
        [x3 y3] (polar->cartesian inner-radius end-angle)
        [x4 y4] (polar->cartesian inner-radius start-angle)
        large-arc (if (> (- end-angle start-angle) 180) 1 0)]
    (str "M " x1 " " y1
         " A " outer-radius " " outer-radius " 0 " large-arc " 1 " x2 " " y2
         " L " x3 " " y3
         " A " inner-radius " " inner-radius " 0 " large-arc " 0 " x4 " " y4
         " Z")))

(defn skill-segment [index skill]
  (let [level (min 100 (js/parseInt (:level skill)))
        inner-radius (+ 34 (* index 17))
        outer-radius (+ inner-radius 13)
        end-angle (min 359.9 (* 360 (/ level 100)))]
    {:path (arc-segment-path inner-radius outer-radius 0 end-angle)
     :color (nth chart-palette (mod index (count chart-palette)))
     :skill skill}))

(defn skill-arc [{:keys [path color skill]}]
  [:path {:d path
          :fill color
          :opacity 0.85
          :class "cursor-pointer transition-opacity hover:opacity-100"
          :on-mouse-over #(rf/dispatch [:ui/set-state :hovered-skill (:subject skill)])
          :on-click #(rf/dispatch [:ui/set-state :skills-tab (keyword (:section skill))])}
   [:title (str (:subject skill) " — " (:level skill) "%")]])

(defn center-label [skills]
  (let [hovered @(rf/subscribe [:ui-state :hovered-skill])
        skill (first (filter #(= (:subject %) hovered) skills))]
    [:text {:x chart-center
            :y chart-center
            :text-anchor "middle"
            :class "fill-slate-700 text-sm font-semibold"}
     (if skill
       (str (:subject skill) " (" (:level skill) "%)")
       "Hover a segment")]))

(defn radial-chart [skills]
  [:svg {:viewBox "0 0 400 400" :class "mx-auto h-auto w-full max-w-md"}
   (for [[index skill] (map-indexed vector skills)]
     ^{:key (:subject skill)} [skill-arc (skill-segment index skill)])
   [center-label skills]])

(defn hovered-skill-details [skills]
  (let [hovered @(rf/subscribe [:ui-state :hovered-skill])
        skill (first (filter #(= (:subject %) hovered) skills))]
    (when skill
      [:div {:class "mt-2 rounded bg-slate-50 p-3"}
       [:p {:class "font-semibold text-slate-800"} (:subject skill)]
       [markdown (:desc skill)]])))

(defn skills-chart-card [skills]
  [:div
   [radial-chart skills]
   [hovered-skill-details skills]
   [:p {:class "mt-2 text-center text-xs text-slate-500"}
    "Click a segment to filter the skill sections below."]])
