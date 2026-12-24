#!/usr/bin/env bash
# Decides the version for this build, writes it to gradle.properties and prints it.
#   main branch in CI:  <major.minor>.<CI run number>     e.g. 0.1.42
#   anything else:      <major.minor>.0-<git sha>-SNAPSHOT e.g. 0.1.0-3f9c2ab-SNAPSHOT
#   or pass one:        cicd/scripts/artifact-set-version.sh 1.0.0
set -euo pipefail
cd "$(dirname "$0")/../.."

current=$(grep '^version=' gradle.properties | cut -d= -f2)
major_minor=$(echo "$current" | cut -d. -f1-2)

if [[ $# -ge 1 ]]; then
  version="$1"
elif [[ "${GITHUB_REF:-}" == "refs/heads/main" && -n "${GITHUB_RUN_NUMBER:-}" ]]; then
  version="${major_minor}.${GITHUB_RUN_NUMBER}"
else
  version="${major_minor}.0-$(git rev-parse --short HEAD)-SNAPSHOT"
fi

sed -i.bak "s/^version=.*/version=${version}/" gradle.properties && rm -f gradle.properties.bak

# Make it available to later GitHub Actions steps as $VERSION
if [[ -n "${GITHUB_ENV:-}" ]]; then
  echo "VERSION=${version}" >> "$GITHUB_ENV"
fi
echo "$version"
