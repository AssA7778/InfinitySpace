#!/usr/bin/env bash
# Run with Inkscape and ImageMagick. Render the artwork, never edit an installed icon.
set -euo pipefail
cd "$(dirname "$0")"
res=../app/src/main/res
mkdir -p "$res/drawable-xxxhdpi"
tmp=$(mktemp -d)
# Adaptive layers are 108dp square. Keep the disk inside the 66dp safe zone.
sed -e 's@<rect .*orbitbg).*@<g transform="translate(18 18) scale(.64)">@' -e 's@</svg>@</g></svg>@' black-hole.svg > "$tmp/fg.svg"
sed '/<g filter=/,$d' black-hole.svg > "$tmp/bg.svg"
echo '</svg>' >> "$tmp/bg.svg"
inkscape "$tmp/fg.svg" -w 432 -o "$res/drawable-xxxhdpi/ic_launcher_foreground.png"
inkscape "$tmp/bg.svg" -w 432 -o "$res/drawable-xxxhdpi/ic_launcher_background.png"
for shape in ic_launcher ic_launcher_round; do
    radius=24
    if [[ "$shape" == ic_launcher_round ]]; then radius=50; fi
    sed "s/rx=\"0\"/rx=\"$radius\"/" black-hole.svg > "$tmp/icon.svg"
    inkscape "$tmp/icon.svg" -w 768 -o "$tmp/icon.png"
    for pair in mdpi:48 hdpi:72 xhdpi:96 xxhdpi:144 xxxhdpi:192; do
        convert "$tmp/icon.png" -resize "${pair#*:}" -define webp:lossless=true "$res/mipmap-${pair%:*}/$shape.webp"
    done
done
