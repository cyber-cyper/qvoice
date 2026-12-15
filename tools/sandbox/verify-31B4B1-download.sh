#!/usr/bin/env bash
# Focused library state machine with simulated DownloadManager and archive dependencies.
set -euo pipefail
cd "$(dirname "$0")/../.."
B=$(mktemp -d)
trap 'rm -rf "$B"' EXIT
KLIB=$(dirname "$(dirname "$(readlink -f "$(command -v kotlinc)")")")/lib
M=app/src/main/java/com/riniso/qvoice
T=app/src/test/java/com/riniso/qvoice
H=tools/sandbox/31B4B1-download
mkdir "$B/junit" "$B/download"
javac -d "$B/junit" $(find tools/sandbox/junitstub/src -name '*.java')
CP="$B/junit:$KLIB/kotlinx-coroutines-core-jvm.jar"
kotlinc -jvm-target 17 -cp "$CP" -d "$B/download" "$H"/stubs/*.kt "$H"/RunSelected.kt "$M"/download/{Downloads,LibraryPrefs,VoiceLibrary}.kt "$M"/catalog/{Catalog,StrictCatalogueJson,RemoteCatalogueSchema,CatalogueAuthentication,CatalogueUpdatePolicy,AuthenticatedCatalogueCache,CatalogueRetrieval,CatalogueRefreshCoordinator}.kt "$M"/voices/{VoiceModel,QVoicePaths,BundledVoices,VoiceStore,ZipExtractor,VoiceIntegrity}.kt "$M"/engine/{EngineHost,ReadAhead,TextChunker}.kt "$T"/download/VoiceLibraryTest.kt
kotlin -cp "$CP:$B/download" RunSelectedKt
