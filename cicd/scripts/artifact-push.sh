#!/usr/bin/env bash
# Pushes the image built by artifact-build.sh. On main it also moves the :latest tag.
#   REGISTRY_USER, REGISTRY_TOKEN  registry login (CI uses the GitHub user and GITHUB_TOKEN)
#   IMAGE                          same as artifact-build.sh
set -euo pipefail
cd "$(dirname "$0")/../.."

IMAGE="${IMAGE:-ghcr.io/jmodadug/svc-account-service}"
VERSION=$(grep '^version=' gradle.properties | cut -d= -f2)
REGISTRY="${IMAGE%%/*}"
: "${REGISTRY_USER:?Set REGISTRY_USER}" "${REGISTRY_TOKEN:?Set REGISTRY_TOKEN}"

echo "$REGISTRY_TOKEN" | docker login "$REGISTRY" -u "$REGISTRY_USER" --password-stdin
docker push "${IMAGE}:${VERSION}"

if [[ "${GITHUB_REF:-}" == "refs/heads/main" ]]; then
  docker tag "${IMAGE}:${VERSION}" "${IMAGE}:latest"
  docker push "${IMAGE}:latest"
fi
echo "Pushed ${IMAGE}:${VERSION}"
