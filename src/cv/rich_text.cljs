(ns cv.rich-text
  (:require [clojure.string :as str]))

(defn escape-html [s]
  (-> (str s)
      (str/replace #"&" "&amp;")
      (str/replace #"<" "&lt;")
      (str/replace #">" "&gt;")
      (str/replace #"\"" "&quot;")))

(defn rich-text
  "Converts lightweight markup in data strings to safe HTML.
   Supports: [text](url), *italic*, **bold**, `code`, newlines."
  [s]
  (if (or (nil? s) (str/blank? (str s)))
    ""
    (-> (escape-html s)
        ;; Links: [text](url)
        (str/replace #"\[([^\]]+)\]\(([^)]+)\)"
                     (fn [[_ text url]]
                       (str "<a href=\"" (escape-html (str/trim url))
                            "\" target=\"_blank\" rel=\"noopener noreferrer\">" text "</a>")))
        ;; Bold: **text**
        (str/replace #"\*\*([^*]+)\*\*" "<strong>$1</strong>")
        ;; Italic: *text* (single asterisk, not part of bold)
        (str/replace #"(^|[^*])\*([^*\n]+)\*(?!\*)" "$1<em>$2</em>")
        ;; Inline code: `text`
        (str/replace #"`([^`]+)`" "<code>$1</code>")
        ;; Preserve newlines
        (str/replace #"\n" "<br>"))))
