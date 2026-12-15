#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
kotlinc PreviewPlayback.kt PreviewPlaybackTest.kt -include-runtime -d "$tmp/preview.jar"
java -cp "$tmp/preview.jar" com.riniso.qvoice.research.indic.PreviewPlaybackTest
