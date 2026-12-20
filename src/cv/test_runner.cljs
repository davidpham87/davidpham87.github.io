(ns cv.test-runner
  (:require [cljs.test :as test]
            [cv.theme-test]
            [cv.rich-text-test]
            [cv.util-test]))

(defmethod test/report [:cljs.test/default :end-run-tests] [m]
  (if (test/successful? m)
    (js/process.exit 0)
    (js/process.exit 1)))

(defn main []
  (test/run-tests 'cv.theme-test
                  'cv.rich-text-test
                  'cv.util-test))
