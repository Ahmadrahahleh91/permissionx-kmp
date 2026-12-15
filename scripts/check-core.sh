#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")/.."
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
find permissionx-core/src/commonMain permissionx-testing/src/commonMain -name '*.kt' > "$tmp/sources"
kotlinc @"$tmp/sources" scripts/PermissionCoreSmoke.kt -include-runtime -d "$tmp/check.jar"
java -jar "$tmp/check.jar"
