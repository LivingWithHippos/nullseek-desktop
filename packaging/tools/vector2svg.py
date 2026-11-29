#!/usr/bin/env python3
"""Convert a simple Android VectorDrawable (paths only) to SVG.

Usage: vector2svg.py logo.xml > nullseek.svg
"""
import sys
import xml.etree.ElementTree as ET

A = "{http://schemas.android.com/apk/res/android}"


def color(value):
    if not value or value.startswith("#00") and len(value) == 9:
        return "none"
    if len(value) == 9:  # #AARRGGBB -> #RRGGBB (alpha only used for transparency here)
        return "#" + value[3:]
    return value


def main(path):
    root = ET.parse(path).getroot()
    w, h = root.get(A + "viewportWidth"), root.get(A + "viewportHeight")
    out = [f'<svg xmlns="http://www.w3.org/2000/svg" width="512" height="512" viewBox="0 0 {w} {h}">']
    for p in root.iter("path"):
        attrs = {
            "d": p.get(A + "pathData"),
            "fill": color(p.get(A + "fillColor")),
            "stroke": color(p.get(A + "strokeColor")),
        }
        if attrs["stroke"] != "none" and p.get(A + "strokeWidth"):
            attrs["stroke-width"] = p.get(A + "strokeWidth")
        if p.get(A + "strokeLineJoin"):
            attrs["stroke-linejoin"] = p.get(A + "strokeLineJoin")
        if p.get(A + "strokeLineCap"):
            attrs["stroke-linecap"] = p.get(A + "strokeLineCap")
        out.append("  <path " + " ".join(f'{k}="{v}"' for k, v in attrs.items()) + "/>")
    out.append("</svg>")
    print("\n".join(out))


if __name__ == "__main__":
    main(sys.argv[1])
