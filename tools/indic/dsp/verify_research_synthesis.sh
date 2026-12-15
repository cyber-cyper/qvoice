#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
work=$(mktemp -d); trap 'rm -rf "$work"' EXIT
kotlinc FrameAlignment.kt FlowMath.kt SpectralReconstruction.kt TamilTokenFrontend.kt ResearchSynthesis.kt ResearchSynthesisTest.kt -include-runtime -d "$work/test.jar"
java -cp "$work/test.jar" com.riniso.qvoice.research.indic.ResearchSynthesisTest
