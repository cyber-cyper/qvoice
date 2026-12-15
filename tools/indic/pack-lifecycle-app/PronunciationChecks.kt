/* GPL-3.0-or-later. Private pronunciation dictionary corpus. */
package com.riniso.qvoice.integrationcheck
import java.io.File
import org.json.JSONObject
import com.riniso.qvoice.research.indic.TamilNumberFrontend
import com.riniso.qvoice.research.indic.TamilPronunciationFrontend
import com.riniso.qvoice.research.indic.TamilPronunciationFixture
import com.riniso.qvoice.research.indic.TamilDocumentPlan

internal object PronunciationChecks {
    fun run(access:PrivateModelAccess,directory:File):JSONObject = with(TamilPronunciationFixture) {
        check(TamilNumberFrontend.normalize(TEXT)==EXPECTED)
        val plan=TamilDocumentPlan.plan(TEXT)
        check(plan.normalized==EXPECTED && plan.segments.size==1)
        for((key,spoken) in TamilPronunciationFrontend.loanwords) {
            check(TamilNumberFrontend.normalize(key)==spoken)
            check(TamilDocumentPlan.plan(key).normalized==spoken)
        }
        for(raw in rejected) {
            check(runCatching{TamilNumberFrontend.normalize(raw)}.isFailure){"Accepted invalid pronunciation: $raw"}
            check(runCatching{TamilDocumentPlan.plan(raw)}.isFailure){"Accepted invalid pronunciation document: $raw"}
        }
        ReviewChecks.run(access,directory,TEXT,"pronunciation").put("rejected",rejected.size)
            .put("planned",plan.segments.size).put("dictionary_count",TamilPronunciationFrontend.size).put("dictionary_revision",TamilPronunciationFrontend.REVISION)
    }
}
