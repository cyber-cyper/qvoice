/* GPL-3.0-or-later. Private calendar review corpus, not listening approval. */
package com.riniso.qvoice.integrationcheck
import java.io.File
import org.json.JSONObject
import com.riniso.qvoice.research.indic.TamilNumberFrontend
import com.riniso.qvoice.research.indic.TamilCalendarFixture
import com.riniso.qvoice.research.indic.TamilDocumentPlan
internal object CalendarChecks {
    fun run(access:PrivateModelAccess, directory:File):JSONObject = with(TamilCalendarFixture) {
        check(TamilNumberFrontend.normalize(TEXT)==EXPECTED)
        val plan=TamilDocumentPlan.plan(TEXT)
        check(plan.normalized==EXPECTED && plan.segments.joinToString(" ")==EXPECTED)
        for (raw in rejected) {
            check(runCatching { TamilNumberFrontend.normalize(raw) }.isFailure) { "Accepted invalid calendar: $raw" }
            check(runCatching { TamilDocumentPlan.plan(raw) }.isFailure) { "Accepted invalid document calendar: $raw" }
        }
        check(TamilNumberFrontend.normalize("2000-02-29").contains("பிப்ரவரி"))
        ReviewChecks.run(access,directory,TEXT,"calendar").put("rejected",rejected.size).put("planned",plan.segments.size)
    }
}
