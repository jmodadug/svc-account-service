#!/usr/bin/env bash
# Runs all tests. They need the PostgreSQL from application.yml
# (localhost:5432/rideapp, user/password accounts). CI starts one with the same settings.
set -euo pipefail
cd "$(dirname "$0")/../.."

./gradlew --no-daemon test
