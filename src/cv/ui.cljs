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
