#!/usr/bin/env bash
# Runs all tests. They need PostgreSQL: locally `docker compose up -d` first
# (this script points at it); CI provides one and sets DB_URL itself.
set -euo pipefail
cd "$(dirname "$0")/../.."

export DB_URL="${DB_URL:-jdbc:postgresql://localhost:5433/accounts}"
./gradlew --no-daemon test
