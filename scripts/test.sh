#!/usr/bin/env bash
# Runs the tests. Pass -Dtest=ClassName or -Dtest='ClassName#method' to run a subset.
set -euo pipefail
cd "$(dirname "$0")/.."
./mvnw -B test "$@"
