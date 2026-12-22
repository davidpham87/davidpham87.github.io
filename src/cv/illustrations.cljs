(ns cv.illustrations
  "Decorative SVG illustrations used as media banners on How I Work cards."
  (:require [reagent.core :as r]))

;; Each illustration is a self-contained SVG string designed to fill a
;; card media banner. They use currentColor and CSS custom properties so
;; they adapt to the active theme.

(def illustrations
  {;; --- Personality traits ---
   "Authentic"
   (str
    "<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 400 200\" preserveAspectRatio=\"xMidYMid slice\">"
    "<defs>"
    "<linearGradient id=\"auth-bg\" x1=\"0\" y1=\"0\" x2=\"1\" y2=\"1\">"
    "<stop offset=\"0\" stop-color=\"var(--color-primary-soft)\"/>"
    "<stop offset=\"1\" stop-color=\"var(--color-surface-sunken)\"/>"
    "</linearGradient>"
    "<linearGradient id=\"auth-beam\" x1=\"0\" y1=\"0\" x2=\"1\" y2=\"0\">"
    "<stop offset=\"0\" stop-color=\"var(--color-primary)\" stop-opacity=\"0.9\"/>"
    "<stop offset=\"1\" stop-color=\"var(--color-primary)\" stop-opacity=\"0.1\"/>"
    "</linearGradient>"
    "</defs>"
    "<rect width=\"400\" height=\"200\" fill=\"url(#auth-bg)\"/>"
    ;; radiating light beams from prism
    "<g opacity=\"0.35\">"
    "<polygon points=\"200,80 60,20 80,10\" fill=\"var(--color-primary)\" opacity=\"0.15\"/>"
    "<polygon points=\"200,80 340,20 320,10\" fill=\"var(--color-primary)\" opacity=\"0.15\"/>"
    "<polygon points=\"200,80 40,120 50,140\" fill=\"var(--color-primary)\" opacity=\"0.12\"/>"
    "<polygon points=\"200,80 360,120 350,140\" fill=\"var(--color-primary)\" opacity=\"0.12\"/>"
    "<polygon points=\"200,80 120,190 160,195\" fill=\"var(--color-primary)\" opacity=\"0.1\"/>"
    "<polygon points=\"200,80 280,190 240,195\" fill=\"var(--color-primary)\" opacity=\"0.1\"/>"
    "</g>"
    ;; incoming light beam
    "<polygon points=\"0,60 185,95 185,105 0,80\" fill=\"url(#auth-beam)\" opacity=\"0.5\"/>"
    ;; prism (triangle crystal)
    "<polygon points=\"200,40 160,130 240,130\" fill=\"none\" stroke=\"var(--color-primary)\" stroke-width=\"3\" stroke-linejoin=\"round\"/>"
    "<polygon points=\"200,40 160,130 240,130\" fill=\"var(--color-primary)\" opacity=\"0.08\"/>"
    ;; inner refraction line
    "<line x1=\"200\" y1=\"40\" x2=\"200\" y2=\"130\" stroke=\"var(--color-primary)\" stroke-width=\"1\" opacity=\"0.3\"/>"
    "<line x1=\"185\" y1=\"95\" x2=\"200\" y2=\"130\" stroke=\"var(--color-primary)\" stroke-width=\"1\" opacity=\"0.3\"/>"
    ;; scattered light particles
    "<circle cx=\"120\" cy=\"60\" r=\"2.5\" fill=\"var(--color-primary)\" opacity=\"0.5\"/>"
    "<circle cx=\"290\" cy=\"55\" r=\"2\" fill=\"var(--color-primary)\" opacity=\"0.4\"/>"
    "<circle cx=\"95\" cy=\"150\" r=\"2\" fill=\"var(--color-primary)\" opacity=\"0.35\"/>"
    "<circle cx=\"310\" cy=\"145\" r=\"2.5\" fill=\"var(--color-primary)\" opacity=\"0.45\"/>"
    "<circle cx=\"200\" cy=\"170\" r=\"2\" fill=\"var(--color-primary)\" opacity=\"0.3\"/>"
    "<circle cx=\"55\" cy=\"95\" r=\"1.5\" fill=\"var(--color-primary)\" opacity=\"0.3\"/>"
    "<circle cx=\"345\" cy=\"90\" r=\"1.5\" fill=\"var(--color-primary)\" opacity=\"0.3\"/>"
    ;; baseline reflection
    "<ellipse cx=\"200\" cy=\"140\" rx=\"55\" ry=\"6\" fill=\"var(--color-primary)\" opacity=\"0.06\"/>"
    "</svg>")

   "Helpful"
   (str
    "<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 400 200\" preserveAspectRatio=\"xMidYMid slice\">"
    "<defs>"
    "<linearGradient id=\"help-bg\" x1=\"0\" y1=\"0\" x2=\"1\" y2=\"1\">"
    "<stop offset=\"0\" stop-color=\"var(--color-primary-soft)\"/>"
    "<stop offset=\"1\" stop-color=\"var(--color-surface-sunken)\"/>"
    "</linearGradient>"
    "<radialGradient id=\"help-glow\" cx=\"0.5\" cy=\"0.5\" r=\"0.5\">"
    "<stop offset=\"0\" stop-color=\"var(--color-primary)\" stop-opacity=\"0.25\"/>"
    "<stop offset=\"1\" stop-color=\"var(--color-primary)\" stop-opacity=\"0\"/>"
    "</radialGradient>"
    "</defs>"
    "<rect width=\"400\" height=\"200\" fill=\"url(#help-bg)\"/>"
    ;; central glow
    "<circle cx=\"200\" cy=\"100\" r=\"80\" fill=\"url(#help-glow)\"/>"
    ;; orbit rings
    "<circle cx=\"200\" cy=\"100\" r=\"62\" fill=\"none\" stroke=\"var(--color-primary)\" stroke-width=\"1\" opacity=\"0.15\" stroke-dasharray=\"4 6\"/>"
    "<circle cx=\"200\" cy=\"100\" r=\"85\" fill=\"none\" stroke=\"var(--color-primary)\" stroke-width=\"1\" opacity=\"0.08\" stroke-dasharray=\"3 8\"/>"
    ;; interlocking hearts (geometric)
    "<g transform=\"translate(200 100)\">"
    ;; left heart
    "<path d=\"M-42,-8 C-42,-24 -28,-32 -16,-26 C-10,-23 -6,-17 -4,-12 C-2,-17 2,-23 8,-26 C20,-32 34,-24 34,-8 C34,6 20,18 -4,34 C-28,18 -42,6 -42,-8 Z\" "
    "fill=\"var(--color-primary)\" opacity=\"0.15\" transform=\"translate(-14 0) scale(0.85)\"/>"
    "<path d=\"M-42,-8 C-42,-24 -28,-32 -16,-26 C-10,-23 -6,-17 -4,-12 C-2,-17 2,-23 8,-26 C20,-32 34,-24 34,-8 C34,6 20,18 -4,34 C-28,18 -42,6 -42,-8 Z\" "
    "fill=\"none\" stroke=\"var(--color-primary)\" stroke-width=\"2.5\" stroke-linejoin=\"round\" transform=\"translate(-14 0) scale(0.85)\"/>"
    ;; right heart (interlocking, offset)
    "<path d=\"M-42,-8 C-42,-24 -28,-32 -16,-26 C-10,-23 -6,-17 -4,-12 C-2,-17 2,-23 8,-26 C20,-32 34,-24 34,-8 C34,6 20,18 -4,34 C-28,18 -42,6 -42,-8 Z\" "
    "fill=\"var(--color-primary)\" opacity=\"0.22\" transform=\"translate(14 0) scale(0.85)\"/>"
    "<path d=\"M-42,-8 C-42,-24 -28,-32 -16,-26 C-10,-23 -6,-17 -4,-12 C-2,-17 2,-23 8,-26 C20,-32 34,-24 34,-8 C34,6 20,18 -4,34 C-28,18 -42,6 -42,-8 Z\" "
    "fill=\"none\" stroke=\"var(--color-primary)\" stroke-width=\"2.5\" stroke-linejoin=\"round\" transform=\"translate(14 0) scale(0.85)\"/>"
    "</g>"
    ;; orbiting dots (representing people connected)
    "<circle cx=\"200\" cy=\"38\" r=\"4\" fill=\"var(--color-primary)\" opacity=\"0.5\"/>"
    "<circle cx=\"262\" cy=\"100\" r=\"4\" fill=\"var(--color-primary)\" opacity=\"0.4\"/>"
    "<circle cx=\"200\" cy=\"162\" r=\"4\" fill=\"var(--color-primary)\" opacity=\"0.5\"/>"
    "<circle cx=\"138\" cy=\"100\" r=\"4\" fill=\"var(--color-primary)\" opacity=\"0.4\"/>"
    "<circle cx=\"244\" cy=\"56\" r=\"3\" fill=\"var(--color-primary)\" opacity=\"0.3\"/>"
    "<circle cx=\"244\" cy=\"144\" r=\"3\" fill=\"var(--color-primary)\" opacity=\"0.3\"/>"
    "<circle cx=\"156\" cy=\"144\" r=\"3\" fill=\"var(--color-primary)\" opacity=\"0.3\"/>"
    "<circle cx=\"156\" cy=\"56\" r=\"3\" fill=\"var(--color-primary)\" opacity=\"0.3\"/>"
    ;; connecting lines from hearts to orbit dots
    "<g stroke=\"var(--color-primary)\" stroke-width=\"1\" opacity=\"0.12\">"
    "<line x1=\"200\" y1=\"55\" x2=\"200\" y2=\"42\"/>"
    "<line x1=\"245\" y1=\"100\" x2=\"258\" y2=\"100\"/>"
    "<line x1=\"200\" y1=\"145\" x2=\"200\" y2=\"158\"/>"
    "<line x1=\"155\" y1=\"100\" x2=\"142\" y2=\"100\"/>"
    "</g>"
    "</svg>")

   "Sound"
   (str
    "<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 400 200\" preserveAspectRatio=\"xMidYMid slice\">"
    "<defs>"
    "<linearGradient id=\"sound-bg\" x1=\"0\" y1=\"0\" x2=\"0\" y2=\"1\">"
    "<stop offset=\"0\" stop-color=\"var(--color-surface-sunken)\"/>"
    "<stop offset=\"1\" stop-color=\"var(--color-primary-soft)\"/>"
    "</linearGradient>"
    "<linearGradient id=\"sound-beam\" x1=\"0\" y1=\"0\" x2=\"1\" y2=\"0\">"
    "<stop offset=\"0\" stop-color=\"var(--color-primary)\" stop-opacity=\"0.55\"/>"
    "<stop offset=\"1\" stop-color=\"var(--color-primary)\" stop-opacity=\"0\"/>"
    "</linearGradient>"
    "<linearGradient id=\"sound-beam-l\" x1=\"1\" y1=\"0\" x2=\"0\" y2=\"0\">"
    "<stop offset=\"0\" stop-color=\"var(--color-primary)\" stop-opacity=\"0.55\"/>"
    "<stop offset=\"1\" stop-color=\"var(--color-primary)\" stop-opacity=\"0\"/>"
    "</linearGradient>"
    "</defs>"
    "<rect width=\"400\" height=\"200\" fill=\"url(#sound-bg)\"/>"
    ;; lighthouse light beams
    "<polygon points=\"200,70 400,30 400,60\" fill=\"url(#sound-beam)\"/>"
    "<polygon points=\"200,70 0,30 0,60\" fill=\"url(#sound-beam-l)\"/>"
    "<polygon points=\"200,70 400,140 400,170\" fill=\"url(#sound-beam)\" opacity=\"0.5\"/>"
    "<polygon points=\"200,70 0,140 0,170\" fill=\"url(#sound-beam-l)\" opacity=\"0.5\"/>"
    ;; sea waves (geometric)
    "<g stroke=\"var(--color-primary)\" stroke-width=\"1.5\" fill=\"none\" opacity=\"0.2\">"
    "<path d=\"M0,175 Q25,165 50,175 T100,175 T150,175 T200,175 T250,175 T300,175 T350,175 T400,175\"/>"
    "<path d=\"M0,188 Q25,178 50,188 T100,188 T150,188 T200,188 T250,188 T300,188 T350,188 T400,188\" opacity=\"0.6\"/>"
    "</g>"
    ;; lighthouse tower
    "<polygon points=\"185,175 192,95 208,95 215,175\" fill=\"var(--color-primary)\" opacity=\"0.12\"/>"
    "<polygon points=\"185,175 192,95 208,95 215,175\" fill=\"none\" stroke=\"var(--color-primary)\" stroke-width=\"2.5\" stroke-linejoin=\"round\"/>"
    ;; tower stripes
    "<line x1=\"189\" y1=\"140\" x2=\"211\" y2=\"140\" stroke=\"var(--color-primary)\" stroke-width=\"1.5\" opacity=\"0.35\"/>"
    "<line x1=\"191\" y1=\"115\" x2=\"209\" y2=\"115\" stroke=\"var(--color-primary)\" stroke-width=\"1.5\" opacity=\"0.35\"/>"
    ;; lamp room
    "<rect x=\"190\" y=\"80\" width=\"20\" height=\"15\" fill=\"var(--color-primary)\" opacity=\"0.2\"/>"
    "<rect x=\"190\" y=\"80\" width=\"20\" height=\"15\" fill=\"none\" stroke=\"var(--color-primary)\" stroke-width=\"2\"/>"
    ;; light source
    "<circle cx=\"200\" cy=\"87\" r=\"5\" fill=\"var(--color-primary)\"/>"
    "<circle cx=\"200\" cy=\"87\" r=\"10\" fill=\"var(--color-primary)\" opacity=\"0.2\"/>"
    "<circle cx=\"200\" cy=\"87\" r=\"16\" fill=\"var(--color-primary)\" opacity=\"0.08\"/>"
    ;; roof
    "<polygon points=\"186,80 200,68 214,80\" fill=\"none\" stroke=\"var(--color-primary)\" stroke-width=\"2.5\" stroke-linejoin=\"round\"/>"
    ;; gallery railing
    "<line x1=\"185\" y1=\"95\" x2=\"215\" y2=\"95\" stroke=\"var(--color-primary)\" stroke-width=\"2\"/>"
    ;; stars in sky
    "<circle cx=\"80\" cy=\"30\" r=\"1.5\" fill=\"var(--color-primary)\" opacity=\"0.4\"/>"
    "<circle cx=\"130\" cy=\"20\" r=\"1\" fill=\"var(--color-primary)\" opacity=\"0.3\"/>"
    "<circle cx=\"310\" cy=\"25\" r=\"1.5\" fill=\"var(--color-primary)\" opacity=\"0.4\"/>"
    "<circle cx=\"350\" cy=\"45\" r=\"1\" fill=\"var(--color-primary)\" opacity=\"0.3\"/>"
    "<circle cx=\"50\" cy=\"55\" r=\"1\" fill=\"var(--color-primary)\" opacity=\"0.25\"/>"
    "<circle cx=\"270\" cy=\"15\" r=\"1\" fill=\"var(--color-primary)\" opacity=\"0.3\"/>"
    ;; base rocks
    "<polygon points=\"170,175 185,175 180,185 165,185\" fill=\"var(--color-primary)\" opacity=\"0.1\"/>"
    "<polygon points=\"215,175 230,175 235,185 220,185\" fill=\"var(--color-primary)\" opacity=\"0.1\"/>"
    "</svg>")

   ;; --- Languages ---
   "French"
   (str
    "<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 400 200\" preserveAspectRatio=\"xMidYMid slice\">"
    "<defs>"
    "<linearGradient id=\"fr-bg\" x1=\"0\" y1=\"0\" x2=\"1\" y2=\"1\">"
    "<stop offset=\"0\" stop-color=\"var(--color-surface-sunken)\"/>"
    "<stop offset=\"1\" stop-color=\"var(--color-primary-soft)\"/>"
    "</linearGradient>"
    "</defs>"
    "<rect width=\"400\" height=\"200\" fill=\"url(#fr-bg)\"/>"
    ;; tricolor bands (abstract, curved)
    "<path d=\"M0,0 L140,0 Q110,100 140,200 L0,200 Z\" fill=\"#3b5bdb\" opacity=\"0.25\"/>"
    "<path d=\"M140,0 L260,0 Q230,100 260,200 L140,200 Q110,100 140,0 Z\" fill=\"var(--color-surface)\" opacity=\"0.5\"/>"
    "<path d=\"M260,0 L400,0 L400,200 L260,200 Q230,100 260,0 Z\" fill=\"#e03131\" opacity=\"0.22\"/>"
    ;; band separators
    "<path d=\"M140,0 Q110,100 140,200\" fill=\"none\" stroke=\"var(--color-primary)\" stroke-width=\"1.5\" opacity=\"0.3\"/>"
    "<path d=\"M260,0 Q230,100 260,200\" fill=\"none\" stroke=\"var(--color-primary)\" stroke-width=\"1.5\" opacity=\"0.3\"/>"
    ;; Eiffel tower (geometric, centered)
    "<g transform=\"translate(200 100)\">"
    "<polygon points=\"0,-55 -8,-20 -18,45 18,45 8,-20\" fill=\"none\" stroke=\"var(--color-primary)\" stroke-width=\"2.5\" stroke-linejoin=\"round\"/>"
    "<polygon points=\"0,-55 -8,-20 -18,45 18,45 8,-20\" fill=\"var(--color-primary)\" opacity=\"0.08\"/>"
    ;; tower platforms
    "<line x1=\"-12\" y1=\"5\" x2=\"12\" y2=\"5\" stroke=\"var(--color-primary)\" stroke-width=\"2\"/>"
    "<line x1=\"-15\" y1=\"28\" x2=\"15\" y2=\"28\" stroke=\"var(--color-primary)\" stroke-width=\"2\"/>"
    ;; arch
    "<path d=\"M-10,45 Q0,30 10,45\" fill=\"none\" stroke=\"var(--color-primary)\" stroke-width=\"2\"/>"
    ;; antenna
    "<line x1=\"0\" y1=\"-55\" x2=\"0\" y2=\"-68\" stroke=\"var(--color-primary)\" stroke-width=\"2\"/>"
    "<circle cx=\"0\" cy=\"-70\" r=\"2.5\" fill=\"var(--color-primary)\"/>"
    ;; lattice crossbars
    "<line x1=\"-5\" y1=\"-35\" x2=\"5\" y2=\"-35\" stroke=\"var(--color-primary)\" stroke-width=\"1\" opacity=\"0.5\"/>"
    "<line x1=\"-7\" y1=\"-15\" x2=\"7\" y2=\"-15\" stroke=\"var(--color-primary)\" stroke-width=\"1\" opacity=\"0.5\"/>"
    "</g>"
    ;; decorative stars
    "<circle cx=\"60\" cy=\"40\" r=\"1.5\" fill=\"var(--color-primary)\" opacity=\"0.3\"/>"
    "<circle cx=\"340\" cy=\"50\" r=\"1.5\" fill=\"var(--color-primary)\" opacity=\"0.3\"/>"
    "<circle cx=\"80\" cy=\"160\" r=\"1\" fill=\"var(--color-primary)\" opacity=\"0.25\"/>"
    "<circle cx=\"320\" cy=\"155\" r=\"1\" fill=\"var(--color-primary)\" opacity=\"0.25\"/>"
    "</svg>")

   "English"
   (str
    "<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 400 200\" preserveAspectRatio=\"xMidYMid slice\">"
    "<defs>"
    "<linearGradient id=\"en-bg\" x1=\"0\" y1=\"0\" x2=\"1\" y2=\"1\">"
    "<stop offset=\"0\" stop-color=\"var(--color-primary-soft)\"/>"
    "<stop offset=\"1\" stop-color=\"var(--color-surface-sunken)\"/>"
    "</linearGradient>"
    "</defs>"
    "<rect width=\"400\" height=\"200\" fill=\"url(#en-bg)\"/>"
    ;; abstract union jack rays
    "<g opacity=\"0.12\">"
    "<polygon points=\"200,100 0,0 40,0\" fill=\"#3b5bdb\"/>"
    "<polygon points=\"200,100 400,0 360,0\" fill=\"#3b5bdb\"/>"
    "<polygon points=\"200,100 0,200 40,200\" fill=\"#3b5bdb\"/>"
    "<polygon points=\"200,100 400,200 360,200\" fill=\"#3b5bdb\"/>"
    "</g>"
    "<g opacity=\"0.1\">"
    "<polygon points=\"200,100 0,30 0,60\" fill=\"#e03131\"/>"
    "<polygon points=\"200,100 400,30 400,60\" fill=\"#e03131\"/>"
    "<polygon points=\"200,100 0,170 0,140\" fill=\"#e03131\"/>"
    "<polygon points=\"200,100 400,170 400,140\" fill=\"#e03131\"/>"
    "</g>"
    ;; central cross (abstract)
    "<rect x=\"185\" y=\"0\" width=\"30\" height=\"200\" fill=\"var(--color-primary)\" opacity=\"0.08\"/>"
    "<rect x=\"0\" y=\"85\" width=\"400\" height=\"30\" fill=\"var(--color-primary)\" opacity=\"0.08\"/>"
    "<rect x=\"192\" y=\"0\" width=\"16\" height=\"200\" fill=\"var(--color-primary)\" opacity=\"0.12\"/>"
    "<rect x=\"0\" y=\"92\" width=\"400\" height=\"16\" fill=\"var(--color-primary)\" opacity=\"0.12\"/>"
    ;; Big Ben / clock tower (geometric, centered)
    "<g transform=\"translate(200 105)\">"
    ;; tower body
    "<rect x=\"-16\" y=\"-30\" width=\"32\" height=\"80\" fill=\"var(--color-primary)\" opacity=\"0.08\"/>"
    "<rect x=\"-16\" y=\"-30\" width=\"32\" height=\"80\" fill=\"none\" stroke=\"var(--color-primary)\" stroke-width=\"2.5\"/>"
    ;; clock face
    "<circle cx=\"0\" cy=\"-12\" r=\"12\" fill=\"var(--color-surface)\" stroke=\"var(--color-primary)\" stroke-width=\"2\"/>"
    "<circle cx=\"0\" cy=\"-12\" r=\"12\" fill=\"var(--color-primary)\" opacity=\"0.06\"/>"
    ;; clock hands
    "<line x1=\"0\" y1=\"-12\" x2=\"0\" y2=\"-20\" stroke=\"var(--color-primary)\" stroke-width=\"1.5\" stroke-linecap=\"round\"/>"
    "<line x1=\"0\" y1=\"-12\" x2=\"6\" y2=\"-12\" stroke=\"var(--color-primary)\" stroke-width=\"1.5\" stroke-linecap=\"round\"/>"
    "<circle cx=\"0\" cy=\"-12\" r=\"1.5\" fill=\"var(--color-primary)\"/>"
    ;; clock hour markers
    "<circle cx=\"0\" cy=\"-22\" r=\"0.8\" fill=\"var(--color-primary)\"/>"
    "<circle cx=\"0\" cy=\"-2\" r=\"0.8\" fill=\"var(--color-primary)\"/>"
    "<circle cx=\"-10\" cy=\"-12\" r=\"0.8\" fill=\"var(--color-primary)\"/>"
    "<circle cx=\"10\" cy=\"-12\" r=\"0.8\" fill=\"var(--color-primary)\"/>"
    ;; spire
    "<polygon points=\"-16,-30 0,-52 16,-30\" fill=\"none\" stroke=\"var(--color-primary)\" stroke-width=\"2.5\" stroke-linejoin=\"round\"/>"
    "<polygon points=\"-16,-30 0,-52 16,-30\" fill=\"var(--color-primary)\" opacity=\"0.1\"/>"
    "<line x1=\"0\" y1=\"-52\" x2=\"0\" y2=\"-62\" stroke=\"var(--color-primary)\" stroke-width=\"2\"/>"
    ;; tower details
    "<line x1=\"-16\" y1=\"10\" x2=\"16\" y2=\"10\" stroke=\"var(--color-primary)\" stroke-width=\"1\" opacity=\"0.4\"/>"
    "<line x1=\"-16\" y1=\"30\" x2=\"16\" y2=\"30\" stroke=\"var(--color-primary)\" stroke-width=\"1\" opacity=\"0.4\"/>"
    "<rect x=\"-6\" y1=\"38\" width=\"12\" height=\"12\" fill=\"none\" stroke=\"var(--color-primary)\" stroke-width=\"1.5\" opacity=\"0.5\"/>"
    "</g>"
    ;; floating particles
    "<circle cx=\"70\" cy=\"50\" r=\"1.5\" fill=\"var(--color-primary)\" opacity=\"0.3\"/>"
    "<circle cx=\"330\" cy=\"40\" r=\"1.5\" fill=\"var(--color-primary)\" opacity=\"0.3\"/>"
    "<circle cx=\"90\" cy=\"150\" r=\"1\" fill=\"var(--color-primary)\" opacity=\"0.25\"/>"
    "<circle cx=\"310\" cy=\"160\" r=\"1\" fill=\"var(--color-primary)\" opacity=\"0.25\"/>"
    "</svg>")

   "German"
   (str
    "<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 400 200\" preserveAspectRatio=\"xMidYMid slice\">"
    "<defs>"
    "<linearGradient id=\"de-bg\" x1=\"0\" y1=\"0\" x2=\"0\" y2=\"1\">"
    "<stop offset=\"0\" stop-color=\"var(--color-surface-sunken)\"/>"
    "<stop offset=\"1\" stop-color=\"var(--color-primary-soft)\"/>"
    "</linearGradient>"
    "</defs>"
    "<rect width=\"400\" height=\"200\" fill=\"url(#de-bg)\"/>"
    ;; horizontal tricolor bands (abstract, wavy)
    "<path d=\"M0,0 L400,0 L400,55 Q300,70 200,55 T0,55 Z\" fill=\"var(--color-text)\" opacity=\"0.08\"/>"
    "<path d=\"M0,55 Q100,70 200,55 T400,55 L400,120 Q300,135 200,120 T0,120 Z\" fill=\"#e03131\" opacity=\"0.15\"/>"
    "<path d=\"M0,120 Q100,135 200,120 T400,120 L400,200 L0,200 Z\" fill=\"#f08c00\" opacity=\"0.15\"/>"
    ;; band separators
    "<path d=\"M0,55 Q100,70 200,55 T400,55\" fill=\"none\" stroke=\"var(--color-primary)\" stroke-width=\"1\" opacity=\"0.2\"/>"
    "<path d=\"M0,120 Q100,135 200,120 T400,120\" fill=\"none\" stroke=\"var(--color-primary)\" stroke-width=\"1\" opacity=\"0.2\"/>"
    ;; Brandenburger Tor (geometric, centered)
    "<g transform=\"translate(200 105)\">"
    ;; base platform
    "<rect x=\"-55\" y=\"38\" width=\"110\" height=\"8\" fill=\"var(--color-primary)\" opacity=\"0.1\"/>"
    "<line x1=\"-55\" y1=\"38\" x2=\"55\" y2=\"38\" stroke=\"var(--color-primary)\" stroke-width=\"2\"/>"
    ;; columns (6 columns)
    "<g stroke=\"var(--color-primary)\" stroke-width=\"2\" fill=\"var(--color-primary)\" fill-opacity=\"0.06\">"
    "<rect x=\"-48\" y=\"-22\" width=\"10\" height=\"60\"/>"
    "<rect x=\"-30\" y=\"-22\" width=\"10\" height=\"60\"/>"
    "<rect x=\"-12\" y=\"-22\" width=\"10\" height=\"60\"/>"
    "<rect x=\"2\" y=\"-22\" width=\"10\" height=\"60\"/>"
    "<rect x=\"20\" y=\"-22\" width=\"10\" height=\"60\"/>"
    "<rect x=\"38\" y=\"-22\" width=\"10\" height=\"60\"/>"
    "</g>"
    ;; entablature (top beam)
    "<rect x=\"-55\" y=\"-32\" width=\"110\" height=\"10\" fill=\"var(--color-primary)\" opacity=\"0.1\"/>"
    "<rect x=\"-55\" y=\"-32\" width=\"110\" height=\"10\" fill=\"none\" stroke=\"var(--color-primary)\" stroke-width=\"2\"/>"
    ;; quadriga (chariot silhouette on top)
    "<g fill=\"var(--color-primary)\" opacity=\"0.35\">"
    ;; chariot base
    "<rect x=\"-18\" y=\"-42\" width=\"36\" height=\"6\" rx=\"1\"/>"
    ;; horses (simplified geometric shapes)
    "<polygon points=\"-14,-42 -10,-52 -6,-52 -8,-42\"/>"
    "<polygon points=\"-4,-42 0,-52 4,-52 2,-42\"/>"
    "<polygon points=\"6,-42 10,-52 14,-52 12,-42\"/>"
    ;; chariot figure
    "<circle cx=\"0\" cy=\"-50\" r=\"3\"/>"
    "<polygon points=\"-3,-47 3,-47 2,-42 -2,-42\"/>"
    ;; wings/angel
    "<polygon points=\"0,-56 -8,-62 -4,-54\"/>"
    "<polygon points=\"0,-56 8,-62 4,-54\"/>"
    "</g>"
    ;; column capitals
    "<g fill=\"var(--color-primary)\" opacity=\"0.2\">"
    "<rect x=\"-50\" y=\"-26\" width=\"14\" height=\"4\"/>"
    "<rect x=\"-32\" y=\"-26\" width=\"14\" height=\"4\"/>"
    "<rect x=\"-14\" y=\"-26\" width=\"14\" height=\"4\"/>"
    "<rect x=\"0\" y=\"-26\" width=\"14\" height=\"4\"/>"
    "<rect x=\"18\" y=\"-26\" width=\"14\" height=\"4\"/>"
    "<rect x=\"36\" y=\"-26\" width=\"14\" height=\"4\"/>"
    "</g>"
    "</g>"
    ;; decorative elements
    "<circle cx=\"60\" cy=\"30\" r=\"1.5\" fill=\"var(--color-primary)\" opacity=\"0.25\"/>"
    "<circle cx=\"340\" cy=\"35\" r=\"1.5\" fill=\"var(--color-primary)\" opacity=\"0.25\"/>"
    "<circle cx=\"50\" cy=\"170\" r=\"1\" fill=\"var(--color-primary)\" opacity=\"0.2\"/>"
    "<circle cx=\"350\" cy=\"165\" r=\"1\" fill=\"var(--color-primary)\" opacity=\"0.2\"/>"
    "</svg>")

   "Vietnamese"
   (str
    "<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 400 200\" preserveAspectRatio=\"xMidYMid slice\">"
    "<defs>"
    "<linearGradient id=\"vi-bg\" x1=\"0\" y1=\"0\" x2=\"1\" y2=\"1\">"
    "<stop offset=\"0\" stop-color=\"var(--color-primary-soft)\"/>"
    "<stop offset=\"1\" stop-color=\"var(--color-surface-sunken)\"/>"
    "</linearGradient>"
    "<radialGradient id=\"vi-glow\" cx=\"0.5\" cy=\"0.5\" r=\"0.5\">"
    "<stop offset=\"0\" stop-color=\"#f08c00\" stop-opacity=\"0.2\"/>"
    "<stop offset=\"1\" stop-color=\"#f08c00\" stop-opacity=\"0\"/>"
    "</radialGradient>"
    "</defs>"
    "<rect width=\"400\" height=\"200\" fill=\"url(#vi-bg)\"/>"
    ;; red field (abstract waves)
    "<path d=\"M0,0 L400,0 L400,200 L0,200 Z\" fill=\"#e03131\" opacity=\"0.08\"/>"
    "<path d=\"M0,60 Q100,40 200,60 T400,60 L400,0 L0,0 Z\" fill=\"#e03131\" opacity=\"0.06\"/>"
    "<path d=\"M0,140 Q100,160 200,140 T400,140 L400,200 L0,200 Z\" fill=\"#e03131\" opacity=\"0.06\"/>"
    ;; central glow behind star
    "<circle cx=\"200\" cy=\"100\" r=\"70\" fill=\"url(#vi-glow)\"/>"
    ;; golden star (large, centered)
    "<g transform=\"translate(200 100)\">"
    "<polygon points=\"0,-42 10.6,-13.1 41.4,-13.1 16.2,5.4 26.2,35.4 0,17 -26.2,35.4 -16.2,5.4 -41.4,-13.1 -10.6,-13.1\" "
    "fill=\"#f08c00\" opacity=\"0.85\"/>"
    "<polygon points=\"0,-42 10.6,-13.1 41.4,-13.1 16.2,5.4 26.2,35.4 0,17 -26.2,35.4 -16.2,5.4 -41.4,-13.1 -10.6,-13.1\" "
    "fill=\"none\" stroke=\"#f08c00\" stroke-width=\"1.5\" stroke-linejoin=\"round\"/>"
    ;; inner star highlight
    "<polygon points=\"0,-28 7,-8.7 27.6,-8.7 10.8,3.6 17.4,23.6 0,11.3 -17.4,23.6 -10.8,3.6 -27.6,-8.7 -7,-8.7\" "
    "fill=\"#ffd43b\" opacity=\"0.4\"/>"
    "</g>"
    ;; radiating lines from star
    "<g stroke=\"#f08c00\" stroke-width=\"1\" opacity=\"0.15\">"
    "<line x1=\"200\" y1=\"40\" x2=\"200\" y2=\"15\"/>"
    "<line x1=\"200\" y1=\"160\" x2=\"200\" y2=\"185\"/>"
    "<line x1=\"140\" y1=\"100\" x2=\"115\" y2=\"100\"/>"
    "<line x1=\"260\" y1=\"100\" x2=\"285\" y2=\"100\"/>"
    "<line x1=\"158\" y1=\"58\" x2=\"140\" y2=\"40\"/>"
    "<line x1=\"242\" y1=\"58\" x2=\"260\" y2=\"40\"/>"
    "<line x1=\"158\" y1=\"142\" x2=\"140\" y2=\"160\"/>"
    "<line x1=\"242\" y1=\"142\" x2=\"260\" y2=\"160\"/>"
    "</g>"
    ;; lotus petals (geometric, bottom corners - Vietnamese cultural motif)
    "<g fill=\"var(--color-primary)\" opacity=\"0.1\">"
    "<path d=\"M30,200 Q30,170 50,155 Q70,170 70,200 Z\"/>"
    "<path d=\"M50,200 Q55,165 75,150 Q90,170 85,200 Z\"/>"
    "<path d=\"M330,200 Q330,170 350,155 Q370,170 370,200 Z\"/>"
    "<path d=\"M315,200 Q315,165 335,150 Q355,170 350,200 Z\"/>"
    "</g>"
    "<g fill=\"none\" stroke=\"var(--color-primary)\" stroke-width=\"1.5\" opacity=\"0.2\">"
    "<path d=\"M30,200 Q30,170 50,155 Q70,170 70,200\"/>"
    "<path d=\"M50,200 Q55,165 75,150 Q90,170 85,200\"/>"
    "<path d=\"M330,200 Q330,170 350,155 Q370,170 370,200\"/>"
    "<path d=\"M315,200 Q315,165 335,150 Q355,170 350,200\"/>"
    "</g>"
    ;; small decorative stars/dots
    "<circle cx=\"80\" cy=\"40\" r=\"1.5\" fill=\"#f08c00\" opacity=\"0.35\"/>"
    "<circle cx=\"320\" cy=\"45\" r=\"1.5\" fill=\"#f08c00\" opacity=\"0.35\"/>"
    "<circle cx=\"100\" cy=\"165\" r=\"1\" fill=\"#f08c00\" opacity=\"0.25\"/>"
    "<circle cx=\"300\" cy=\"160\" r=\"1\" fill=\"#f08c00\" opacity=\"0.25\"/>"
    "</svg>")

   ;; Fallback for unknown entries
   "default"
   (str
    "<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 400 200\" preserveAspectRatio=\"xMidYMid slice\">"
    "<defs>"
    "<linearGradient id=\"def-bg\" x1=\"0\" y1=\"0\" x2=\"1\" y2=\"1\">"
    "<stop offset=\"0\" stop-color=\"var(--color-primary-soft)\"/>"
    "<stop offset=\"1\" stop-color=\"var(--color-surface-sunken)\"/>"
    "</linearGradient>"
    "</defs>"
    "<rect width=\"400\" height=\"200\" fill=\"url(#def-bg)\"/>"
    "<circle cx=\"200\" cy=\"100\" r=\"40\" fill=\"none\" stroke=\"var(--color-primary)\" stroke-width=\"2\" opacity=\"0.3\"/>"
    "<circle cx=\"200\" cy=\"100\" r=\"25\" fill=\"var(--color-primary)\" opacity=\"0.1\"/>"
    "<circle cx=\"200\" cy=\"100\" r=\"8\" fill=\"var(--color-primary)\" opacity=\"0.4\"/>"
    "</svg>")})

(defn svg
  "Returns hiccup for an inline SVG illustration by name."
  ([name] (svg name nil))
  ([name class-name]
   [:span {:class class-name
           :aria-hidden "true"
           :dangerouslySetInnerHTML (r/unsafe-html (get illustrations name (get illustrations "default")))}]))
