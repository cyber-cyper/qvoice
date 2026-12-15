#!/usr/bin/env bash
# Pure Kotlin/JVM schema and authentication tests; not Android Gradle or network tests.
set -euo pipefail
cd "$(dirname "$0")/../.."
B=$(mktemp -d)
trap 'rm -rf "$B"' EXIT
mkdir -p "$B/junit" "$B/classes"
javac -d "$B/junit" $(find tools/sandbox/junitstub/src -name '*.java')
kotlinc -jvm-target 17 -classpath "$B/junit" -d "$B/classes" \
  app/src/main/java/com/riniso/qvoice/voices/{VoiceModel,BundledVoices,QVoicePaths,VoiceIntegrity,ZipExtractor}.kt \
  app/src/main/java/com/riniso/qvoice/catalog/{Catalog,StrictCatalogueJson,RemoteCatalogueSchema,CatalogueAuthentication}.kt \
  app/src/test/java/com/riniso/qvoice/catalog/{RemoteCatalogueSchemaTest,CatalogueAuthenticationTest}.kt
kotlin -classpath "$B/junit:$B/classes" runner.Run "$B/classes"
