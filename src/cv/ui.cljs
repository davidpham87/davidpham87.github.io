(ns cv.ui
  "Shared view helpers."
  (:require [reagent.core :as r]
            [cv.icons :as icons]
            [cv.rich-text :as rt]))

(defn html
  "Renders raw HTML content (already sanitized by rich-text/escape-html)."
  ([tag content] (html tag nil content))
  ([tag class-name content]
   [tag {:class class-name
         :dangerouslySetInnerHTML (r/unsafe-html (or content ""))}]))

(defn rich
  "Renders a data string with lightweight markup as HTML."
  ([tag content] (rich tag nil content))
  ([tag class-name content]
   (html tag class-name (rt/rich-text content))))

(defn icon
  ([name] (icons/svg name))
  ([name class-name] (icons/svg name class-name)))

(defn section-header
  "Renders a section header, preferring the configured section metadata."
  [view section-id fallback]
  (let [configured (get-in view [:sections (keyword section-id)])
        content (merge fallback configured)]
    [:div.section-header.reveal
     (when (:eyebrow content) [:span.section-eyebrow (:eyebrow content)])
     [:h2.section-title (:title content)]
     (when (:subtitle content) [:p.section-subtitle (:subtitle content)])]))

(defn social-links
  [links class-name]
  [:div {:class class-name}
   (for [link links]
     ^{:key (:url link)}
     [:a.social-link
      {:href (:url link)
       :aria-label (:label link)
       :title (:label link)
       :target (when (and (:url link) (re-find #"^http" (:url link))) "_blank")
       :rel (when (and (:url link) (re-find #"^http" (:url link))) "noopener noreferrer")}
      (icon (or (:icon link) "globe"))])])

(defn- scroll-carousel!
  "Scrolls a carousel track by one card width in the given direction (1 or -1)."
  [track-el direction]
  (when track-el
    (let [card (first (array-seq (.querySelectorAll track-el ".carousel-card")))
          card-width (if card
                       (+ (.-offsetWidth card) 24)
                       (.-clientWidth track-el))]
      (.scrollBy track-el #js {:left (* direction card-width)
                               :behavior "smooth"}))))

(defn carousel
  "Horizontal scroll-snap carousel with prev/next buttons and dot indicators.
   Items are rendered inside .carousel-card wrappers."
  [{:keys [items item-fn aria-label id]}]
  (let [track-ref (atom nil)
        active-idx (r/atom 0)
        item-count (count items)
        on-scroll (fn []
                    (when-let [track @track-ref]
                      (let [card (first (array-seq (.querySelectorAll track ".carousel-card")))
                            card-width (if card (+ (.-offsetWidth card) 24) 1)
                            idx (js/Math.round (/ (.-scrollLeft track) card-width))]
                        (reset! active-idx (max 0 (min idx (dec item-count)))))))
        go-to (fn [idx]
                (when-let [track @track-ref]
                  (let [card (first (array-seq (.querySelectorAll track ".carousel-card")))
                        card-width (if card (+ (.-offsetWidth card) 24) (.-clientWidth track))]
                    (.scrollTo track #js {:left (* idx card-width) :behavior "smooth"}))))]
    (r/create-class
     {:component-did-mount
      (fn []
        (when @track-ref
          (.addEventListener @track-ref "scroll" on-scroll #js {:passive true})))
      :component-will-unmount
      (fn []
        (when @track-ref
          (.removeEventListener @track-ref "scroll" on-scroll)))
      :reagent-render
      (fn []
        [:div.carousel {:role "group" :aria-label (or aria-label "Carousel")}
         [:button.carousel-nav.carousel-prev
          {:type "button"
           :aria-label "Previous items"
           :disabled (zero? @active-idx)
           :on-click #(scroll-carousel! @track-ref -1)}
          (icon "arrowRight" "carousel-nav-icon carousel-nav-icon-prev")]
         [:div.carousel-track
          {:ref (fn [el] (reset! track-ref el))
           :id id}
          (for [[idx item] (map-indexed vector items)]
            ^{:key idx}
            [:div.carousel-card (item-fn item idx)])]
         [:button.carousel-nav.carousel-next
          {:type "button"
           :aria-label "Next items"
           :disabled (>= @active-idx (dec item-count))
           :on-click #(scroll-carousel! @track-ref 1)}
          (icon "arrowRight" "carousel-nav-icon")]
         (when (> item-count 1)
           [:div.carousel-dots {:role "tablist"}
            (for [idx (range item-count)]
              ^{:key idx}
              [:button.carousel-dot
               {:type "button"
                :role "tab"
                :aria-selected (str (= idx @active-idx))
                :aria-label (str "Go to item " (inc idx))
                :class (when (= idx @active-idx) "is-active")
                :on-click #(go-to idx)}])])])})))
