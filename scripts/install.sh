#!/usr/bin/env bash
# Builds and installs the jar into the local Maven repository (~/.m2), so other local projects can depend on it.
set -euo pipefail
cd "$(dirname "$0")/.."
./mvnw -B clean install "$@"
