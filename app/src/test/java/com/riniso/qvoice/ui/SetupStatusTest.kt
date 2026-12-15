package com.riniso.qvoice.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class SetupStatusTest {
    @Test fun connectingTakesPrecedenceOverStalePreference() {
        for (preferred in listOf(true, false, null)) {
            assertEquals(SetupStatus.CONNECTING, setupStatus(EngineState.CONNECTING, preferred))
        }
    }
    @Test fun failedTakesPrecedenceOverStalePreference() {
        for (preferred in listOf(true, false, null)) {
            assertEquals(SetupStatus.FAILED, setupStatus(EngineState.FAILED, preferred))
        }
    }
    @Test fun readyAndDefault() = assertEquals(SetupStatus.DEFAULT, setupStatus(EngineState.READY, true))
    @Test fun readyAndNotDefault() = assertEquals(SetupStatus.NOT_DEFAULT, setupStatus(EngineState.READY, false))
    @Test fun readyAndUnknown() = assertEquals(SetupStatus.UNKNOWN, setupStatus(EngineState.READY, null))
    @Test fun missingPreferenceRemainsUnknown() {
        for (reported in listOf(null, "", "   ")) {
            assertEquals(null, preferredEngineStatus(reported, "com.riniso.qvoice"))
        }
    }
    @Test fun ownPackageIsDefault() {
        assertEquals(true, preferredEngineStatus("com.riniso.qvoice", "com.riniso.qvoice"))
        assertEquals(true, preferredEngineStatus("com.riniso.qvoice.debug", "com.riniso.qvoice.debug"))
    }
    @Test fun debugAndReleaseRemainSeparate() {
        assertEquals(false, preferredEngineStatus("com.riniso.qvoice", "com.riniso.qvoice.debug"))
        assertEquals(false, preferredEngineStatus("com.riniso.qvoice.debug", "com.riniso.qvoice"))
        assertEquals(false, preferredEngineStatus("other.engine", "com.riniso.qvoice"))
    }
}
