#!/usr/bin/env bash
# Compiles, runs every test, and packages the jar into target/.
set -euo pipefail
cd "$(dirname "$0")/.."
./mvnw -B clean verify "$@"
