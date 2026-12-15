/* GPL-3.0-or-later. Compiled-in private catalogue; no external trust or public activation. */
package com.riniso.qvoice.integrationcheck

internal object PrivatePackCatalogue {
    const val schema = 1
    const val packId = "qvoice-ta-in-research"
    const val revision = 1
    const val language = "ta-IN"
    const val sampleRate = 24000
    const val runtime = "1.28.2"
    const val publicEnabled = false
    const val bytes = 91006423L
    data class Voice(val id: String, val speaker: Int)
    private val voices = listOf(Voice("ta-in-research-female", 0), Voice("ta-in-research-male", 1))
    fun voices(): List<Voice> = voices.toList()
    fun resolve(id: String, requestedRevision: Int, locale: String, voiceId: String): Voice {
        require(id == packId && requestedRevision == revision && locale == language) { "Unknown pack identity or revision" }
        return voices.singleOrNull { it.id == voiceId } ?: throw IllegalArgumentException("Unknown private voice")
    }
    fun pins(): Map<String, PinnedPackStore.Pin> = mapOf(
        "text_encoder.onnx" to PinnedPackStore.Pin(17687134L,"913df02b6f584c6725ee74c955d7c55544ae5aab62bf66e3f8eb422612f41b67"),
        "flow_decoder.onnx" to PinnedPackStore.Pin(19169253L,"0cd773b1069dae3a79b9925026a9529a2bb2c4277f219ff76d469a7fcab1eabe"),
        "vocoder.onnx" to PinnedPackStore.Pin(54150036L,"44d36238a761750447038895ab194e2378f6f4ba2c2d089a4766fa52810ef353")
    )
    fun selfCheck() {
        check(schema == 1 && !publicEnabled && pins().values.sumOf { it.size } == bytes)
        check(voices.map { it.id }.distinct().size == voices.size && voices.map { it.speaker } == listOf(0,1))
        for (v in voices) check(resolve(packId, revision, language, v.id) == v)
        fun rejected(id: String, rev: Int, loc: String, voice: String) = try {
            resolve(id, rev, loc, voice); false
        } catch (_: IllegalArgumentException) { true }
        check(rejected("unknown", revision, language, voices[0].id))
        check(rejected(packId, 0, language, voices[0].id))
        check(rejected(packId, revision + 1, language, voices[0].id))
        check(rejected(packId, revision, "ml-IN", voices[0].id))
        check(rejected(packId, revision, language, "unknown"))
    }
}
