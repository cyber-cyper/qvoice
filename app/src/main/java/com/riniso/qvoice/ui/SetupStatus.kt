package com.riniso.qvoice.ui

enum class EngineState { CONNECTING, READY, FAILED }

internal enum class SetupStatus { CONNECTING, FAILED, DEFAULT, NOT_DEFAULT, UNKNOWN }

internal fun setupStatus(engine: EngineState, preferred: Boolean?): SetupStatus = when (engine) {
    EngineState.CONNECTING -> SetupStatus.CONNECTING
    EngineState.FAILED -> SetupStatus.FAILED
    EngineState.READY -> when (preferred) {
        true -> SetupStatus.DEFAULT
        false -> SetupStatus.NOT_DEFAULT
        null -> SetupStatus.UNKNOWN
    }
}

/** A failed preference lookup is not proof that a different engine is selected. */
internal fun preferredEngineStatus(reported: String?, ownPackage: String): Boolean? =
    reported?.takeIf { it.isNotBlank() }?.let { it == ownPackage }
