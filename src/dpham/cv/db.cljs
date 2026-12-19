(ns dpham.cv.db)

(def default-db
  "Initial application state.
  Fetched datasets live under :data, errors under :errors and every piece of
  UI state (expanded cards, active tabs, modals) under :ui-states."
  {:active-panel :welcome
   :data {}
   :errors {}
   :ui-states {:skills-tab :languages
               :plots-tab :hard-skills
               :hovered-skill nil
               :expanded-work #{}
               :expanded-education #{}
               :expanded-continuing #{}
               :grades-school nil
               :network-selection nil}})
