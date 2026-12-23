# libqvoice-espeak.so: eSpeak NG's own synthesizer, for the Basic voices
# (roadmap L5, D-070). Built by Gradle (externalNativeBuild) for every ABI the
# app ships; the Android Gradle plugin installs the pinned NDK and CMake on the
# first build if they are missing.
#
# Why our own build and not sherpa-onnx's copy: libsherpa-onnx-jni.so links
# eSpeak NG statically for phonemes only and exports none of its functions
# (checked with nm -D). This builds the SAME source (espeak-ng/README.md), so
# the eSpeak NG data QVoice already ships (assets/bundled/espeak-ng-data.zip,
# compiled by that version) is read by the code it was made for.
#
# The file lists follow upstream's src/libespeak-ng/CMakeLists.txt and
# src/ucd-tools/CMakeLists.txt for the options in espeak-config/config.h:
# synchronous only (QVoice synthesizes on its own thread), Klatt kept (plain
# C, small), no MBROLA, libsonic (QVoice has its own Sonic), pcaudio (QVoice
# plays the samples itself) or SpeechPlayer (C++, only for variant voices
# QVoice doesn't offer). Upstream's own CMake isn't used: it also sets up
# packaging, tests and data compiling, none of which belong in an app build.
cmake_minimum_required(VERSION 3.22.1)
project(qvoice-espeak C)

set(ES ${CMAKE_CURRENT_SOURCE_DIR}/espeak-ng/src)

add_library(ucd STATIC
  ${ES}/ucd-tools/src/case.c
  ${ES}/ucd-tools/src/categories.c
  ${ES}/ucd-tools/src/ctype.c
  ${ES}/ucd-tools/src/proplist.c
  ${ES}/ucd-tools/src/scripts.c
  ${ES}/ucd-tools/src/tostring.c
)
target_include_directories(ucd PUBLIC ${ES}/ucd-tools/src/include)
target_compile_options(ucd PRIVATE -fPIC -fvisibility=hidden)

add_library(espeak-ng STATIC
  ${ES}/libespeak-ng/common.c
  ${ES}/libespeak-ng/mnemonics.c
  ${ES}/libespeak-ng/error.c
  ${ES}/libespeak-ng/ieee80.c
  ${ES}/libespeak-ng/compiledata.c
  ${ES}/libespeak-ng/compiledict.c
  ${ES}/libespeak-ng/dictionary.c
  ${ES}/libespeak-ng/encoding.c
  ${ES}/libespeak-ng/intonation.c
  ${ES}/libespeak-ng/langopts.c
  ${ES}/libespeak-ng/numbers.c
  ${ES}/libespeak-ng/phoneme.c
  ${ES}/libespeak-ng/phonemelist.c
  ${ES}/libespeak-ng/readclause.c
  ${ES}/libespeak-ng/setlengths.c
  ${ES}/libespeak-ng/soundicon.c
  ${ES}/libespeak-ng/spect.c
  ${ES}/libespeak-ng/ssml.c
  ${ES}/libespeak-ng/synthdata.c
  ${ES}/libespeak-ng/synthesize.c
  ${ES}/libespeak-ng/tr_languages.c
  ${ES}/libespeak-ng/translate.c
  ${ES}/libespeak-ng/translateword.c
  ${ES}/libespeak-ng/voices.c
  ${ES}/libespeak-ng/wavegen.c
  ${ES}/libespeak-ng/speech.c
  ${ES}/libespeak-ng/espeak_api.c
  ${ES}/libespeak-ng/klatt.c
)
target_include_directories(espeak-ng
  PRIVATE ${ES}/include/compat ${CMAKE_CURRENT_SOURCE_DIR}/espeak-config
  PUBLIC ${ES}/include)
target_compile_definitions(espeak-ng PUBLIC LIBESPEAK_NG_EXPORT=1)
# As upstream, minus its warning flags: warnings in eSpeak NG's own code are
# upstream's to fix, and must not stop QVoice's build.
target_compile_options(espeak-ng PRIVATE -fPIC -fvisibility=hidden -fno-exceptions -fwrapv -w)
target_link_libraries(espeak-ng PUBLIC ucd m)

add_library(qvoice-espeak SHARED qvoice_espeak.c)
target_link_libraries(qvoice-espeak PRIVATE espeak-ng)
target_compile_options(qvoice-espeak PRIVATE -fvisibility=hidden -Wall -Wextra -Werror)
# Export the JNI entry points only: eSpeak NG's own symbols stay inside, so
# they can't clash with the copy inside libsherpa-onnx-jni.so.
target_link_options(qvoice-espeak PRIVATE
  "-Wl,--version-script=${CMAKE_CURRENT_SOURCE_DIR}/exports.map"
  "-Wl,--gc-sections")
if(ANDROID)
  # 16 KB pages (Android 15+ devices; Play requires it for new uploads).
  # NDK r28 already aligns this way; stated so a different NDK can't undo it.
  target_link_options(qvoice-espeak PRIVATE "-Wl,-z,max-page-size=16384")
endif()
