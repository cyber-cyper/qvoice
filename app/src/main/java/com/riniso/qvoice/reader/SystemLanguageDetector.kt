package com.riniso.qvoice.reader

import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.textclassifier.TextClassificationManager
import android.view.textclassifier.TextLanguage
import androidx.annotation.RequiresApi
import com.riniso.qvoice.AppGraph
import com.riniso.qvoice.service.ScriptDetector
import com.riniso.qvoice.service.TtsLocales
import java.util.concurrent.Executors

/**
 * The language of a text in Latin letters, from Android itself:
 * TextClassifier.detectLanguage (Android 10 and later), the same service that
 * recognises addresses in selected text. It works on the phone and adds
 * nothing to the app's size (D-077). Phone makers can replace it and older
 * phones lack it, so the reader works without an answer: it then goes by the
 * phone's language, and by the user's choice.
 */
class SystemLanguageDetector(context: Context) {

    private val manager = context.getSystemService(TextClassificationManager::class.java)
    private val main = Handler(Looper.getMainLooper())

    // The call blocks (its documentation asks for a worker thread).
    private val worker = Executors.newSingleThreadExecutor { Thread(it, "qvoice-language").apply { isDaemon = true } }

    /**
     * Answers [done] on the main thread: with the languages found, likeliest
     * first, or after [WAIT_MS] with none, so that Play never hangs on a
     * system service that is still starting. Its answer then still follows.
     */
    fun detect(sample: String, done: (List<LanguageGuess>) -> Unit) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q || manager == null) {
            done(emptyList())
            return
        }
        val tooSlow = Runnable { done(emptyList()) }
        main.postDelayed(tooSlow, WAIT_MS)
        worker.execute {
            val found = try {
                ask(sample)
            } catch (e: Exception) {
                // The class only: a message could quote the text.
                Log.w(AppGraph.TAG, "Language detection failed: ${e.javaClass.simpleName}")
                emptyList()
            }
            main.post {
                main.removeCallbacks(tooSlow)
                Log.i(AppGraph.TAG, "Language detection: ${found.take(3).joinToString { "${it.language} ${"%.2f".format(java.util.Locale.ROOT, it.confidence)}" }.ifEmpty { "nothing" }}")
                done(found)
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun ask(sample: String): List<LanguageGuess> {
        val result = manager.textClassifier.detectLanguage(TextLanguage.Request.Builder(sample).build())
        return (0 until result.localeHypothesisCount).mapNotNull { i ->
            val locale = result.getLocale(i)
            val language = TtsLocales.toIso2Language(locale.language) ?: return@mapNotNull null
            // "hi-Latn", Hindi typed in Latin letters: a Hindi voice can't read that as Hindi.
            if (ScriptDetector.scriptOfLanguage(language) != ScriptDetector.Script.LATIN) return@mapNotNull null
            LanguageGuess(language, result.getConfidenceScore(locale))
        }
    }

    private companion object {
        /** A warm service answers in some 10 ms; a cold one is worth a moment, but not a silent reader. */
        const val WAIT_MS = 800L
    }
}
