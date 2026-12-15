/* GPL-3.0-or-later. Isolated research, not an Android engine. */
package com.riniso.qvoice.research.indic

object FlowMath {
    fun step(state: FloatArray, velocity: FloatArray, dt: Float = .25f): FloatArray {
        require(state.isNotEmpty() && state.size <= 562600 && state.size == velocity.size)
        require(dt.isFinite() && dt > 0f && dt <= 1f)
        return FloatArray(state.size) { i ->
            require(state[i].isFinite() && velocity[i].isFinite())
            (state[i] + dt * velocity[i]).also { require(it.isFinite()) }
        }
    }
    fun mel(state: FloatArray, frames: Int, padded: Int): FloatArray {
        require(frames in 2..padded && padded in 2..5626 && padded % 2 == 0 && state.size == 100*padded)
        require(state.all { it.isFinite() })
        return FloatArray(100*frames) { i ->
            (state[(i/frames)*padded+i%frames]*2.3162229296031733f-2.4862446149917647f).also { require(it.isFinite()) }
        }
    }
}
