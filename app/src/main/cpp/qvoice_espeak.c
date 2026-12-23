/*
 * QVoice — JNI binding to eSpeak NG's synthesizer (roadmap L5, D-070).
 * Copyright (C) 2026 Riniso. GPL-3.0-or-later, like the rest of QVoice.
 *
 * Kept deliberately small: every decision about which voice speaks what, how
 * fast, and how the audio reaches Android lives in Kotlin
 * (engine/espeak/), where it is unit-tested. eSpeak NG keeps global state and
 * is not thread-safe, so EspeakNative's callers serialize every call.
 *
 * Synchronous mode: espeak_Synth() runs the whole text and hands the samples
 * to synth_callback() as it goes; they are collected here and returned to
 * Kotlin as one short[] per call. QVoice calls this per sentence-sized chunk
 * (TextChunker), so a buffer holds a few seconds of 22,050 Hz audio at most.
 */
#include <jni.h>
#include <stdatomic.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>

#include <espeak/speak_lib.h>

static atomic_int g_cancel;
static short *g_buf;
static size_t g_len;
static size_t g_cap;
static int g_out_of_memory;

/* Called by espeak_Synth() with each block of samples; return 1 to stop. */
static int synth_callback(short *wav, int count, espeak_EVENT *events) {
    (void) events;
    if (atomic_load(&g_cancel)) return 1;
    if (wav == NULL || count <= 0) return 0;
    size_t needed = g_len + (size_t) count;
    if (needed > g_cap) {
        size_t cap = g_cap ? g_cap : 22050;
        while (cap < needed) cap *= 2;
        short *grown = realloc(g_buf, cap * sizeof(short));
        if (grown == NULL) {
            g_out_of_memory = 1;
            return 1;
        }
        g_buf = grown;
        g_cap = cap;
    }
    memcpy(g_buf + g_len, wav, (size_t) count * sizeof(short));
    g_len = needed;
    return 0;
}

/* Returns the sample rate (22,050 for eSpeak NG), or a negative eSpeak error. */
JNIEXPORT jint JNICALL
Java_com_riniso_qvoice_engine_espeak_EspeakNative_nativeInit(JNIEnv *env, jclass clazz, jstring dataParent) {
    (void) clazz;
    const char *path = (*env)->GetStringUTFChars(env, dataParent, NULL);
    if (path == NULL) return -1;
    /* DONT_EXIT: without it eSpeak NG calls exit() when the data can't be read. */
    int rate = espeak_Initialize(AUDIO_OUTPUT_SYNCHRONOUS, 0, path, espeakINITIALIZE_DONT_EXIT);
    (*env)->ReleaseStringUTFChars(env, dataParent, path);
    if (rate > 0) espeak_SetSynthCallback(synth_callback);
    return rate;
}

JNIEXPORT jstring JNICALL
Java_com_riniso_qvoice_engine_espeak_EspeakNative_nativeVersion(JNIEnv *env, jclass clazz) {
    (void) clazz;
    const char *version = espeak_Info(NULL);
    return (*env)->NewStringUTF(env, version ? version : "");
}

/*
 * Every voice eSpeak NG offers, one string each:
 * identifier TAB name TAB gender (0 none, 1 male, 2 female) TAB languages,
 * the languages as "priority:tag" pairs separated by spaces, in eSpeak NG's
 * order (its languages field: a priority byte, then a NUL-terminated tag,
 * repeated, ending with a zero byte). Parsed in Kotlin (EspeakVoices).
 */
JNIEXPORT jobjectArray JNICALL
Java_com_riniso_qvoice_engine_espeak_EspeakNative_nativeVoices(JNIEnv *env, jclass clazz) {
    (void) clazz;
    const espeak_VOICE **voices = espeak_ListVoices(NULL);
    int count = 0;
    while (voices != NULL && voices[count] != NULL) count++;
    jclass stringClass = (*env)->FindClass(env, "java/lang/String");
    if (stringClass == NULL) return NULL;
    jobjectArray out = (*env)->NewObjectArray(env, count, stringClass, NULL);
    if (out == NULL) return NULL;
    for (int i = 0; i < count; i++) {
        const espeak_VOICE *v = voices[i];
        char line[1024];
        int n = snprintf(line, sizeof line, "%s\t%s\t%d\t", v->identifier ? v->identifier : "",
                         v->name ? v->name : "", (int) v->gender);
        const char *p = v->languages;
        while (p != NULL && *p != 0 && n > 0 && (size_t) n < sizeof line - 16) {
            int priority = (unsigned char) *p++;
            n += snprintf(line + n, sizeof line - (size_t) n, "%s%d:%s", line[n - 1] == '\t' ? "" : " ", priority, p);
            p += strlen(p) + 1;
        }
        jstring s = (*env)->NewStringUTF(env, line);
        if (s == NULL) return NULL;
        (*env)->SetObjectArrayElement(env, out, i, s);
        (*env)->DeleteLocalRef(env, s);
    }
    return out;
}

JNIEXPORT jboolean JNICALL
Java_com_riniso_qvoice_engine_espeak_EspeakNative_nativeSetVoice(JNIEnv *env, jclass clazz, jstring name) {
    (void) clazz;
    const char *c = (*env)->GetStringUTFChars(env, name, NULL);
    if (c == NULL) return JNI_FALSE;
    espeak_ERROR result = espeak_SetVoiceByName(c);
    (*env)->ReleaseStringUTFChars(env, name, c);
    return result == EE_OK ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jboolean JNICALL
Java_com_riniso_qvoice_engine_espeak_EspeakNative_nativeSetParameter(JNIEnv *env, jclass clazz, jint parameter, jint value) {
    (void) env;
    (void) clazz;
    return espeak_SetParameter((espeak_PARAMETER) parameter, value, 0) == EE_OK ? JNI_TRUE : JNI_FALSE;
}

/* Asks a running nativeSynth to stop; safe from any thread. */
JNIEXPORT void JNICALL
Java_com_riniso_qvoice_engine_espeak_EspeakNative_nativeCancel(JNIEnv *env, jclass clazz) {
    (void) env;
    (void) clazz;
    atomic_store(&g_cancel, 1);
}

/*
 * Speaks [utf8] (UTF-8 bytes, no terminator needed) with the current voice.
 * Returns the samples (16-bit mono at the init rate), an empty array when
 * cancelled, or null on an eSpeak or memory error. Bytes, not a jstring: JNI's
 * "modified UTF-8" encodes characters outside the BMP (emoji) as two
 * surrogates, which eSpeak NG would read as garbage.
 */
JNIEXPORT jshortArray JNICALL
Java_com_riniso_qvoice_engine_espeak_EspeakNative_nativeSynth(JNIEnv *env, jclass clazz, jbyteArray utf8) {
    (void) clazz;
    jsize size = (*env)->GetArrayLength(env, utf8);
    char *text = malloc((size_t) size + 1);
    if (text == NULL) return NULL;
    (*env)->GetByteArrayRegion(env, utf8, 0, size, (jbyte *) text);
    text[size] = 0;

    atomic_store(&g_cancel, 0);
    g_len = 0;
    g_out_of_memory = 0;
    espeak_ERROR result = espeak_Synth(text, (size_t) size + 1, 0, POS_CHARACTER, 0,
                                       espeakCHARS_UTF8 | espeakENDPAUSE, NULL, NULL);
    free(text);
    if (atomic_load(&g_cancel)) {
        g_len = 0;
        return (*env)->NewShortArray(env, 0);
    }
    if (result != EE_OK || g_out_of_memory) return NULL;

    jshortArray out = (*env)->NewShortArray(env, (jsize) g_len);
    if (out != NULL && g_len > 0) (*env)->SetShortArrayRegion(env, out, 0, (jsize) g_len, g_buf);
    /* Give back a buffer a long text grew, keep an ordinary one for the next chunk. */
    if (g_cap > 22050 * 30) {
        free(g_buf);
        g_buf = NULL;
        g_cap = 0;
    }
    g_len = 0;
    return out;
}

/*
 * The pronunciation of [utf8] in the current voice, as IPA (slice 54): how
 * the Indian voices say English words (EnglishInScript turns it into their
 * script). Clauses are joined with a space. Null on a memory error.
 */
JNIEXPORT jstring JNICALL
Java_com_riniso_qvoice_engine_espeak_EspeakNative_nativePhonemes(JNIEnv *env, jclass clazz, jbyteArray utf8) {
    (void) clazz;
    jsize size = (*env)->GetArrayLength(env, utf8);
    char *text = malloc((size_t) size + 1);
    if (text == NULL) return NULL;
    (*env)->GetByteArrayRegion(env, utf8, 0, size, (jbyte *) text);
    text[size] = 0;

    size_t cap = 256, len = 0;
    char *out = malloc(cap);
    if (out == NULL) {
        free(text);
        return NULL;
    }
    out[0] = 0;
    const void *cursor = text;
    while (cursor != NULL) {
        const char *clause = espeak_TextToPhonemes(&cursor, espeakCHARS_UTF8, espeakPHONEMES_IPA);
        if (clause == NULL || clause[0] == 0) continue;
        size_t n = strlen(clause);
        if (len + n + 2 > cap) {
            while (len + n + 2 > cap) cap *= 2;
            char *grown = realloc(out, cap);
            if (grown == NULL) {
                free(out);
                free(text);
                return NULL;
            }
            out = grown;
        }
        if (len > 0) out[len++] = ' ';
        memcpy(out + len, clause, n);
        len += n;
        out[len] = 0;
    }
    free(text);
    jstring result = (*env)->NewStringUTF(env, out);
    free(out);
    return result;
}
