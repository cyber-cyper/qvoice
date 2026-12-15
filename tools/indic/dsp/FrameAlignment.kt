/* GPL-3.0-or-later. Research only. Model-specific contract reviewed in 32B1C. */
package com.riniso.qvoice.research.indic

import kotlin.math.ceil
import kotlin.math.exp

/** Bounded duration expansion for the reviewed Indic Tiny model. Channel-major tensors. */
object FrameAlignment {
    data class Result(val durations: FloatArray, val frames: Int, val paddedFrames: Int,
                      val tokenForFrame: IntArray, val mask: FloatArray, val features: FloatArray)
    fun expand(logDurations: FloatArray, features: FloatArray, channels: Int,
               lengthScale: Float, maxFrames: Int = 5626): Result {
        val tokens = logDurations.size
        require(tokens in 1..2048 && channels in 1..100)
        require(features.size == channels * tokens && features.all { it.isFinite() })
        require(lengthScale.isFinite() && lengthScale in 0.1f..4f)
        require(maxFrames in 2..5626)
        var sum = 0.0
        val cumulative = FloatArray(tokens)
        val durations = FloatArray(tokens) { i ->
            require(logDurations[i].isFinite())
            val d = ceil(exp(logDurations[i].toDouble()).toFloat().toDouble()).toFloat() * lengthScale
            require(d.isFinite() && d >= 0f)
            sum += d.toDouble()
            require(sum <= maxFrames.toDouble() + 1.0) { "duration limit exceeded" }
            cumulative[i] = sum.toFloat()
            d
        }
        val frames = sum.toFloat().coerceAtLeast(1f).toInt()
        val padded = (frames + 1) and -2
        require(padded <= maxFrames)
        val path = IntArray(padded) { -1 }
        val mask = FloatArray(padded)
        val expanded = FloatArray(channels * padded)
        var token = 0
        for (frame in 0 until frames) {
            while (token < tokens && cumulative[token] <= frame.toFloat()) token++
            if (token == tokens) break
            path[frame] = token
            mask[frame] = 1f
            for (c in 0 until channels) expanded[c * padded + frame] = features[c * tokens + token]
        }
        return Result(durations, frames, padded, path, mask, expanded)
    }
}
