(ns cv.views
  "App shell: nav, hero, footer, settings dialog, and section dispatch."
  (:require [reagent.core :as r]
            [re-frame.core :as rf]
            [clojure.string :as str]
            [cv.ui :as ui]
            [cv.sections :as sections]
            [cv.viz :as viz]
            [cv.theme :as theme]
            [cv.anim :as anim]
            [cv.events :as events]
            [cv.subs :as subs]))

(defn nav-view [view]
  (let [person (:person view)
        sections-map (:sections view)
        nav-items (->> (:section-order view)
                       (map (fn [id]
                              {:id id
                               :meta (get sections-map (keyword id))}))
                       (filter (fn [{:keys [meta]}]
                                 (and meta (:nav-label meta)))))]
    [:nav.nav {:aria-label "Primary"}
     [:div.container
      [:div.nav-inner
       [:a.nav-brand {:href "#top"}
        (:first-name person) [:span "."] (:last-name person)]
       [:ul.nav-links
        (for [item nav-items]
          ^{:key (:id item)}
          [:li [:a.nav-link {:href (str "#" (:id item))}
                (get-in item [:meta :nav-label])]])]
       [:div.nav-actions
        [:button#settings-button.nav-settings
         {:type "button"
          :aria-label "Appearance settings"
          :title "Appearance settings"
          :aria-haspopup "dialog"
          :on-click #(rf/dispatch [::events/settings-open])}
         (ui/icon "settings" "nav-settings-icon")]
        [:a.nav-cta {:href "#contact"}
         (ui/icon "mail" "nav-cta-icon")
         [:span.nav-cta-label "Contact"]]]]]
     [:div.nav-progress [:div.nav-progress-bar]]]))

(defn hero-view [view]
  (let [person (:person view)
        config (:hero view)]
    [:header#top.hero
     [:div.container
      [:div.hero-grid
       [:div.hero-content
        [:div.hero-greeting
         (or (:greeting config) "Open to new opportunities")]
        [:h1.hero-name
         (:first-name person) " " [:span.accent (:last-name person)]]
        [:p.hero-title (or (:title config) (:job-title person))]
        [:p.hero-bio (:summary person)]
        [:div.hero-actions
         [:a.btn.btn-primary {:href "#contact"}
          (ui/icon "mail") [:span (or (:primary-cta config) "Get in touch")]]
         [:a.btn.btn-secondary {:href "#experience"}
          [:span (or (:secondary-cta config) "View experience")]
          (ui/icon "arrowRight")]]
        (ui/social-links (:links person) "hero-social")]
       [:div.hero-photo-wrapper
        [:img.hero-photo {:src (or (:photo config) "images/photo_casual.jpg")
                          :alt (:name person) :width 256 :height 256
                          :fetchPriority "high"}]
        [:div.hero-photo-badge
         [:span.dot] [:span (or (:photo-badge config) (:location person))]]]]]]))

(defn footer-view [view]
  [:footer.footer
   [:div.container
    [:div.footer-inner
     [:p.footer-text
      (str "© " (.getFullYear (js/Date.)) " " (get-in view [:person :name]) ". Designed & built with care.")]
     [:ul.footer-links
      [:li [:a.footer-link {:href "#top"} "Back to top"]]
      [:li [:a.footer-link {:href "https://github.com/davidpham87/davidpham87.github.io"
                            :target "_blank" :rel "noopener noreferrer"} "Source on GitHub"]]]]]])

(defn- theme-option [theme-name current-theme status]
  (let [details (get theme/theme-details theme-name)]
    [:label.settings-theme-option
     {:data-theme-option theme-name
      :class (when (= theme-name current-theme) "is-selected")}
     [:input {:type "radio"
              :name "cv-theme"
              :value theme-name
              :checked (= theme-name current-theme)
              :on-change (fn [_]
                           (rf/dispatch [::events/set-theme theme-name])
                           (reset! status (str (:name details) " theme applied")))}]
     [:span {:class (str "settings-swatch " theme-name) :aria-hidden "true"}
      [:span.settings-swatch-surface]
      [:span.settings-swatch-accent]]
     [:span.settings-theme-copy
      [:span.settings-theme-name (:name details)]
      [:span.settings-theme-description (:description details)]]
     [:span.settings-radio-indicator {:aria-hidden "true"}]]))

(defn- settings-dialog []
  (let [status (r/atom "")
        dialog-ref (atom nil)
        latest (atom {:open? false})]
    (r/create-class
     {:component-did-mount
      (fn [_]
        (when (and @dialog-ref (:open? @latest))
          (.showModal @dialog-ref)))
      :component-did-update
      (fn [_]
        (when-let [dialog @dialog-ref]
          (if (:open? @latest)
            (when-not (.-open dialog) (.showModal dialog))
            (when (.-open dialog) (.close dialog)))))
      :reagent-render
      (fn []
        ;; Deref subscriptions inside render so Reagent tracks them reactively.
        (let [open? @(rf/subscribe [::subs/settings-open?])
              current-theme @(rf/subscribe [::subs/theme])
              available @(rf/subscribe [::subs/available-themes])
              themes (vec (filter #(contains? theme/theme-details %) available))]
          (reset! latest {:open? open?})
          [:dialog.settings-dialog
           {:ref (fn [el] (reset! dialog-ref el))
            :aria-labelledby "settings-title"
            :aria-describedby "settings-description"
            :on-close (fn [_]
                        (when (:open? @latest)
                          (rf/dispatch [::events/settings-close])))
            :on-click (fn [e]
                        (when (identical? (.-currentTarget e) (.-target e))
                          (let [bounds (.getBoundingClientRect (.-currentTarget e))]
                            (when (or (< (.-clientX e) (.-left bounds))
                                      (> (.-clientX e) (.-right bounds))
                                      (< (.-clientY e) (.-top bounds))
                                      (> (.-clientY e) (.-bottom bounds)))
                              (rf/dispatch [::events/settings-close])))))}
           [:div.settings-panel
            [:div.settings-header
             [:div
              [:p#settings-eyebrow.settings-eyebrow "Make it yours"]
              [:h2#settings-title.settings-title "Appearance"]]
             [:button.settings-close
              {:type "button"
               :aria-label "Close appearance settings"
               :on-click #(rf/dispatch [::events/settings-close])}
              "×"]]
            [:p#settings-description.settings-description
             "Choose a visual style. Your preference is saved on this device."]
            [:fieldset.settings-options
             [:legend.settings-legend "Interface theme"]
             (for [theme-name themes]
               ^{:key theme-name} [theme-option theme-name current-theme status])]
            [:div.settings-footer
             [:p.settings-status {:role "status" :aria-live "polite"} @status]
             [:button.btn.btn-primary.settings-done
              {:type "button" :on-click #(rf/dispatch [::events/settings-close])}
              "Done"]]]]))})))

(defn- section-view [view section-id]
  (case section-id
    "experience" [sections/experience-view view]
    "education" [sections/education-view view]
    "certifications" [sections/certifications-view view]
    "competencies" [sections/competencies-view view]
    "skills" [sections/skills-view view]
    "programming" [sections/programming-view view]
    "embedding-map" (let [render-fn (get @viz/section-renderers "embedding-map")]
                      (if render-fn
                        [render-fn view]
                        [:section#embedding-map.section.embedding-section
                         [:div.container
                          [:div.loading [:div.loading-spinner] [:p "Loading 3D map…"]]]]))
    "about" [sections/about-view view]
    "contact" [sections/contact-view view]
    nil))

(defn app []
  (r/create-class
   {:component-did-mount (fn [_] (anim/scan!))
    :component-did-update (fn [_] (anim/scan!))
    :reagent-render
    (fn []
      ;; Deref subscriptions inside render so Reagent tracks them reactively.
      (let [view @(rf/subscribe [::subs/view])
            load-error? @(rf/subscribe [::subs/load-error?])]
        (cond
          load-error?
          [:main#main-content
           [:div.loading [:p.loading-error "Failed to load content. Please refresh the page."]]]

          (nil? view)
          [:main#main-content
           [:div.loading [:div.loading-spinner] [:p "Loading…"]]]

          :else
          [:<>
           [:a.skip-link.visually-hidden {:href "#main-content"} "Skip to main content"]
           [nav-view view]
           [:main#main-content {:tabIndex -1}
            [hero-view view]
            (for [section-id (:section-order view)]
              ^{:key section-id} [section-view view section-id])]
           [footer-view view]
           [settings-dialog]])))}))
