#!/usr/bin/env python3
# This file is part of PrimmGram (GPL v2 or later).
# Generates PrimmGram's original interface icons as Android vector drawables in
# TMessagesProj/src/main/res/drawable-anydpi/. A drawable-anydpi resource takes precedence over
# the same name in drawable/ and in the density folders, so Telegram's own files stay untouched.
# Style: 24-unit grid, 1.8-unit round strokes, soft corners (the outline family of the tab glyphs).
# Usage: python3 tools/primm_icons.py [--preview out.html]
import math, os, sys

S = 1.8  # stroke width in grid units

def circle(cx, cy, r):
    return f"M{cx - r:g},{cy:g} a{r:g},{r:g} 0 1,0 {2 * r:g},0 a{r:g},{r:g} 0 1,0 {-2 * r:g},0 Z"

def rrect(l, t, r, b, rad):
    return (f"M{l + rad:g},{t:g} H{r - rad:g} A{rad:g},{rad:g} 0 0 1 {r:g},{t + rad:g} V{b - rad:g} "
            f"A{rad:g},{rad:g} 0 0 1 {r - rad:g},{b:g} H{l + rad:g} A{rad:g},{rad:g} 0 0 1 {l:g},{b - rad:g} "
            f"V{t + rad:g} A{rad:g},{rad:g} 0 0 1 {l + rad:g},{t:g} Z")

def star(cx, cy, ro, ri, points=5):
    pts = []
    for i in range(points * 2):
        a = math.pi * i / points
        r = ro if i % 2 == 0 else ri
        pts.append((cx + r * math.sin(a), cy - r * math.cos(a)))
    return "M" + " L".join(f"{x:.2f},{y:.2f}" for x, y in pts) + " Z"

BUBBLE = ("M10,4.5 H14 C17.9,4.5 20,6.6 20,10.5 V11 C20,14.9 17.9,17 14,17 H10 L6,19.6 "
          "C5.4,20 4.8,19.6 5,18.9 L5.6,16.2 C4.5,15 4,13.2 4,11 V10.5 C4,6.6 6.1,4.5 10,4.5 Z")

# name -> (stroke path, filled path, size dp)
I = {}
def icon(name, stroke="", fill="", size=24):
    I[name] = (stroke, fill, size)

# Settings list
icon("settings_account", circle(12, 12, 8.6) + circle(12, 10, 2.9) +
     "M7.4,18.3 C8.6,16.4 10.1,15.5 12,15.5 C13.9,15.5 15.4,16.4 16.6,18.3")
icon("settings_chat", BUBBLE + "M8.5,10.8 H15.5")
icon("settings_privacy", rrect(5, 10.5, 19, 20.5, 3.5) + "M8.5,10.5 V8 A3.5,3.5 0 0 1 15.5,8 V10.5",
     circle(12, 15.5, 1.3))
icon("settings_sounds", "M6.2,16.5 V11 A5.8,5.8 0 0 1 17.8,11 V16.5 L19.3,18 H4.7 Z M10.2,20.6 H13.8")
icon("settings_data", circle(12, 12, 8.6) + "M12,3.4 V12 H20.6")
icon("settings_power", rrect(3.5, 7, 18, 17, 3) + "M20.6,10.5 V13.5",
     "M11.6,8.6 L8.4,12.6 H10.9 L10.2,15.4 L13.4,11.4 H10.9 Z")
icon("settings_folders", "M3.6,7.6 A2.1,2.1 0 0 1 5.7,5.5 H9.4 L11.6,7.7 H18.3 A2.1,2.1 0 0 1 20.4,9.8 "
     "V16.4 A2.1,2.1 0 0 1 18.3,18.5 H5.7 A2.1,2.1 0 0 1 3.6,16.4 Z")
icon("settings_devices", rrect(6.5, 3.5, 17.5, 20.5, 3) + "M10.5,17.2 H13.5")
icon("settings_language", circle(12, 12, 8.6) +
     "M12,3.4 C9.6,5.8 8.6,8.7 8.6,12 C8.6,15.3 9.6,18.2 12,20.6 C14.4,18.2 15.4,15.3 15.4,12 "
     "C15.4,8.7 14.4,5.8 12,3.4 Z M3.6,12 H20.4")
icon("settings_premium", "M12,3.2 C12.7,8.4 15.6,11.3 20.8,12 C15.6,12.7 12.7,15.6 12,20.8 "
     "C11.3,15.6 8.4,12.7 3.2,12 C8.4,11.3 11.3,8.4 12,3.2 Z")
icon("settings_stars", star(12, 12.6, 8.8, 4.1))
icon("settings_ask", BUBBLE + "M10.2,9.2 A1.9,1.9 0 1 1 12.9,10.9 C12.3,11.2 12,11.6 12,12.2", circle(12, 14.6, 1))
icon("settings_faq", "M12,6.6 C10,5.1 7,4.6 3.6,5 V18.4 C7,18 10,18.5 12,20 C14,18.5 17,18 20.4,18.4 V5 "
     "C17,4.6 14,5.1 12,6.6 Z M12,6.6 V20")
icon("settings_policy", "M12,3.5 L19,6.2 V11.4 C19,15.7 16.2,18.9 12,20.5 C7.8,18.9 5,15.7 5,11.4 V6.2 Z "
     "M9,12 L11.2,14.2 L15.2,10")
icon("settings_features", "M9.2,17.2 H14.8 M10.2,20.3 H13.8 M12,3.6 A5.9,5.9 0 0 0 8.6,14.3 V17.2 "
     "H15.4 V14.3 A5.9,5.9 0 0 0 12,3.6 Z")
icon("settings_calls", "M6.2,4.2 C7.1,3.9 7.9,4.4 8.3,5.2 L9.4,7.8 C9.7,8.6 9.5,9.5 8.8,10 L7.9,10.7 "
     "C8.8,12.7 10.6,14.5 12.6,15.4 L13.3,14.5 C13.8,13.8 14.7,13.6 15.5,13.9 L18.1,15 "
     "C18.9,15.4 19.4,16.2 19.1,17.1 L18.7,18.5 C18.3,19.6 17.3,20.3 16.1,20.1 "
     "C9.6,19.2 4.1,13.7 3.2,7.2 C3,6 3.7,5 4.8,4.6 Z")
icon("settings_group", circle(9, 9, 2.9) + "M3.6,18.6 C4.4,16.2 6.4,14.8 9,14.8 C11.6,14.8 13.6,16.2 14.4,18.6 "
     "M15.4,6.4 A2.7,2.7 0 1 1 15.6,11.6 M16.6,14.9 C18.4,15.3 19.8,16.6 20.4,18.6")
icon("settings_channel", "M4.5,9.6 H8 L15.5,5 V19 L8,14.4 H4.5 Z M8,14.4 L9.4,19.5 M18.5,9.5 "
     "C19.3,10.2 19.7,11 19.7,12 C19.7,13 19.3,13.8 18.5,14.5")
icon("settings_invite", circle(10, 8.8, 3) + "M4,18.6 C4.8,16.2 7,14.8 10,14.8 C11.4,14.8 12.6,15.1 13.6,15.7 "
     "M18,13 V19 M15,16 H21")
icon("settings_gift", rrect(4, 8, 20, 12, 1.8) + "M5.5,12 V18.4 A2.1,2.1 0 0 0 7.6,20.5 H16.4 "
     "A2.1,2.1 0 0 0 18.5,18.4 V12 M12,8 V20.5 M12,8 C10.6,5.2 7.6,4.6 7.6,6.6 C7.6,7.6 9,8 12,8 Z "
     "M12,8 C13.4,5.2 16.4,4.6 16.4,6.6 C16.4,7.6 15,8 12,8 Z")
icon("settings_business", rrect(3.6, 7.5, 20.4, 19.5, 3) + "M9,7.5 V6 A1.6,1.6 0 0 1 10.6,4.4 H13.4 "
     "A1.6,1.6 0 0 1 15,6 V7.5 M3.6,12.6 H20.4 M12,11.4 V13.8")

# Action bar
icon("outline_header_search", circle(10.6, 10.6, 6.4) + "M15.4,15.4 L19.8,19.8")
icon("ic_ab_other", "", circle(12, 5.6, 1.9) + circle(12, 12, 1.9) + circle(12, 18.4, 1.9))

# Composer
ATTACH = rrect(4.5, 4.5, 19.5, 19.5, 6) + "M12,8.6 V15.4 M8.6,12 H15.4"
icon("msg_input_attach2", ATTACH)
icon("input_attach", ATTACH, size=28)
icon("input_mic", "M12,3.6 A3,3 0 0 1 15,6.6 V11.4 A3,3 0 0 1 9,11.4 V6.6 A3,3 0 0 1 12,3.6 Z "
     "M6.2,11.2 A5.8,5.8 0 0 0 17.8,11.2 M12,17 V20.4", size=28)
icon("send_plane_24", "", "M5.4,4.4 C4.6,4 3.8,4.8 4.1,5.6 L6.5,12 L4.1,18.4 C3.8,19.2 4.6,20 5.4,19.6 "
     "L20,12.9 C20.8,12.5 20.8,11.5 20,11.1 Z")

# Message menu
icon("menu_reply", "M9.5,6.5 L4.6,11.4 L9.5,16.3 M4.6,11.4 H13.8 A5.6,5.6 0 0 1 19.4,17 V18.6")
icon("msg_forward", "M14.5,6.5 L19.4,11.4 L14.5,16.3 M19.4,11.4 H10.2 A5.6,5.6 0 0 0 4.6,17 V18.6")
icon("msg_copy", rrect(8.6, 8.6, 19.8, 19.8, 3) + "M15.4,5.8 A2.4,2.4 0 0 0 13,4.2 H6.6 A2.4,2.4 0 0 0 4.2,6.6 "
     "V13 A2.4,2.4 0 0 0 5.8,15.4")
icon("msg_delete", "M4.4,6.9 H19.6 M9.4,6.9 V5.6 A1.6,1.6 0 0 1 11,4 H13 A1.6,1.6 0 0 1 14.6,5.6 V6.9 "
     "M6.4,6.9 L7.3,18.2 A2.1,2.1 0 0 0 9.4,20.1 H14.6 A2.1,2.1 0 0 0 16.7,18.2 L17.6,6.9 "
     "M10.3,10.6 V16.3 M13.7,10.6 V16.3")
icon("msg_edit", "M14.6,5.4 A2,2 0 0 1 17.4,5.4 L18.6,6.6 A2,2 0 0 1 18.6,9.4 L9.2,18.8 L4.6,19.4 "
     "L5.2,14.8 Z M13,7 L17,11")
icon("msg_pin", "M8.6,3.8 H15.4 M9.8,3.8 V9 L6.8,13.2 H17.2 L14.2,9 V3.8 M12,13.2 V20.4")
icon("msg_unpin", "M8.6,3.8 H15.4 M9.8,3.8 V9 L6.8,13.2 H17.2 L14.2,9 V3.8 M12,13.2 V20.4 M4.4,4.4 L19.6,19.6")
icon("msg_select", circle(12, 12, 8.6) + "M8.3,12.2 L10.8,14.7 L15.8,9.6")
icon("msg_info", circle(12, 12, 8.6) + "M12,11.2 V16.4", circle(12, 7.9, 1.15))
icon("msg_shareout", "M12,14 V4.2 M8.2,7.8 L12,4 L15.8,7.8 M8.6,10.2 H7 A2.5,2.5 0 0 0 4.5,12.7 V17.9 "
     "A2.5,2.5 0 0 0 7,20.4 H17 A2.5,2.5 0 0 0 19.5,17.9 V12.7 A2.5,2.5 0 0 0 17,10.2 H15.4")
icon("msg_link", "M10.3,13.7 L13.7,10.3 M9.4,11.1 L7.4,13.1 A3.3,3.3 0 0 0 12,17.8 L13.9,15.8 "
     "M14.6,12.9 L16.6,10.9 A3.3,3.3 0 0 0 12,6.2 L10.1,8.2")
icon("msg_download", "M12,4 V15 M7.6,10.6 L12,15 L16.4,10.6 M5,19.6 H19")
icon("msg_translate", "M4,6.2 H13 M8.5,4 V6.2 M11.2,6.2 C10.6,9.8 8.4,12.6 4.6,14.2 M6.6,9.2 "
     "C7.8,11.3 9.6,12.9 11.8,13.9 M12.6,20.2 L16.2,11.2 L19.8,20.2 M13.9,17.2 H18.5")
icon("msg_retry", "M19.4,12 A7.4,7.4 0 1 1 17.2,6.8 M19.4,4.2 V8.8 H14.8")
icon("msg_report", "M5.6,20.6 V4.4 M5.6,5 C8,3.6 10.4,3.9 12.4,5.1 C14.4,6.3 16.8,6.6 19,5.3 V13.6 "
     "C16.8,14.9 14.4,14.6 12.4,13.4 C10.4,12.2 8,11.9 5.6,13.3")
icon("msg_saved", "M7.2,3.8 H16.8 A1.6,1.6 0 0 1 18.4,5.4 V20 L12,15.8 L5.6,20 V5.4 A1.6,1.6 0 0 1 7.2,3.8 Z")
icon("msg_viewreplies", BUBBLE + "M8.4,9.6 H15.6 M8.4,12.6 H12.8")
icon("msg_fave", star(12, 12.6, 8.8, 4.1))

def vector(stroke, fill, size):
    pad = (size - 24) / 2
    body = ""
    if stroke:
        body += (f'        <path\n            android:fillColor="#00000000"\n            android:strokeColor="#FFFFFFFF"\n'
                 f'            android:strokeWidth="{S}"\n            android:strokeLineCap="round"\n'
                 f'            android:strokeLineJoin="round"\n            android:pathData="{stroke}" />\n')
    if fill:
        body += f'        <path\n            android:fillColor="#FFFFFFFF"\n            android:pathData="{fill}" />\n'
    return ('<?xml version="1.0" encoding="utf-8"?>\n'
            '<!-- PrimmGram original icon (GPL v2 or later); generated by tools/primm_icons.py. -->\n'
            f'<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
            f'    android:width="{size}dp"\n    android:height="{size}dp"\n'
            f'    android:viewportWidth="{size}"\n    android:viewportHeight="{size}">\n'
            f'    <group android:translateX="{pad:g}" android:translateY="{pad:g}">\n{body}    </group>\n</vector>\n')

def main():
    root = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "TMessagesProj", "src", "main", "res",
                        "drawable-anydpi")
    os.makedirs(root, exist_ok=True)
    for name, (stroke, fill, size) in I.items():
        with open(os.path.join(root, name + ".xml"), "w") as f:
            f.write(vector(stroke, fill, size))
    if "--preview" in sys.argv:
        out = sys.argv[sys.argv.index("--preview") + 1]
        cells = []
        for i, (name, (stroke, fill, size)) in enumerate(I.items()):
            x, y = (i % 10) * 90, (i // 10) * 90
            pad = (size - 24) / 2
            cells.append(f'<g transform="translate({x + 21},{y + 8}) scale(2) translate({pad},{pad})">'
                         f'<path d="{stroke}" fill="none" stroke="#1d1b20" stroke-width="{S}" stroke-linecap="round" '
                         f'stroke-linejoin="round"/><path d="{fill}" fill="#1d1b20"/></g>'
                         f'<text x="{x + 45}" y="{y + 74}" font-size="8" text-anchor="middle" '
                         f'font-family="sans-serif">{name}</text>')
        rows = (len(I) + 9) // 10
        with open(out, "w") as f:
            f.write(f'<html><body style="margin:0;background:#fef7ff"><svg width="900" height="{rows * 90}">'
                    + "".join(cells) + "</svg></body></html>")
    print(len(I), "icons")

main()
