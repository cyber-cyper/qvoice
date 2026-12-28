package com.riniso.qvoice.engine.arabic

import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import com.riniso.qvoice.engine.EngineLoadException
import com.riniso.qvoice.engine.OrtGraphs
import java.io.File

/**
 * libtashkeel (github.com/mush42/libtashkeel, MIT) on ONNX Runtime: the model
 * behind [ArabicVowels], 5 MB, part of the Arabic voice's pack. One thread:
 * a sentence takes a few milliseconds next to a second or so of speaking it.
 */
class ArabicVowelModel private constructor(private val graphs: OrtGraphs, private val session: OrtSession) : ArabicVowels.Model, AutoCloseable {

    override fun answers(letters: LongArray, marks: LongArray): IntArray {
        if (letters.isEmpty()) return IntArray(0)
        val n = letters.size.toLong()
        val scores = graphs.run(
            session,
            mapOf(
                "char_inputs" to { graphs.longs(letters, 1, n) },
                "diac_inputs" to { graphs.longs(marks, 1, n) },
                "input_lengths" to { graphs.longs(longArrayOf(n), 1) },
            ),
            listOf("logits"),
        ).getValue("logits")
        val count = ArabicVowels.ANSWER_COUNT
        check(scores.size == letters.size * count) { "${scores.size} scores for ${letters.size} letters" }
        return IntArray(letters.size) { at -> (0 until count).maxBy { scores[at * count + it] } }
    }

    override fun close() {
        runCatching { session.close() }
    }

    companion object {
        /** The manifest's name for the model's file. */
        const val FILE_ROLE = "vowels"

        fun load(file: File): ArabicVowelModel {
            if (!file.isFile) throw EngineLoadException("missing vowel model ${file.name}")
            try {
                val env = OrtEnvironment.getEnvironment()
                OrtSession.SessionOptions().use { opts ->
                    opts.setIntraOpNumThreads(1)
                    opts.setInterOpNumThreads(1)
                    return ArabicVowelModel(OrtGraphs(env), env.createSession(file.path, opts))
                }
            } catch (t: Throwable) {
                throw EngineLoadException("ONNX Runtime could not load ${file.name}: ${t.message ?: t.javaClass.simpleName}", t)
            }
        }
    }
}
