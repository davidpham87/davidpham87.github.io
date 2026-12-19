(ns dpham.cv.components.markdown
  "Markdown rendering through marked, styled with Tailwind typography.
  Uses react/createElement directly so the dangerouslySetInnerHTML prop
  reaches React untouched."
  (:require
   ["marked" :as marked]
   ["react" :as react]))

(defn markdown
  "Renders a markdown string as styled HTML."
  ([text]
   (markdown text ""))
  ([text extra-class]
   (let [html (marked/parse (or text "") #js {:breaks true})
         props #js {:className (str "prose prose-slate max-w-none text-sm " extra-class)
                    :dangerouslySetInnerHTML #js {:__html html}}]
     (react/createElement "div" props))))
