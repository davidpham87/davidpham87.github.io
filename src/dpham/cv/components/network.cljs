(ns dpham.cv.components.network
  "Programming skills network rendered as plain SVG (replaces react-d3-graph).
  Nodes are languages sized by experience, edges are bridges between them."
  (:require
   [clojure.string :as str]
   [dpham.cv.components.core :as ui]
   [re-frame.core :as rf]))

(def network-center 250)
(def network-radius 160)

(def network-palette
  ["#b91c1c" "#1d4ed8" "#a16207" "#c2410c" "#6d28d9"
   "#0f766e" "#be185d" "#4d7c0f" "#0e7490"])

(defn strip-html [text]
  (-> (or text "")
      (str/replace #"<hr\s*/?>" "\n")
      (str/replace #"<[^>]*>" "")
      str/trim))

(defn node-position [index total]
  (let [angle (* 2 js/Math.PI (/ index total))]
    [(+ network-center (* network-radius (js/Math.cos angle)))
     (+ network-center (* network-radius (js/Math.sin angle)))]))

(defn select! [kind index]
  (rf/dispatch [:ui/set-state :network-selection {:kind kind :index index}]))

(defn network-edge [{:keys [source target value]} edge-index total]
  (let [[x1 y1] (node-position source total)
        [x2 y2] (node-position target total)]
    [:g
     [:line {:x1 x1 :y1 y1 :x2 x2 :y2 y2
             :stroke "#94a3b8" :stroke-width (+ 1 value)}]
     [:line {:x1 x1 :y1 y1 :x2 x2 :y2 y2
             :stroke "transparent"
             :stroke-width 14
             :class "cursor-pointer"
             :on-click #(select! :link edge-index)}]]))

(defn network-node [{:keys [name xp]} index total]
  (let [[x y] (node-position index total)
        radius (+ 6 (* 3 xp))]
    [:g {:class "cursor-pointer"
         :on-click #(select! :node index)}
     [:circle {:cx x :cy y :r radius
               :fill (nth network-palette (mod index (count network-palette)))
               :opacity 0.9}
      [:title (str name " — " xp " years")]]
     [:text {:x x :y (+ y radius 15)
             :text-anchor "middle"
             :class "fill-slate-700 text-xs font-medium"}
      name]]))

(defn network-graph [{:keys [nodes links]}]
  (let [total (count nodes)]
    [:svg {:viewBox "0 0 500 500" :class "mx-auto h-auto w-full max-w-lg"}
     (for [[index link] (map-indexed vector links)]
       ^{:key index} [network-edge link index total])
     (for [[index node] (map-indexed vector nodes)]
       ^{:key (:name node)} [network-node node index total])]))

(defn node-details [{:keys [name xp packages projects level levelUrl]}]
  [:div {:class "space-y-1 text-sm"}
   [:p {:class "text-base font-semibold text-slate-800"}
    (str name " — " xp " years of experience")]
   (when projects [:p [:span {:class "font-medium"} "Projects: "] projects])
   (when packages [:p [:span {:class "font-medium"} "Packages: "] packages])
   (when level
     [:p [:span {:class "font-medium"} "Level: "]
      (if levelUrl [ui/external-link {:href levelUrl} level] level)])])

(defn link-details [{:keys [link]}]
  [:p {:class "whitespace-pre-line text-sm text-slate-700"}
   (strip-html link)])

(defn selection-details [{:keys [nodes links]}]
  (let [selection @(rf/subscribe [:ui-state :network-selection])]
    [:div {:class "mt-2 min-h-16 rounded bg-slate-50 p-3"}
     (cond
       (nil? selection)
       [:p {:class "text-sm text-slate-500"}
        "Click a node or an edge to see details."]

       (= :node (:kind selection))
       [node-details (nth nodes (:index selection))]

       :else
       [link-details (nth links (:index selection))])]))

(defn network-card [{:keys [nodes links] :as data}]
  [:div
   [network-graph data]
   [selection-details {:nodes nodes :links links}]])
