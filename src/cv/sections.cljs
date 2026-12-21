(ns cv.sections
  "Reagent components for the CV content sections."
  (:require [clojure.string :as str]
            [reagent.core :as r]
            [cv.ui :as ui]
            [cv.util :as util]
            [cv.rich-text :as rt]))

(defn- flip-card! [e]
  (.stopPropagation e)
  (let [card (.closest (.-currentTarget e) ".flip-card")]
    (when card
      (.toggle (.-classList card) "is-flipped")
      (.add (.-classList card) "is-manual"))))

(defn- logo-badge [logo short-name small?]
  [:span {:class (str "company-logo" (when small? " company-logo-sm") (when-not logo " is-fallback"))}
   [:span.company-logo-fallback (util/company-initials short-name)]
   (when logo
     [:img.company-logo-image
      {:src logo
       :alt (str short-name " logo")
       :width 48 :height 48 :loading "lazy"
       :on-error (fn [e]
                   (-> e .-target .-parentNode .-classList (.add "is-fallback")))}])])

(defn- timeline-item-view [idx job desc-map companies]
  (let [company-name (:company job)
        meta (get companies (keyword company-name))
        short-name (or (:shortName meta) company-name)
        logo (:logo meta)
        details (:html-text (get desc-map company-name))
        skills (some-> (:gain-skills job) (str/split #","))
        website (:website job)
        role (or (:job-dsc job) "")]
    [:div {:class (str "timeline-item reveal" (when (zero? idx) " current"))}
     [:div.timeline-marker]
     [:div.flip-card
      [:div.flip-card-inner
       [:div.flip-card-face.flip-card-front.timeline-card
        [:button.flip-toggle {:type "button" :aria-label "Show details" :title "Flip card"
                              :on-click flip-card!}
         (ui/icon "flip")]
        [:div.timeline-header
         [:div.timeline-identity
          (logo-badge logo short-name false)
          (if (and website (str/starts-with? website "http"))
            [:h3.timeline-company
             [:a {:href website :target "_blank" :rel "noopener noreferrer"} company-name]]
            [:h3.timeline-company company-name])]
         [:span.timeline-date (or (:job-date job) "")]]
        [:p.timeline-role role]
        (when (:location job) [:p.timeline-location (:location job)])
        (when (seq skills)
          [:div.timeline-skills
           (for [skill skills]
             (let [s (str/trim skill)]
               (when (seq s)
                 ^{:key s} [:span.tag s])))])
        (when (seq details)
          [:div.flip-hint (ui/icon "layers") [:span "Scroll or tap to flip for details"]])]
       [:div.flip-card-face.flip-card-back.timeline-card
        [:button.flip-toggle {:type "button" :aria-label "Show summary" :title "Flip card"
                              :on-click flip-card!}
         (ui/icon "flip")]
        [:div.flip-card-back-header
         (logo-badge logo short-name true)
         [:div.flip-card-back-idtext
          [:span.flip-card-back-eyebrow (ui/icon "briefcase") [:span "Experience details"]]
          [:span.flip-card-back-company company-name]
          [:span.flip-card-back-role role]]]
        (when (seq details)
          [:ul.timeline-details
           (for [d details]
             ^{:key d} (ui/rich :li d))])]]]]))
(defn experience-view [view]
  (let [desc-map (util/index-by :company (:workDesc view))
        companies (:companies view)]
    [:section#experience.section
     [:div.container
      (ui/section-header view "experience"
                         {:eyebrow "Career"
                          :title "Professional Experience"
                          :subtitle "A track record of applying quantitative methods and software engineering in finance, research, and technology."})
      [:div.timeline
       (doall
        (map-indexed
         (fn [idx job] (timeline-item-view idx job desc-map companies))
         (:workXp view)))]]]))

(defn- edu-card-view [edu]
  [:article.edu-card.reveal
   [:div.edu-banner
    (when (:media edu)
      [:img.edu-banner-image {:src (:media edu)
                              :alt (str (:name edu) " campus")
                              :loading "lazy"}])
    [:div.edu-banner-content
     (if (:website edu)
       [:h3.edu-institution [:a {:href (:website edu) :target "_blank" :rel "noopener noreferrer"} (:name edu)]]
       [:h3.edu-institution (:name edu)])
     [:p.edu-location (or (:location edu) "")]]]
   [:div.edu-card-body
    [:p.edu-degree (:degree edu)]
    [:div.edu-meta
     (when (:graduation-date edu)
       [:span.edu-meta-item (ui/icon "calendar") [:span (str "Class of " (:graduation-date edu))]])
     (when (:gpa edu)
       [:span.edu-meta-item (ui/icon "award") [:span (str "GPA: " (:gpa edu))]])]
    (when (seq (:description edu))
      [:ul.edu-description
       (for [d (:description edu)]
         ^{:key d} (ui/rich :li d))])
    (when (seq (:grades edu))
      [:details.edu-grades
       [:summary.edu-grades-summary
        (ui/icon "graduation")
        [:span (str "Course Grades (" (count (:grades edu)) ")")]]
       [:ul.edu-grades-list
        (for [g (:grades edu)]
          ^{:key g} [:li.edu-grades-item g])]])]])

(defn education-view [view]
  (let [edu-items (:formalEdu view)]
    [:section#education.section
     {:style {:background "var(--color-surface-sunken)"}}
     [:div.container
      (ui/section-header view "education"
                         {:eyebrow "Foundation"
                          :title "Education"
                          :subtitle "Rigorous mathematical training at leading European and Canadian institutions."})
      [ui/carousel {:items edu-items
                    :aria-label "Education history"
                    :id "education-carousel"
                    :item-fn (fn [edu _idx] (edu-card-view edu))}]]]))

(defn certifications-view [view]
  [:section#certifications.section-sm
   [:div.container
    (ui/section-header view "certifications"
                       {:eyebrow "Continuous Learning"
                        :title "Certifications & Courses"
                        :subtitle "Always sharpening the toolkit — verified credentials in machine learning, finance, and data science."})
    [:div.cert-grid
     (for [cert (:continuingEdu view)]
       ^{:key (:key cert)}
       [:article.cert-card.reveal
        [:div.cert-header
         [:div
          (if (:website cert)
            [:h3.cert-name [:a {:href (:website cert) :target "_blank" :rel "noopener noreferrer"} (:name cert)]]
            [:h3.cert-name (:name cert)])
          (when (:plateform cert) [:p.cert-platform (:plateform cert)])]
         (when (:graduation-date cert) [:span.cert-year (str (:graduation-date cert))])]
        (when (seq (:description cert))
          [:ul.cert-description
           (for [d (:description cert)]
             ^{:key d} (ui/rich :li d))])
        (when (:verification-link cert)
          [:a.cert-verify {:href (:verification-link cert) :target "_blank" :rel "noopener noreferrer"}
           (ui/icon "check") [:span "Verify credential"] (ui/icon "external")])])]]])

(defn competencies-view [view]
  [:section#competencies.section-sm
   {:style {:background "var(--color-surface-sunken)"}}
   [:div.container
    (ui/section-header view "competencies"
                       {:eyebrow "Expertise"
                        :title "Core Competencies"
                        :subtitle "A honest self-assessment of where I deliver the most value."})
    [:div.card.reveal {:style {:max-width "48rem" :margin "0 auto"}}
     [:div.skill-bars
      (for [skill (:hardSkills view)]
        (let [level (or (:level skill) 0)]
          ^{:key (:subject skill)}
          [:div.skill-bar-item
           [:div.skill-bar-header
            [:span.skill-bar-name (:subject skill)]
            [:span.skill-bar-level (str level "%")]]
           [:div.skill-bar-track
            [:div.skill-bar-fill {:style {:width "0%"} :data-width (str level "%")}]]
           (when (:desc skill)
             (ui/rich :p.skill-bar-desc (str/replace (:desc skill) #"(?i)<br\s*/?>" "\n")))]))]]]])

(def category-icons
  {"data-analysis" "chart"
   "software-engineering" "code"
   "languages" "globe"
   "personality" "heart"})

(defn- skill-tab-id [k idx]
  (str "skill-tab-" k "-" idx))

(defn- skill-panel-id [k idx]
  (str "skill-panel-" k "-" idx))

(defn- skill-category-card [category-entry]
  (let [[key category] category-entry
        k (name key)
        sections (vec (:sections category))
        active-tab (r/atom 0)
        select-tab! (fn [idx]
                      (reset! active-tab idx)
                      (when-let [tab (js/document.getElementById (skill-tab-id k idx))]
                        (.focus tab)))
        on-tab-key-down (fn [event]
                          (let [last-idx (dec (count sections))
                                current @active-tab
                                next-idx (case (.-key event)
                                           "ArrowRight" (if (= current last-idx) 0 (inc current))
                                           "ArrowLeft" (if (zero? current) last-idx (dec current))
                                           "Home" 0
                                           "End" last-idx
                                           nil)]
                            (when (some? next-idx)
                              (.preventDefault event)
                              (select-tab! next-idx))))]
    (fn []
      (let [selected (max 0 (min @active-tab (dec (count sections))))]
        [:article.skill-category.reveal
         [:div.skill-category-header
          [:div {:style {:display "flex" :align-items "center" :gap "var(--space-3)" :margin-bottom "var(--space-2)"}}
           [:span.about-icon {:style {:width "2.5rem" :height "2.5rem" :margin-bottom "0" :border-radius "var(--radius-lg)"}}
            (ui/icon (get category-icons k "sparkles"))]
           [:h3.skill-category-title (:title category)]]
          (when (:subheader category)
            [:p.skill-category-subtitle (:subheader category)])]
         (when (seq sections)
           [:div.skill-tabs
            {:role "tablist"
             :aria-label (str (:title category) " topics")
             :on-key-down on-tab-key-down}
            (for [[idx s] (map-indexed vector sections)]
              ^{:key (:section s)}
              [:button.skill-tab
               {:type "button"
                :id (skill-tab-id k idx)
                :role "tab"
                :aria-selected (str (= idx selected))
                :aria-controls (skill-panel-id k idx)
                :tabIndex (if (= idx selected) 0 -1)
                :class (when (= idx selected) "is-active")
                :on-click #(reset! active-tab idx)}
               (:section s)])])
         (for [[idx s] (map-indexed vector sections)]
           ^{:key (:section s)}
           [:div.skill-tab-panel
            {:id (skill-panel-id k idx)
             :role "tabpanel"
             :aria-labelledby (skill-tab-id k idx)
             :hidden (not= idx selected)
             :tabIndex 0}
            (ui/rich :p.skill-item-desc (:description s))])]))))

(defn skills-view [view]
  (let [skills-data (:skillsData view)
        categories (vec skills-data)]
    [:section#skills.section
     [:div.container
      (ui/section-header view "skills"
                         {:eyebrow "What I Bring"
                          :title "Skills & Expertise"
                          :subtitle "Beyond tools and technologies — the thinking, values, and communication that shape how I work."})
      [:div.skills-layout
       [ui/carousel {:items categories
                     :aria-label "Skill categories"
                     :id "skills-carousel"
                     :item-fn (fn [entry _idx] [skill-category-card entry])}]]]]))

(defn programming-view [view]
  (let [nodes (util/sort-by-xp-desc (get-in view [:progSkills :nodes]))]
    [:section#programming.section-sm
     {:style {:background "var(--color-surface-sunken)"}}
     [:div.container
      (ui/section-header view "programming"
                         {:eyebrow "Toolbox"
                          :title "Programming Languages"
                          :subtitle "Languages I reach for, with years of hands-on experience and the ecosystems I know best."})
      [:div.prog-grid
       (for [node nodes]
         ^{:key (:name node)}
         [:article.prog-card.reveal
          [:div.prog-card-header
           [:h3.prog-name (:name node)]
           (when-let [label (util/xp-label (:xp node))]
             [:span.prog-xp label])]
          (when (:projects node)
            [:p.prog-detail {:dangerouslySetInnerHTML (r/unsafe-html (str "<strong>Projects:</strong> " (rt/escape-html (:projects node))))}])
          (when (:level node)
            (ui/html :p.prog-detail
                     (str "<strong>Level:</strong> " (rt/escape-html (:level node))
                          (when (:levelUrl node)
                            (str " <a href=\"" (rt/escape-html (:levelUrl node))
                                 "\" target=\"_blank\" rel=\"noopener noreferrer\" style=\"color:var(--color-primary);font-weight:500;\">Reference</a>")))))
          (when (:packages node)
            [:div.prog-packages
             (for [p (str/split (:packages node) #",")]
               (let [trimmed (str/trim p)]
                 (when (seq trimmed) ^{:key trimmed} [:span.prog-package trimmed])))])])]]]))

(defn- about-card-view [personality-icons s]
  [:article.about-card.reveal
   [:div.about-icon (ui/icon (get personality-icons (:section s) "user"))]
   [:h3.about-card-title (:section s)]
   (ui/rich :p.about-card-desc (:description s))])

(defn- language-card-view [flag-map s]
  [:div.lang-card.reveal
   [:span.lang-flag (get flag-map (:section s) "🌐")]
   [:div
    [:h3.lang-name (:section s)]
    (ui/rich :p.lang-level (:description s))]])

(defn about-view [view]
  (let [skills-data (:skillsData view)
        personality (:personality skills-data)
        languages (:languages skills-data)
        flag-map {"French" "🇫🇷" "English" "🇬🇧" "German" "🇩🇪" "Vietnamese" "🇻🇳"}
        personality-icons {"Authentic" "shield" "Helpful" "heart" "Sound" "check"}]
    [:section#about.section
     [:div.container
      (ui/section-header view "about"
                         {:eyebrow "Beyond the Resume"
                          :title "How I Work"
                          :subtitle "The values and traits that define my approach — because we are more than our titles."})
      (when (seq (:sections personality))
        [ui/carousel {:items (:sections personality)
                      :aria-label "Working style"
                      :id "about-carousel"
                      :item-fn (fn [s _idx] (about-card-view personality-icons s))}])
      (when (seq (:sections languages))
        [:<>
         [:div.section-header.reveal {:style {:margin-top "var(--space-16)"}}
          [:span.section-eyebrow "Communication"]
          [:h2.section-title "Languages"]
          [:p.section-subtitle (or (:subheader languages) "")]]
         [ui/carousel {:items (:sections languages)
                       :aria-label "Languages"
                       :id "languages-carousel"
                       :item-fn (fn [s _idx] (language-card-view flag-map s))}]])]]))

(defn contact-view [view]
  (let [person (:person view)
        content (get-in view [:sections :contact])
        linkedin (first (filter #(= "linkedin" (:icon %)) (:links person)))]
    [:section#contact.contact
     [:div.container
      [:div.contact-inner
       [:h2.contact-title (or (:title content) "Let's build something meaningful")]
       [:p.contact-subtitle (or (:subtitle content) "")]
       [:div.contact-actions
        [:a.btn.btn-primary {:href (str "mailto:" (:email person))}
         (ui/icon "mail") [:span (:email person)]]
        (when linkedin
          [:a.btn.btn-secondary {:href (:url linkedin) :target "_blank" :rel "noopener noreferrer"}
           (ui/icon "linkedin") [:span "Connect on LinkedIn"]])]
       (ui/social-links (filter #(not= "mail" (:icon %)) (:links person)) "contact-social")]]]))
