#!/usr/bin/env bash
# Hace que xcodegen escriba un .xcodeproj normal (project.pbxproj)
set -e
cd "$1"
if grep -q '^options:' project.yml; then
  python3 - <<'P'
import re
s=open('project.yml').read()
s=re.sub(r'^options:\n', 'options:\n  projectFormat: xcodeproj\n', s, count=1, flags=re.M)
open('project.yml','w').write(s)
P
else
  printf '\noptions:\n  projectFormat: xcodeproj\n' >> project.yml
fi
