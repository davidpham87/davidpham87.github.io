(ns cv.util-test
  (:require [cljs.test :refer [deftest is testing]]
            [cv.util :as util]))

(deftest company-initials-test
  (is (= "VAM" (util/company-initials "Vontobel Asset Management")))
  (is (= "Z" (util/company-initials "ZKB")))
  (is (= "EZ" (util/company-initials "ETH Zurich"))))

(deftest xp-label-test
  (is (nil? (util/xp-label nil)))
  (is (= "1 yr" (util/xp-label 1)))
  (is (= "7 yrs" (util/xp-label 7)))
  (is (= "10 mo" (util/xp-label 0.8))))

(deftest sort-by-xp-desc-test
  (is (= [3 2 1] (mapv :xp (util/sort-by-xp-desc [{:xp 1} {:xp 3} {:xp 2}]))))
  (is (= [:a :b] (mapv :id (util/sort-by-xp-desc [{:id :a} {:id :b :xp 0}])))))

(deftest normalize-search-test
  (is (= "eth zurich" (util/normalize-search "ETH Zürich")))
  (is (= "abc" (util/normalize-search "ABC"))))

(deftest normalize-spherical-position-test
  (testing "normalizes positions while preserving direction"
    (let [[x y z] (util/normalize-spherical-position [3 4 0])]
      (is (< (js/Math.abs (- x 0.6)) 1e-12))
      (is (< (js/Math.abs (- y 0.8)) 1e-12))
      (is (zero? z))
      (is (< (js/Math.abs (- (js/Math.hypot x y z) 1)) 1e-12))))
  (testing "uses a deterministic fallback for zero or invalid positions"
    (is (= [0 0 1] (util/normalize-spherical-position [0 0 0])))
    (is (= [0 0 1] (util/normalize-spherical-position nil)))
    (is (= [0 0 1] (util/normalize-spherical-position [js/Infinity 0 0])))))

(deftest node-matches-test
  (let [node {:type "company" :label "ETH Zurich" :group "Education" :description "MSc"}]
    (testing "type filter"
      (is (util/node-matches? node "all" ""))
      (is (util/node-matches? node "company" ""))
      (is (not (util/node-matches? node "skill" ""))))
    (testing "query matches label, group, description"
      (is (util/node-matches? node "all" "eth"))
      (is (util/node-matches? node "all" "zurich"))
      (is (util/node-matches? node "all" "education"))
      (is (util/node-matches? node "all" "msc"))
      (is (not (util/node-matches? node "all" "nonexistent"))))
    (testing "query is accent-insensitive and case-insensitive"
      (is (util/node-matches? {:type "company" :label "Zürcherkantonalbank"} "all" "zurcher"))))
  (testing "ZKB fixture (ported from node test suite)"
    (let [node {:label "ZKB"
                :fullName "Zürcherkantonalbank"
                :type "company"
                :group "Professional experience"
                :description "Senior Risk Engineer in Market Risk"}]
      (is (util/node-matches? node "all" ""))
      (is (util/node-matches? node "company" ""))
      (is (not (util/node-matches? node "education" "")))
      (is (util/node-matches? node "all" "market risk"))
      (is (util/node-matches? node "all" "zurcher"))
      (is (not (util/node-matches? node "all" "python"))))))
