package com.riniso.qvoice.download

/** One irreversible cancellation token per start. Short scheduler operations
 * are ordered with stop/start; never hold this monitor during installation. */
internal class InstallJobSessions {
    class Session internal constructor()

    @Volatile private var active: Session? = null

    @Synchronized fun start(): Session = Session().also { active = it }
    @Synchronized fun stop() { active = null }
    fun isCurrent(session: Session): Boolean = active === session

    @Synchronized fun <T> whileCurrent(session: Session, action: () -> T): T? =
        if (active === session) action() else null

    /** Retire only the calling generation, not a replacement. */
    @Synchronized fun finish(session: Session, action: () -> Unit = {}) {
        if (active !== session) return
        active = null
        action()
    }
}
