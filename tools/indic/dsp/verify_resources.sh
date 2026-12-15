#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
kotlinc VerifiedAssetCache.kt ResourceLifecycleTest.kt ResearchSynthesis.kt FrameAlignment.kt FlowMath.kt SpectralReconstruction.kt TamilTokenFrontend.kt -include-runtime -d "$tmp/resources.jar"
java -cp "$tmp/resources.jar" com.riniso.qvoice.research.indic.ResourceLifecycleTest
