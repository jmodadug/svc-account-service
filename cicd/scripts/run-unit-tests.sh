#!/usr/bin/env bash
# Runs all tests. They need a running PostgreSQL (default localhost:5432/accounts,
# override with DB_URL, DB_USER, DB_PASSWORD). CI provides one and sets DB_URL itself.
set -euo pipefail
cd "$(dirname "$0")/../.."

export DB_URL="${DB_URL:-jdbc:postgresql://localhost:5432/accounts}"
./gradlew --no-daemon test
