package com.riniso.qvoice.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.riniso.qvoice.QVoiceApp
import com.riniso.qvoice.engine.Pronunciation
import com.riniso.qvoice.service.TtsLocales
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The Pronunciation screen (D-066): the user's corrections, added, heard and
 * removed. Saving goes to [com.riniso.qvoice.settings.PronunciationStore],
 * which the engine reads on every request, so a correction works in every
 * app at once. "Listen" speaks through QVoice like any app does.
 */
class PronunciationViewModel(app: Application) : AndroidViewModel(app), TtsClient.Events {

    private val graph = (app as QVoiceApp).graph
    // A getter, not a field: the first use loads the file, which belongs on IO, not in the constructor.
    private val store get() = graph.pronunciations

    var entries by mutableStateOf<List<Pronunciation>>(emptyList()); private set
    /** ISO-639 codes of the installed voices: the languages a correction can be limited to. */
    var languages by mutableStateOf<List<String>>(emptyList()); private set
    var ready by mutableStateOf(false); private set

    private val client = TtsClient(app, this)

    init {
        viewModelScope.launch {
            entries = withContext(Dispatchers.IO) { store.entries }
            languages = graph.voiceStore.voices()
                .flatMap { it.manifest.languages }
                .mapNotNull { TtsLocales.parseTag(it)?.first }
                .distinct()
        }
    }

    /** [done] gets false when the entry is incomplete, too long, the list is full (500) or the file can't be written. */
    fun save(word: String, sayAs: String, language: String?, matchCase: Boolean, done: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) { runCatching { store.put(Pronunciation(word, sayAs, language, matchCase)) }.getOrDefault(false) }
            entries = store.entries
            done(ok)
        }
    }

    fun remove(entry: Pronunciation) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { runCatching { store.remove(entry) } }
            entries = store.entries
        }
    }

    /** Speaks [text] in [language]'s voice (null: the phone's current language). */
    fun listen(text: String, language: String?) {
        if (text.isNotBlank()) client.speakIn(text, language)
    }

    override fun onReady(success: Boolean) { ready = success }
    override fun onStart(utteranceId: String) {}
    override fun onDone(utteranceId: String) {}
    override fun onError(utteranceId: String, errorCode: Int) {}
    override fun onStopped(utteranceId: String) {}

    override fun onCleared() {
        client.shutdown()
    }
}
