#!/bin/sh
# Regenerates the iOS AppIcon set from the approved Doodle logo.
#
#   apple/scripts/make-app-icon.sh
#
# Source: assets/branding/patterns-doodle-logo-v1.png (square, opaque RGB).
# The artwork is only resized: no crop, padding, mask or recolouring. iOS
# applies its own corner mask, and derives the dark and tinted appearances.
# Only the native app's AppIcon.appiconset is touched; Android, macOS and the
# Flutter ios/ project are left alone.

set -eu

ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
SRC="$ROOT/assets/branding/patterns-doodle-logo-v1.png"
OUT="$ROOT/apple/Patterns/Resources/Assets.xcassets/AppIcon.appiconset"

w=$(sips -g pixelWidth "$SRC" | awk '/pixelWidth/ {print $2}')
h=$(sips -g pixelHeight "$SRC" | awk '/pixelHeight/ {print $2}')
alpha=$(sips -g hasAlpha "$SRC" | awk '/hasAlpha/ {print $2}')
[ "$w" = "$h" ] || { echo "source is not square (${w}x${h})" >&2; exit 1; }
[ "$alpha" = "no" ] || { echo "source has an alpha channel; the App Store icon must be opaque" >&2; exit 1; }
[ "$w" -ge 1024 ] || { echo "source is smaller than 1024px" >&2; exit 1; }

# filename:pixels, matching Contents.json.
for spec in \
  Icon-App-20x20@1x.png:20 Icon-App-20x20@2x.png:40 Icon-App-20x20@3x.png:60 \
  Icon-App-29x29@1x.png:29 Icon-App-29x29@2x.png:58 Icon-App-29x29@3x.png:87 \
  Icon-App-40x40@1x.png:40 Icon-App-40x40@2x.png:80 Icon-App-40x40@3x.png:120 \
  Icon-App-50x50@1x.png:50 Icon-App-50x50@2x.png:100 \
  Icon-App-57x57@1x.png:57 Icon-App-57x57@2x.png:114 \
  Icon-App-60x60@2x.png:120 Icon-App-60x60@3x.png:180 \
  Icon-App-72x72@1x.png:72 Icon-App-72x72@2x.png:144 \
  Icon-App-76x76@1x.png:76 Icon-App-76x76@2x.png:152 \
  Icon-App-83.5x83.5@2x.png:167 \
  Icon-App-1024x1024@1x.png:1024
do
  name=${spec%%:*}
  px=${spec##*:}
  sips -s format png -z "$px" "$px" "$SRC" --out "$OUT/$name" >/dev/null
  got=$(sips -g pixelWidth -g pixelHeight -g hasAlpha "$OUT/$name" | awk '/pixel|hasAlpha/ {printf "%s ", $2}')
  [ "$got" = "$px $px no " ] || { echo "$name came out as: $got" >&2; exit 1; }
done

echo "AppIcon regenerated from $(basename "$SRC")"
