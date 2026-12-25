package com.riniso.qvoice.engine

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import java.nio.FloatBuffer
import java.nio.LongBuffer

/** Runs ONNX graphs with plain arrays in and out, for the voice families QVoice runs itself (D-063, D-074). */
class OrtGraphs(private val env: OrtEnvironment) {

    fun longs(a: LongArray, vararg shape: Long): OnnxTensor = OnnxTensor.createTensor(env, LongBuffer.wrap(a), shape)
    fun floats(a: FloatArray, vararg shape: Long): OnnxTensor = OnnxTensor.createTensor(env, FloatBuffer.wrap(a), shape)

    /** Runs [session], closing every tensor it made; the outputs are copied into plain arrays. */
    fun run(session: OrtSession, inputs: Map<String, () -> OnnxTensor>, outputs: List<String>): Map<String, FloatArray> {
        val tensors = LinkedHashMap<String, OnnxTensor>()
        try {
            for ((name, make) in inputs) tensors[name] = make()
            session.run(tensors).use { result ->
                return outputs.associateWith { name ->
                    val value = result.get(name).orElseThrow { IllegalStateException("graph has no output $name") } as OnnxTensor
                    val buffer = value.floatBuffer
                    FloatArray(buffer.remaining()).also { buffer.get(it) }
                }
            }
        } finally {
            tensors.values.forEach { it.close() }
        }
    }
}
