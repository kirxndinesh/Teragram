#!/bin/sh
# Renders the brand SVGs (Illustrator exports with embedded art, filters and clip paths) to 2048 px
# masters with macOS's own WebKit renderer, which draws them exactly. Its previews have no
# transparency, so each is drawn twice, on white and on black; `./gradlew :app-desktop:icons`
# recovers the transparency from the pair and makes every icon. Run on a Mac after changing an SVG.
set -e
cd "$(dirname "$0")"
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
rm -f masters/*.png
mkdir -p masters
cp Icon.svg "$tmp/app-icon.svg"
# The art without its orange tile, for Android's adaptive icon (the tile is drawn as its background).
sed -E 's#<rect class="st5"[^>]*/>##' Icon.svg > "$tmp/app-icon-art.svg"
# The art without the tile and its shadows: one solid shape, for Android's themed (monochrome) icon.
sed -E 's#<rect class="st5"[^>]*/>##; s#filter: url\(\#drop-shadow-[12]\);##' Icon.svg > "$tmp/app-icon-mark.svg"
for f in app-icon app-icon-art app-icon-mark; do
  grep -q 'viewBox="0 0 2641.54 2641.54"' "$tmp/$f.svg" || { echo "$f: unexpected viewBox"; exit 1; }
  mkdir -p "$tmp/w" "$tmp/b"
  cp "$tmp/$f.svg" "$tmp/w/$f.svg"
  sed -E 's#</defs>#</defs><rect x="-5000" y="-5000" width="20000" height="20000" fill="\#000"/>#' "$tmp/$f.svg" > "$tmp/b/$f.svg"
  grep -q 'fill="#000"/>' "$tmp/b/$f.svg" || sed -E 's#(<svg[^>]*>)#\1<rect x="-5000" y="-5000" width="20000" height="20000" fill="\#000"/>#' "$tmp/$f.svg" > "$tmp/b/$f.svg"
  qlmanage -t -s 2048 -o "$tmp/w" "$tmp/w/$f.svg" >/dev/null
  qlmanage -t -s 2048 -o "$tmp/b" "$tmp/b/$f.svg" >/dev/null
  mv "$tmp/w/$f.svg.png" "masters/$f.on-white.png"
  mv "$tmp/b/$f.svg.png" "masters/$f.on-black.png"
done
echo "Masters written to $(pwd)/masters"
