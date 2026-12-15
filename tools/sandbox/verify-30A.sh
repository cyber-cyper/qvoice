#!/usr/bin/env bash
# Focused pure Kotlin tests; not an Android or Compose build.
set -euo pipefail
cd "$(dirname "$0")/../.."
B=$(mktemp -d)
trap 'rm -rf "$B"' EXIT
mkdir -p "$B/junit" "$B/classes"
javac -d "$B/junit" $(find tools/sandbox/junitstub/src -name '*.java')
kotlinc -jvm-target 17 -classpath "$B/junit" -d "$B/classes" \
  app/src/main/java/com/riniso/qvoice/ui/{SetupStatus,ReadableWidth}.kt \
  app/src/test/java/com/riniso/qvoice/ui/{SetupStatusTest,ReadableWidthTest}.kt
kotlin -classpath "$B/junit:$B/classes" runner.Run "$B/classes"
