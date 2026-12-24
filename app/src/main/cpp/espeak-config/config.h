/*
 * eSpeak NG's build configuration for libqvoice-espeak.so (D-070). Upstream
 * generates this from src/libespeak-ng/config.h.in; these are the values its
 * CMake produced for the options in ../CMakeLists.txt (checked in the
 * sandbox build, slice 47): synchronous only, Klatt on, no MBROLA, libsonic,
 * pcaudio or SpeechPlayer.
 */
#define HAVE_MKSTEMP 1

#define USE_ASYNC 0
#define USE_KLATT 1
#define USE_LIBPCAUDIO 0
#define USE_LIBSONIC 0
#define USE_MBROLA 0
#define USE_SPEECHPLAYER 0

#define PACKAGE_VERSION "1.52.0.1"
