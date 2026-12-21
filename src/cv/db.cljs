(ns cv.db)

(def default-db
  {:view nil
   :embedding-map nil
   :load-error? false
   :theme "gemini"
   :available-themes ["gemini"]
   :settings-open? false
   :map {:filter "all"
         :query ""
         :selected-id nil
         :hovered-id nil
         :show-links true
         :color-mode :type
         :renderer-type nil
         :status :idle}})
