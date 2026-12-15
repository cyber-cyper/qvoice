#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
w=$(mktemp -d); trap 'rm -rf "$w"' EXIT
kotlinc FlowMath.kt FlowMathTest.kt -include-runtime -d "$w/flow.jar"
java -jar "$w/flow.jar"
