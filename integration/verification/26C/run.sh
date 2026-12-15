#!/usr/bin/env bash
set -euo pipefail
here="$(cd "$(dirname "$0")" && pwd)"
code="$here/../../code/com/riniso/speech"
out="$(mktemp -d)"
trap 'rm -rf "$out"' EXIT
kotlinc -nowarn "$code"/*.kt "$here"/stubs/*.kt "$here/Run.kt" -include-runtime -d "$out/tests.jar"
java -jar "$out/tests.jar"
