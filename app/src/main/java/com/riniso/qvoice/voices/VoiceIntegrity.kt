package com.riniso.qvoice.voices

import java.io.File
import java.io.IOException
import java.util.Properties

/** Cheap preflight, not an ONNX parser or a cryptographic integrity proof. */
internal object VoiceIntegrity {
    const val RECEIPT = ".qvoice-file-lengths"
    private const val MAX_RECEIPT_BYTES = 64L * 1024
    private val espeakFiles = listOf("phontab", "phonindex", "phondata", "intonations", "en_dict")

    fun espeakProblem(dir: File): String? = espeakFiles.firstOrNull {
        !File(dir, it).let { f -> f.isFile && f.length() > 0 && f.canRead() }
    }?.let { "missing or empty eSpeak data: $it" }

    private fun directories(m: VoiceManifest): Set<String> =
        (listOfNotNull(m.files.dictDir) + m.languageConfig.values.mapNotNull { it.dictDir }).toSet()

    private fun regularFiles(m: VoiceManifest): Set<String> {
        val f = m.files
        return (listOf(f.model) + listOfNotNull(f.tokens, f.voices, f.vocoder) + f.lexicons +
            f.ruleFsts + f.extra.values + m.languageConfig.values.flatMap { it.lexicons.orEmpty() + it.ruleFsts.orEmpty() } +
            if (m.espeakData == EspeakData.BUNDLED) espeakFiles.map { "espeak-ng-data/$it" } else emptyList()).toSet()
    }

    private fun roleProblem(m: VoiceManifest): String? {
        val f = m.files
        val missing = when (m.family) {
            VoiceFamily.KITTEN, VoiceFamily.KOKORO -> listOf("tokens" to f.tokens, "voices" to f.voices)
            VoiceFamily.VITS -> listOf("tokens" to f.tokens)
            VoiceFamily.MATCHA -> listOf("tokens" to f.tokens, "vocoder" to f.vocoder)
            VoiceFamily.SUPERTONIC -> listOf("duration_predictor", "text_encoder", "vector_estimator", "vocoder", "tts_json", "unicode_indexer", "voice_style").map { it to f.extra[it] }
            VoiceFamily.POCKET -> listOf("lm_flow", "lm_main", "encoder", "decoder", "text_conditioner", "vocab_json", "token_scores_json").map { it to f.extra[it] }
            VoiceFamily.INDIC_TINY -> listOf("vocoder" to f.vocoder) + listOf("text_encoder", "config").map { it to f.extra[it] }
            VoiceFamily.EVERYVOICE -> listOf("vocoder" to f.vocoder, "config" to f.extra["config"])
            VoiceFamily.PIPER_RULES -> listOf("config" to f.extra["config"])
            // Only `model`, the file naming its eSpeak NG voice (BasicVoices).
            VoiceFamily.ESPEAK -> emptyList()
        }.firstOrNull { it.second.isNullOrBlank() }
        return missing?.let { "manifest lacks role ${it.first}" }
    }

    private fun inside(dir: File, name: String): File? {
        val base = dir.canonicalFile
        val file = File(base, name)
        if (!file.canonicalPath.startsWith(base.path + File.separator)) return null
        return file
    }

    /** New installs get a length receipt; older installs remain compatible. */
    fun problem(dir: File, m: VoiceManifest, checkReceipt: Boolean = true): String? = try {
        inspect(dir, m, checkReceipt)
    } catch (e: Exception) {
        "voice integrity check failed: ${e.message}"
    }

    private fun inspect(dir: File, m: VoiceManifest, checkReceipt: Boolean): String? {
        roleProblem(m)?.let { return it }
        val names = regularFiles(m)
        for (name in names) {
            val file = inside(dir, name) ?: return "unsafe voice file: $name"
            if (!file.isFile || !file.canRead() || file.length() <= 0) return "missing, empty or unreadable voice file: $name"
        }
        for (name in directories(m)) {
            val file = inside(dir, name) ?: return "unsafe voice directory: $name"
            if (!file.isDirectory || file.listFiles().isNullOrEmpty()) return "missing or empty voice directory: $name"
        }
        if (checkReceipt) {
            val receipt = File(dir, RECEIPT)
            if (receipt.exists()) {
                if (!receipt.isFile || receipt.length() !in 1..MAX_RECEIPT_BYTES) return "invalid voice length receipt"
                val expected = Properties().apply { receipt.inputStream().use { load(it) } }
                if (expected.stringPropertyNames() != names) return "invalid voice length receipt entries"
                for (name in names) {
                    if (expected.getProperty(name)?.toLongOrNull() != File(dir, name).length()) return "voice file size changed: $name"
                }
            }
        }
        return null
    }

    fun record(dir: File, m: VoiceManifest) {
        problem(dir, m, checkReceipt = false)?.let { throw IOException(it) }
        val lengths = Properties()
        for (name in regularFiles(m)) lengths.setProperty(name, File(dir, name).length().toString())
        val receipt = File(dir, RECEIPT)
        receipt.outputStream().use { lengths.store(it, "QVoice file lengths; not content hashes") }
        if (receipt.length() > MAX_RECEIPT_BYTES) throw IOException("voice length receipt too large")
    }
}
