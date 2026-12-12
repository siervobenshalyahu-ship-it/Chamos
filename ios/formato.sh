#!/usr/bin/env bash
# Hace que xcodegen escriba un .xcodeproj normal (project.pbxproj):
# quita las opciones de formato experimental de todos los .yml del proyecto
set -e
cd "$1"
grep -rn 'projectFileFormat\|projectFormat' --include=*.yml . || true
grep -rl 'projectFileFormat\|projectFormat' --include=*.yml . | while read -r f; do
  grep -v 'projectFileFormat\|projectFormat' "$f" > "$f.tmp" && mv "$f.tmp" "$f"
done || true
