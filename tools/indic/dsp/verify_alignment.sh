#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
python generate_alignment_fixture.py "$1" "$work/alignment.txt"
kotlinc FrameAlignment.kt FrameAlignmentTest.kt -include-runtime -d "$work/test.jar"
java -jar "$work/test.jar" "$work/alignment.txt"
