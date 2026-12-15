/* GPL-3.0-or-later. Private INR listening corpus, not pronunciation approval. */
package com.riniso.qvoice.integrationcheck
import java.io.File
import org.json.JSONObject
import com.riniso.qvoice.research.indic.TamilNumberFrontend
import com.riniso.qvoice.research.indic.TamilFinanceFixture
import com.riniso.qvoice.research.indic.TamilDocumentPlan
internal object FinanceChecks {
    fun run(access:PrivateModelAccess,directory:File):JSONObject = with(TamilFinanceFixture) {
        check(TamilNumberFrontend.normalize(TEXT)==EXPECTED)
        val plan=TamilDocumentPlan.plan(TEXT)
        check(plan.normalized==EXPECTED && plan.segments.size==2)
        for(raw in rejected){
            check(runCatching{TamilNumberFrontend.normalize(raw)}.isFailure){"Accepted invalid finance: $raw"}
            check(runCatching{TamilDocumentPlan.plan(raw)}.isFailure){"Accepted invalid finance document: $raw"}
        }
        ReviewChecks.run(access,directory,TEXT,"finance").put("rejected",rejected.size).put("planned",plan.segments.size)
    }
}
