package com.riniso.qvoice.reader

/** Public reader intents are navigation or supplied content, never authority to read private data. */
object ReaderLaunchPolicy {
    const val ACTION_READ_CLIPBOARD = "com.riniso.qvoice.action.READ_CLIPBOARD"

    enum class Route { SHARE, OFFER_CLIPBOARD, OPEN }

    fun route(action: String?, fresh: Boolean): Route = when (action) {
        "android.intent.action.SEND", "android.intent.action.PROCESS_TEXT" -> Route.SHARE
        ACTION_READ_CLIPBOARD -> if (fresh) Route.OFFER_CLIPBOARD else Route.OPEN
        // Includes the legacy CONTINUE_READING action, bare notification and unknown actions.
        else -> Route.OPEN
    }

    /** Only a current, deliberate reader UI confirmation can authorize clipboard access. */
    fun canConfirmClipboard(pending: Boolean, focused: Boolean, locked: Boolean): Boolean =
        pending && focused && !locked
}
