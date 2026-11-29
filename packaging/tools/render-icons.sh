#!/usr/bin/env bash
# Regenerates packaging/assets/icons from the app logo. Needs python3 and rsvg-convert.
# Only needed when the logo changes: the generated files are committed.
set -euo pipefail
here="$(cd "$(dirname "$0")/.." && pwd)"
root="$(cd "$here/.." && pwd)"
icons="$here/assets/icons"
python3 "$here/tools/vector2svg.py" "$root/core/src/commonMain/composeResources/drawable/logo.xml" > "$icons/nullseek.svg"
for size in 16 32 48 64 128 256 512; do
    rsvg-convert -w "$size" -h "$size" "$icons/nullseek.svg" -o "$icons/nullseek-$size.png"
done
echo "icons written to $icons"
