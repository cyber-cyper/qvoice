#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
work=$(mktemp -d);trap 'rm -rf "$work"' EXIT
kotlinc ../dsp/{FrameAlignment,FlowMath,SpectralReconstruction,TamilTokenFrontend,TamilNumberFrontend,TamilDocumentPlan,ResearchSynthesis}.kt ReviewWaveWriter.kt ReviewWaveWriterJvmTest.kt -include-runtime -d "$work/test.jar"
java -cp "$work/test.jar" com.riniso.qvoice.integrationcheck.ReviewWaveWriterJvmTestKt
