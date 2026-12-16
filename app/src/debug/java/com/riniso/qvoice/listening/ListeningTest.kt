package com.riniso.qvoice.listening

import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.sqrt
import java.util.Random

/**
 * The blind listening test of roadmap R6 (debug builds only, D-065), without
 * Android types so it's unit-tested (src/testDebug).
 *
 * Each sentence is recorded once by QVoice and once by the other engine
 * (Google's Tamil voice). Each listener hears them as "A" and "B" in an order
 * drawn afresh for that listener, at the same loudness, and says which is
 * better (or the same) and whether either mispronounced something. Only the
 * report, after the listener has finished, says which was which.
 */
object ListeningTest {

    enum class Choice { A, SAME, B }

    data class Answer(val choice: Choice? = null, val aWrong: Boolean = false, val bWrong: Boolean = false)

    /** For each sentence, whether QVoice is "A" for this listener. Seeded, so a listener's order survives the screen being rebuilt. */
    fun qvoiceIsA(seed: Long, sentences: Int): BooleanArray {
        val r = Random(seed)
        return BooleanArray(sentences) { r.nextBoolean() }
    }

    data class Summary(
        val qvoice: Int,
        val other: Int,
        val same: Int,
        val unanswered: Int,
        val qvoiceWrong: Int,
        val otherWrong: Int,
    )

    fun summary(answers: List<Answer>, qvoiceIsA: BooleanArray): Summary {
        var q = 0; var o = 0; var s = 0; var u = 0; var qw = 0; var ow = 0
        answers.forEachIndexed { i, a ->
            val qa = qvoiceIsA[i]
            when (a.choice) {
                null -> u++
                Choice.SAME -> s++
                Choice.A -> if (qa) q++ else o++
                Choice.B -> if (qa) o++ else q++
            }
            if (if (qa) a.aWrong else a.bWrong) qw++
            if (if (qa) a.bWrong else a.aWrong) ow++
        }
        return Summary(q, o, s, u, qw, ow)
    }

    /** Plain text to send back: who listened, to what, and every answer with what A and B were. */
    fun report(
        listener: String,
        otherEngine: String,
        otherVoice: String,
        qvoiceVoice: String,
        sentences: List<String>,
        answers: List<Answer>,
        qvoiceIsA: BooleanArray,
    ): String = buildString {
        val s = summary(answers, qvoiceIsA)
        appendLine("QVoice listening test (roadmap R6)")
        appendLine("Listener: ${listener.ifBlank { "(no name)" }}")
        appendLine("QVoice voice: $qvoiceVoice")
        appendLine("Compared with: $otherEngine, voice $otherVoice")
        appendLine("Preferred QVoice: ${s.qvoice} · preferred the other: ${s.other} · same: ${s.same} · not answered: ${s.unanswered}")
        appendLine("Mispronounced: QVoice ${s.qvoiceWrong} · the other ${s.otherWrong}")
        appendLine()
        sentences.forEachIndexed { i, text ->
            val a = answers.getOrNull(i) ?: Answer()
            val qa = qvoiceIsA[i]
            val choice = when (a.choice) {
                null -> "-"
                Choice.SAME -> "same"
                Choice.A -> if (qa) "QVoice" else "other"
                Choice.B -> if (qa) "other" else "QVoice"
            }
            val wrong = listOfNotNull(
                "QVoice".takeIf { if (qa) a.aWrong else a.bWrong },
                "other".takeIf { if (qa) a.bWrong else a.aWrong },
            )
            append("${i + 1}. [A=${if (qa) "QVoice" else "other"}] better: $choice")
            if (wrong.isNotEmpty()) append(" · mispronounced: ${wrong.joinToString(", ")}")
            appendLine()
            appendLine("   $text")
        }
    }

    // ---- WAV (what TextToSpeech.synthesizeToFile writes) ----

    class Pcm(val sampleRate: Int, val samples: ShortArray)

    /** Mono or the first channel of 16-bit PCM WAV; null for anything else. */
    fun readWav(bytes: ByteArray): Pcm? {
        if (bytes.size < 12) return null
        val b = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        if (String(bytes, 0, 4, Charsets.US_ASCII) != "RIFF" || String(bytes, 8, 4, Charsets.US_ASCII) != "WAVE") return null
        var pos = 12
        var rate = 0
        var channels = 0
        var bits = 0
        while (pos + 8 <= bytes.size) {
            val id = String(bytes, pos, 4, Charsets.US_ASCII)
            val declared = b.getInt(pos + 4)
            val body = pos + 8
            // Some writers leave the data size at 0 or too big when streaming: read to the end then.
            val size = if (declared <= 0 || body + declared > bytes.size) bytes.size - body else declared
            when (id) {
                "fmt " -> {
                    if (size < 16 || b.getShort(body).toInt() != 1) return null
                    channels = b.getShort(body + 2).toInt()
                    rate = b.getInt(body + 4)
                    bits = b.getShort(body + 14).toInt()
                }
                "data" -> {
                    if (rate <= 0 || channels <= 0 || bits != 16) return null
                    val frames = size / (2 * channels)
                    return Pcm(rate, ShortArray(frames) { b.getShort(body + it * 2 * channels) })
                }
            }
            pos = body + size + (size and 1)
        }
        return null
    }

    /**
     * The gain that brings [samples] to [targetRms] (of full scale), lowered
     * if the loudest sample would clip. Equal loudness matters: listeners
     * prefer the louder of two otherwise equal voices.
     */
    fun gainFor(samples: ShortArray, targetRms: Double = 0.08, maxPeak: Double = 0.98): Float {
        if (samples.isEmpty()) return 1f
        var sum = 0.0
        var peak = 0
        for (s in samples) {
            val v = s.toInt()
            sum += v.toDouble() * v
            peak = maxOf(peak, abs(v))
        }
        val rms = sqrt(sum / samples.size) / 32768.0
        if (rms < 1e-6) return 1f
        var gain = targetRms / rms
        if (peak > 0) gain = minOf(gain, maxPeak * 32768.0 / peak)
        return gain.toFloat()
    }

    /** Ten Thirukkural couplets (public domain) and ten everyday sentences; the owner can replace them with QTune quotes. */
    val DEFAULT_SENTENCES: List<String> = listOf(
        "அகர முதல எழுத்தெல்லாம் ஆதி பகவன் முதற்றே உலகு.",
        "கற்க கசடறக் கற்பவை கற்றபின் நிற்க அதற்குத் தக.",
        "யாகாவா ராயினும் நாகாக்க காவாக்கால் சோகாப்பர் சொல்லிழுக்குப் பட்டு.",
        "அன்பின் வழியது உயிர்நிலை அஃதிலார்க்கு என்புதோல் போர்த்த உடம்பு.",
        "இனிய உளவாக இன்னாத கூறல் கனிஇருப்பக் காய்கவர்ந் தற்று.",
        "தீயவை தீய பயத்தலால் தீயவை தீயினும் அஞ்சப் படும்.",
        "உள்ளுவ தெல்லாம் உயர்வுள்ளல் மற்றது தள்ளினுந் தள்ளாமை நீர்த்து.",
        "எப்பொருள் யார்யார்வாய்க் கேட்பினும் அப்பொருள் மெய்ப்பொருள் காண்ப தறிவு.",
        "செல்வத்துட் செல்வஞ் செவிச்செல்வம் அச்செல்வம் செல்வத்து ளெல்லாந் தலை.",
        "தொட்டனைத் தூறும் மணற்கேணி மாந்தர்க்குக் கற்றனைத் தூறும் அறிவு.",
        "நாளை காலை 10 மணிக்கு டாக்டரை பார்க்க வேண்டும்.",
        "மின் கட்டணம் ₹1,250 செலுத்த கடைசி நாள் 20/12/2026.",
        "இன்று மாலை மழை பெய்யும் வாய்ப்பு அதிகம், குடை எடுத்துச் செல்லுங்கள்.",
        "அம்மாவுக்கு போன் செய்து பிறந்தநாள் வாழ்த்து சொல்.",
        "சென்னை ரயில் காலை 6:45 AM புறப்படும்.",
        "தினமும் முப்பது நிமிடம் நடப்பது உடலுக்கு நல்லது.",
        "பள்ளி கட்டணம் வெள்ளிக்கிழமைக்குள் கட்ட வேண்டும்.",
        "உங்கள் பொறுமைக்கு மிக்க நன்றி, விரைவில் பதில் அனுப்புகிறோம்.",
        "வெற்றி என்பது ஒரு நாளில் வருவதல்ல, தினமும் செய்யும் சிறு முயற்சிகளின் பலன்.",
        "மருந்தை உணவுக்குப் பின் இரவு 9 மணிக்கு எடுத்துக்கொள்ளுங்கள்.",
    )
}
