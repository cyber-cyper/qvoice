package com.riniso.qvoice.listening

import android.app.Application
import android.speech.tts.Voice
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * The listening test's state (debug builds only, D-065): set-up, recording,
 * one listener at a time, results. Recordings and finished reports live in
 * the app's external files folder (listening/), so the owner can also pull
 * them with adb.
 */
class ListeningViewModel(app: Application) : AndroidViewModel(app) {

    enum class Stage { SETUP, RECORDING, LISTENING, DONE }

    var stage by mutableStateOf(Stage.SETUP); private set
    var status by mutableStateOf("Opening the two engines…"); private set
    var sentences by mutableStateOf(ListeningTest.DEFAULT_SENTENCES); private set

    var engines by mutableStateOf<List<Pair<String, String>>>(emptyList()); private set
    var otherEngine by mutableStateOf(ListeningEngine.GOOGLE); private set
    var otherVoices by mutableStateOf<List<Voice>>(emptyList()); private set
    var qvoiceVoices by mutableStateOf<List<Voice>>(emptyList()); private set
    var otherVoice by mutableStateOf<Voice?>(null)
    var qvoiceVoice by mutableStateOf<Voice?>(null)

    var listener by mutableStateOf("")
    var qvoiceIsA by mutableStateOf(BooleanArray(0)); private set
    val answers = mutableStateListOf<ListeningTest.Answer>()
    var lastReport by mutableStateOf(""); private set

    private var qvoice: ListeningEngine? = null
    private var other: ListeningEngine? = null
    private val player = ListeningPlayer()
    private val dir: File = File(app.getExternalFilesDir(null) ?: app.filesDir, "listening")
    private val reportsFile = File(dir, "results.txt")

    init { openEngines() }

    fun recording(index: Int, isQVoice: Boolean): File = File(dir, "s%02d-%s.wav".format(index + 1, if (isQVoice) "qvoice" else "other"))

    val recorded: Boolean get() = sentences.indices.all { recording(it, true).length() > 44 && recording(it, false).length() > 44 }

    private fun openEngines() {
        viewModelScope.launch {
            val app = getApplication<Application>()
            qvoice?.close()
            qvoice = ListeningEngine.open(app, app.packageName)
            val q = qvoice
            if (q == null) {
                status = "QVoice debug didn't start."
                return@launch
            }
            engines = q.engines().filter { it.name != app.packageName }.map { it.name to it.label }
            qvoiceVoices = q.voices("ta")
            qvoiceVoice = qvoiceVoices.firstOrNull { it.name.endsWith("#female") } ?: qvoiceVoices.firstOrNull()
            if (engines.none { it.first == otherEngine }) otherEngine = engines.firstOrNull()?.first ?: otherEngine
            openOther()
        }
    }

    fun chooseOtherEngine(pkg: String) {
        otherEngine = pkg
        viewModelScope.launch { openOther() }
    }

    private suspend fun openOther() {
        other?.close()
        other = null
        otherVoices = emptyList()
        otherVoice = null
        if (engines.none { it.first == otherEngine }) {
            status = "$otherEngine isn't installed. Install Speech Services by Google from Play, then its Tamil voice."
            return
        }
        other = ListeningEngine.open(getApplication(), otherEngine)
        otherVoices = other?.voices("ta").orEmpty()
        otherVoice = otherVoices.firstOrNull()
        status = when {
            qvoiceVoices.isEmpty() -> "QVoice debug has no Tamil voice: run tools\\packs\\Install-IndicTinyTamil.ps1."
            other == null -> "$otherEngine didn't start."
            otherVoices.isEmpty() -> "$otherEngine has no Tamil voice on this phone. In its settings, download the Tamil (India) voice, then reopen this screen."
            recorded -> "Recordings are ready. Record again only after changing a voice or the sentences."
            else -> "Ready to record ${sentences.size} sentences with both engines."
        }
    }

    fun setSentences(text: String) {
        sentences = text.lines().map { it.trim() }.filter { it.isNotEmpty() }.take(40)
        status = "Sentences changed: record again."
    }

    val canRecord: Boolean get() = qvoiceVoice != null && otherVoice != null && sentences.isNotEmpty() && stage != Stage.RECORDING

    fun record() {
        val q = qvoice ?: return
        val o = other ?: return
        val qv = qvoiceVoice ?: return
        val ov = otherVoice ?: return
        stage = Stage.RECORDING
        viewModelScope.launch {
            dir.mkdirs()
            dir.listFiles { f -> f.name.endsWith(".wav") }?.forEach { it.delete() }
            for ((i, text) in sentences.withIndex()) {
                status = "Recording sentence ${i + 1} of ${sentences.size}…"
                val okQ = q.record(text, qv, recording(i, true))
                val okO = o.record(text, ov, recording(i, false))
                if (!okQ || !okO) {
                    status = "Sentence ${i + 1} failed with ${if (!okQ) "QVoice" else otherEngine}. Check the voice, then record again."
                    stage = Stage.SETUP
                    return@launch
                }
            }
            status = "Recordings are ready."
            stage = Stage.SETUP
        }
    }

    fun startListener() {
        // A fresh A/B order for every listener: nobody can learn "A is always QVoice".
        qvoiceIsA = ListeningTest.qvoiceIsA(System.nanoTime(), sentences.size)
        answers.clear()
        repeat(sentences.size) { answers.add(ListeningTest.Answer()) }
        stage = Stage.LISTENING
    }

    fun play(index: Int, a: Boolean) {
        val isQVoice = if (a) qvoiceIsA[index] else !qvoiceIsA[index]
        viewModelScope.launch { player.play(recording(index, isQVoice)) }
    }

    fun answer(index: Int, value: ListeningTest.Answer) {
        answers[index] = value
    }

    fun finish() {
        player.stop()
        lastReport = ListeningTest.report(
            listener = listener,
            otherEngine = engines.firstOrNull { it.first == otherEngine }?.second ?: otherEngine,
            otherVoice = otherVoice?.name ?: "?",
            qvoiceVoice = qvoiceVoice?.name ?: "?",
            sentences = sentences,
            answers = answers.toList(),
            qvoiceIsA = qvoiceIsA,
        )
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                dir.mkdirs()
                reportsFile.appendText(lastReport + "\n----\n")
            }
        }
        stage = Stage.DONE
    }

    fun nextListener() {
        listener = ""
        stage = Stage.SETUP
    }

    fun allReports(): String = runCatching { reportsFile.readText() }.getOrDefault(lastReport)

    override fun onCleared() {
        player.stop()
        qvoice?.close()
        other?.close()
    }
}
