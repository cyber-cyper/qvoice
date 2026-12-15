#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
cp dsp/VerifiedAssetCache.kt "$tmp/VerifiedAssetCache.kt"
python - "$tmp/VerifiedAssetCache.kt" <<'PY'
from pathlib import Path
import sys
from prepare_shared_runtime import patch_candidate_cache
patch_candidate_cache(Path(sys.argv[1]))
PY
kotlinc "$tmp/VerifiedAssetCache.kt" shared-runtime/EnglishAssetNames.kt shared-runtime/SharedAssetNameTest.kt -include-runtime -d "$tmp/tests.jar"
java -cp "$tmp/tests.jar" com.riniso.qvoice.indicprobe.SharedAssetNameTest
