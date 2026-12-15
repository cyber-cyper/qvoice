#!/usr/bin/env bash
set -euo pipefail
capture=$(realpath "$1")
cd "$(dirname "$0")"
w=$(mktemp -d); trap 'rm -rf "$w"' EXIT
kotlinc FrameAlignment.kt FlowMath.kt SpectralReconstruction.kt CompareCaptured.kt -include-runtime -d "$w/compare.jar"
python compare_capture.py "$capture" "$w/compare.jar"
