package com.riniso.qvoice.reader

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReaderLaunchPolicyTest {
    @Test fun legacyContinueNeverAuthorizesPlayback() {
        for (fresh in listOf(true, false)) {
            assertEquals(ReaderLaunchPolicy.Route.OPEN, ReaderLaunchPolicy.route("com.riniso.qvoice.action.CONTINUE_READING", fresh))
        }
    }

    @Test fun clipboardShortcutOnlyOffersConfirmation() {
        assertEquals(ReaderLaunchPolicy.Route.OFFER_CLIPBOARD, ReaderLaunchPolicy.route(ReaderLaunchPolicy.ACTION_READ_CLIPBOARD, true))
        assertEquals(ReaderLaunchPolicy.Route.OPEN, ReaderLaunchPolicy.route(ReaderLaunchPolicy.ACTION_READ_CLIPBOARD, false))
    }

    @Test fun sharesRemainSupportedOnBothLaunchPaths() {
        for (fresh in listOf(true, false)) {
            for (action in listOf("android.intent.action.SEND", "android.intent.action.PROCESS_TEXT")) {
                assertEquals(ReaderLaunchPolicy.Route.SHARE, ReaderLaunchPolicy.route(action, fresh))
            }
        }
    }

    @Test fun bareAndUnknownActionsOnlyOpen() {
        for (fresh in listOf(true, false)) {
            for (action in listOf(null, "android.intent.action.VIEW", "unknown", "android.intent.action.SEND_MULTIPLE")) {
                assertEquals(ReaderLaunchPolicy.Route.OPEN, ReaderLaunchPolicy.route(action, fresh))
            }
        }
    }

    @Test fun consentRequiresAllThreeConditions() {
        assertTrue(ReaderLaunchPolicy.canConfirmClipboard(pending = true, focused = true, locked = false))
        for (pending in listOf(true, false)) {
            for (focused in listOf(true, false)) {
                for (locked in listOf(true, false)) {
                    if (!pending || !focused || locked) {
                        assertFalse(ReaderLaunchPolicy.canConfirmClipboard(pending, focused, locked))
                    }
                }
            }
        }
    }
}
