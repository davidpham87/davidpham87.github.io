(ns cv.theme-test
  (:require [cljs.test :refer [deftest is testing]]
            [cv.theme :as theme]))

(deftest normalize-theme-test
  (testing "accepts configured themes"
    (is (= "gemini" (theme/normalize-theme "gemini" ["gemini" "apple"])))
    (is (= "apple" (theme/normalize-theme "apple" ["gemini" "apple"]))))
  (testing "falls back safely"
    (is (= "gemini" (theme/normalize-theme "unknown" ["gemini" "apple"])))
    (is (= "gemini" (theme/normalize-theme "gemini" ["apple" "gemini"])))
    (is (= "apple" (theme/normalize-theme "unknown" ["apple" "gemini"])))
    (is (= "gemini" (theme/normalize-theme nil []))))
  (testing "ignores themes without details"
    (is (= "gemini" (theme/normalize-theme "unknown-theme" ["unknown-theme" "gemini"])))))

(deftest dark-theme-test
  (is (theme/dark-theme? "cyberpunk"))
  (is (theme/dark-theme? "sunset"))
  (is (not (theme/dark-theme? "gemini")))
  (is (not (theme/dark-theme? "apple")))
  (is (not (theme/dark-theme? "mono"))))

(defn with-fake-dom [f]
  (let [storage (atom {})
        events (atom [])
        root #js {:dataset #js {} :style #js {}}
        globals js/globalThis
        saved (into {} (map (fn [k] [k (when (js/Reflect.has globals k)
                                        (js/Reflect.get globals k))])
                            ["localStorage" "document" "window"]))]
    (js/Reflect.set globals "localStorage"
                    #js {:getItem (fn [k] (get @storage k nil))
                         :setItem (fn [k v] (swap! storage assoc k v))})
    (js/Reflect.set globals "document" #js {:documentElement root})
    (js/Reflect.set globals "window" #js {:dispatchEvent (fn [e] (swap! events conj e))})
    (try
      (f {:storage storage :events events :root root})
      (finally
        (doseq [[k v] saved]
          (if (some? v)
            (js/Reflect.set globals k v)
            (js/Reflect.deleteProperty globals k)))))))

(deftest apply-theme-test
  (with-fake-dom
    (fn [{:keys [storage events root]}]
      (is (nil? (theme/stored-theme!)))
      (is (= "apple" (theme/apply-theme! "apple" ["gemini" "apple"])))
      (is (= "apple" (.. root -dataset -theme)))
      (is (= "light" (.. root -style -colorScheme)))
      (is (= "apple" (get @storage theme/storage-key)))
      (is (= "apple" (theme/stored-theme!)))
      (is (= 1 (count @events)))
      (is (= "cv:themechange" (.-type (first @events))))
      (is (= "apple" (aget (aget (first @events) "detail") "theme")))
      (testing "dark themes set dark color-scheme"
        (is (= "cyberpunk" (theme/apply-theme! "cyberpunk" ["gemini" "cyberpunk"])))
        (is (= "dark" (.. root -style -colorScheme))))
      (testing "invalid theme falls back and persists"
        (is (= "gemini" (theme/apply-theme! "invalid" ["gemini" "apple"])))
        (is (= "gemini" (get @storage theme/storage-key)))))))
