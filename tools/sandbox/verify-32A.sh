#!/usr/bin/env bash
# Pure voice choice / preview ownership tests; no Android playback.
set -euo pipefail
cd "$(dirname "$0")/../.."
B=$(mktemp -d)
trap 'rm -rf "$B"' EXIT
mkdir -p "$B/junit" "$B/classes"
KC=$(dirname "$(readlink -f "$(command -v kotlinc)")")/../lib/kotlinx-coroutines-core-jvm.jar
javac -d "$B/junit" $(find tools/sandbox/junitstub/src -name '*.java')
kotlinc -jvm-target 17 -classpath "$B/junit:$KC" -d "$B/classes" \
  app/src/main/java/com/riniso/qvoice/voices/{VoiceModel,BundledVoices,QVoicePaths,VoiceIntegrity,ZipExtractor}.kt \
  app/src/main/java/com/riniso/qvoice/engine/SpeedBook.kt \
  app/src/main/java/com/riniso/qvoice/service/{TtsLocales,SampleTexts,ScriptDetector,VoiceSelector}.kt \
  app/src/main/java/com/riniso/qvoice/ui/InstalledPreview.kt \
  app/src/test/java/com/riniso/qvoice/service/{TtsLocalesTest,VoiceSelectorTest,IndicSampleTextsTest}.kt \
  app/src/test/java/com/riniso/qvoice/ui/InstalledPreviewTest.kt
kotlin -classpath "$B/junit:$KC:$B/classes" runner.Run "$B/classes"
