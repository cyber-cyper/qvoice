/* GPL-3.0-or-later. Private scoped native sessions; never a public model interface. */
package com.riniso.qvoice.integrationcheck
import com.riniso.qvoice.engine.SpeechModel
internal interface DocumentSessionModel : SpeechModel {
    val sessionOpens: Int
    fun <T> withDocumentSession(block: () -> T): T
}
