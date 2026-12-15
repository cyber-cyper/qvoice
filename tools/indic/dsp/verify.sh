#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
python generate_fixture.py "$work"
kotlinc SpectralReconstruction.kt SpectralTest.kt -include-runtime -d "$work/test.jar"
java -jar "$work/test.jar" "$work"
