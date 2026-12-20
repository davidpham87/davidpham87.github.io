(ns cv.rich-text-test
  (:require [cljs.test :refer [deftest is testing]]
            [cv.rich-text :as rt]))

(deftest escape-html-test
  (is (= "&lt;script&gt;" (rt/escape-html "<script>")))
  (is (= "&amp;&quot;" (rt/escape-html "&\""))))

(deftest rich-text-test
  (testing "empty input"
    (is (= "" (rt/rich-text nil)))
    (is (= "" (rt/rich-text ""))))
  (testing "links"
    (is (= "<a href=\"https://example.com\" target=\"_blank\" rel=\"noopener noreferrer\">Example</a>"
           (rt/rich-text "[Example](https://example.com)"))))
  (testing "bold and italic"
    (is (= "<strong>bold</strong>" (rt/rich-text "**bold**")))
    (is (= "<em>italic</em>" (rt/rich-text "*italic*"))))
  (testing "inline code"
    (is (= "<code>code</code>" (rt/rich-text "`code`"))))
  (testing "newlines become breaks"
    (is (= "a<br>b" (rt/rich-text "a\nb"))))
  (testing "html is escaped before markup"
    (is (= "&lt;b&gt;" (rt/rich-text "<b>")))))
