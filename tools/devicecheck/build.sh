#!/usr/bin/env bash
# Builds the test client with the SDK's own tools, so the app's Gradle build
# doesn't grow a module for it. Usage: build.sh <out.apk>
set -euo pipefail
here="$(cd "$(dirname "$0")" && pwd)"
sdk="${ANDROID_HOME:?}"
bt="$(ls -d "$sdk"/build-tools/*/ | sort -V | tail -1)"
jar="$(ls -d "$sdk"/platforms/android-3[5-9]*/android.jar | sort -V | head -1)"
tmp="$(mktemp -d)"; trap 'rm -rf "$tmp"' EXIT
mkdir "$tmp/classes"
javac -nowarn -source 11 -target 11 -classpath "$jar" -d "$tmp/classes" "$here/Check.java"
# The sister apps' client, unchanged except for the package it looks for:
# the build under test is named like the debug app.
mkdir "$tmp/client"
cp "$here"/../../integration/code/com/riniso/speech/*.kt "$here/SpeechCheck.kt" "$tmp/client/"
sed -i 's/const val PACKAGE = "com.riniso.qvoice"/const val PACKAGE = "com.riniso.qvoice.debug"/' "$tmp/client/RinisoSpeech.kt"
grep -q '"com.riniso.qvoice.debug"' "$tmp/client/RinisoSpeech.kt"
kotlinc -nowarn -no-jdk -no-reflect -jvm-target 11 -classpath "$jar" -d "$tmp/classes" "$tmp/client"/*.kt
stdlib="$(dirname "$(dirname "$(readlink -f "$(command -v kotlinc)")")")/lib/kotlin-stdlib.jar"
"$bt/d8" --min-api 26 --lib "$jar" --output "$tmp" "$stdlib" $(find "$tmp/classes" -name '*.class')
"$bt/aapt2" link -o "$tmp/a.apk" -I "$jar" --manifest "$here/AndroidManifest.xml"
(cd "$tmp" && zip -q a.apk classes*.dex)
"$bt/zipalign" 4 "$tmp/a.apk" "$tmp/b.apk"
keytool -genkeypair -keystore "$tmp/k" -storepass android -alias k -keyalg RSA -validity 30 -dname CN=check >/dev/null 2>&1
"$bt/apksigner" sign --ks "$tmp/k" --ks-pass pass:android --out "$1" "$tmp/b.apk"
echo "built $1"
