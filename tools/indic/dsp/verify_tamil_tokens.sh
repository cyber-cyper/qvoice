#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
w=$(mktemp -d); trap 'rm -rf "$w"' EXIT
kotlinc TamilTokenFrontend.kt TamilTokenFrontendTest.kt -include-runtime -d "$w/tokens.jar"
java -jar "$w/tokens.jar" ../frontend-32B2C1-reference.tsv
