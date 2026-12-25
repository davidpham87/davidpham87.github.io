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

(defn- normalize-link
  "Normalize a URL string or link map to {:url :label :icon}."
  [link]
  (if (string? link)
    {:url link :label link :icon "globe"}
    link))

(defn social-links
  [links class-name]
  [:div {:class class-name}
   (for [raw links
         :let [{:keys [url label icon-name]} (let [n (normalize-link raw)]
                                               (assoc n :icon-name (or (:icon n) "globe")))]]
     ^{:key url}
     [:a.social-link
      {:href url
       :aria-label label
       :title label
       :target (when (and url (re-find #"^http" url)) "_blank")
       :rel (when (and url (re-find #"^http" url)) "noopener noreferrer")}
      (icon icon-name)])])

(defn- carousel-step [track-el]
  (max 1 (.-clientWidth track-el)))

(defn- scroll-carousel!
  "Scrolls a carousel track by one card width in the given direction (1 or -1)."
  [track-el direction]
  (when track-el
    (.scrollBy track-el #js {:left (* direction (carousel-step track-el))
                             :behavior "smooth"})))

(defn carousel
  "Full-width scroll-snap carousel with controls below the cards. Vertical wheel
   input scrolls horizontally until either end, where normal page scrolling resumes."
  [{:keys [items item-fn aria-label id]}]
  (let [track-ref (atom nil)
        active-idx (r/atom 0)
        item-count (count items)
        on-scroll (fn []
                    (when-let [track @track-ref]
                      (let [idx (js/Math.round (/ (.-scrollLeft track)
                                                  (carousel-step track)))]
                        (reset! active-idx (max 0 (min idx (dec item-count)))))))
        go-to (fn [idx]
                (when-let [track @track-ref]
                  (.scrollTo track #js {:left (* idx (carousel-step track))
                                        :behavior "smooth"})))
        on-wheel (fn [event]
                   (when-let [track @track-ref]
                     (let [delta-x (.-deltaX event)
                           delta-y (.-deltaY event)]
                       (when (and (not (.-defaultPrevented event))
                                  (not (.-ctrlKey event))
                                  (> (js/Math.abs delta-y) (js/Math.abs delta-x)))
                         (let [max-scroll (max 0 (- (.-scrollWidth track)
                                                    (.-clientWidth track)))
                               unit (case (.-deltaMode event)
                                      1 16
                                      2 (carousel-step track)
                                      1)
                               current (.-scrollLeft track)
                               next (max 0 (min max-scroll
                                                (+ current (* delta-y unit))))]
                           (when (and (pos? max-scroll) (not= next current))
                             (.preventDefault event)
                             (set! (.-scrollLeft track) next)))))))]
    (r/create-class
     {:component-did-mount
      (fn []
        (when @track-ref
          (.addEventListener @track-ref "scroll" on-scroll #js {:passive true})
          (.addEventListener @track-ref "wheel" on-wheel #js {:passive false})))
      :component-will-unmount
      (fn []
        (when @track-ref
          (.removeEventListener @track-ref "scroll" on-scroll)
          (.removeEventListener @track-ref "wheel" on-wheel)))
      :reagent-render
      (fn []
        [:div.carousel {:role "group" :aria-label (or aria-label "Carousel")}
         [:div.carousel-track
          {:ref (fn [el] (reset! track-ref el))
           :id id}
          (for [[idx item] (map-indexed vector items)]
            ^{:key idx}
            [:div.carousel-card (item-fn item idx)])]
         (when (> item-count 1)
           [:div.carousel-controls
            [:button.carousel-nav.carousel-prev
             {:type "button"
              :aria-label "Previous items"
              :disabled (zero? @active-idx)
              :on-click #(scroll-carousel! @track-ref -1)}
             (icon "arrowRight" "carousel-nav-icon carousel-nav-icon-prev")]
            [:div.carousel-dots {:role "group" :aria-label "Slide pagination"}
             (for [idx (range item-count)]
               ^{:key idx}
               [:button.carousel-dot
                {:type "button"
                 :aria-current (when (= idx @active-idx) "true")
                 :aria-label (str "Go to item " (inc idx))
                 :class (when (= idx @active-idx) "is-active")
                 :on-click #(go-to idx)}])]
            [:button.carousel-nav.carousel-next
             {:type "button"
              :aria-label "Next items"
              :disabled (>= @active-idx (dec item-count))
              :on-click #(scroll-carousel! @track-ref 1)}
             (icon "arrowRight" "carousel-nav-icon")]])])})))
