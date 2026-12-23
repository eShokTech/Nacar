#!/usr/bin/env bash
set -euo pipefail

ENGINE_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
BUILD_DIR="$ENGINE_DIR/.build"
mkdir -p "$BUILD_DIR"

mapfile -t MAIN_SOURCES < <(find "$ENGINE_DIR/src/main/kotlin" -name '*.kt' -type f | sort)
mapfile -t TEST_SOURCES < <(find "$ENGINE_DIR/src/test/kotlin" -name '*.kt' -type f | sort)

if ! command -v kotlinc >/dev/null 2>&1; then
  echo "kotlinc is required. Install the Kotlin command-line compiler first." >&2
  exit 1
fi

kotlinc "${MAIN_SOURCES[@]}" "${TEST_SOURCES[@]}" -include-runtime -d "$BUILD_DIR/nacar-engine-tests.jar"
java -jar "$BUILD_DIR/nacar-engine-tests.jar"
