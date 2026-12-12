#!/usr/bin/env bash
# Uso: marca.sh <carpeta-element-x-ios> <bundle-id>
set -euo pipefail
D="$1"; ID="$2"
cd "$D"
grep -rl "io.element.elementx" --include=project.yml --include=*.xcconfig --include=*.plist . 2>/dev/null | xargs -r sed -i '' "s/io\.element\.elementx/$ID/g" || true
grep -rl "Element X" --include=*.xcconfig --include=project.yml . 2>/dev/null | xargs -r sed -i '' 's/Element X/Chamos/g' || true
ICON="$(find . -path '*AppIcon.appiconset' -type d | head -1)"
if [ -n "$ICON" ]; then
  find "${ICON:?}" -maxdepth 1 -name '*.png' -delete
  sips -z 1024 1024 "$GITHUB_WORKSPACE/assets/chamos_icon.png" --out "$ICON/icon-1024.png" >/dev/null
  printf '%s' '{"images":[{"filename":"icon-1024.png","idiom":"universal","platform":"ios","size":"1024x1024"}],"info":{"author":"xcode","version":1}}' > "$ICON/Contents.json"
fi
