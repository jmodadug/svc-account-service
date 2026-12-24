#!/usr/bin/env bash
# Builds the runnable jar and the Docker image tagged with the current version.
#   IMAGE  image name (default ghcr.io/jmodadug/svc-account-service)
set -euo pipefail
cd "$(dirname "$0")/../.."

IMAGE="${IMAGE:-ghcr.io/jmodadug/svc-account-service}"
VERSION=$(grep '^version=' gradle.properties | cut -d= -f2)

./gradlew --no-daemon assemble        # account-service/build/libs/app.jar + the contract jar
docker build -t "${IMAGE}:${VERSION}" .
echo "Built ${IMAGE}:${VERSION}"
