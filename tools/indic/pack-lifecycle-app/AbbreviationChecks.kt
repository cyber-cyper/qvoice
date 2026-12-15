/* GPL-3.0-or-later. Private abbreviation corpus. */
package com.riniso.qvoice.integrationcheck
import java.io.File
import org.json.JSONObject
import com.riniso.qvoice.research.indic.TamilNumberFrontend
import com.riniso.qvoice.research.indic.TamilAbbreviationFrontend
import com.riniso.qvoice.research.indic.TamilAbbreviationFixture
import com.riniso.qvoice.research.indic.TamilDocumentPlan

internal object AbbreviationChecks {
    fun run(access:PrivateModelAccess,directory:File):JSONObject = with(TamilAbbreviationFixture) {
        check(TamilNumberFrontend.normalize(TEXT)==EXPECTED)
        val plan=TamilDocumentPlan.plan(TEXT)
        check(plan.normalized==EXPECTED && plan.segments.size==2)
        for((key,spoken) in TamilAbbreviationFrontend.readings) {
            check(TamilNumberFrontend.normalize(key)==spoken)
            check(TamilDocumentPlan.plan(key).normalized==spoken)
        }
        for(raw in rejected) {
            check(runCatching{TamilNumberFrontend.normalize(raw)}.isFailure){"Accepted invalid abbreviation: $raw"}
            check(runCatching{TamilDocumentPlan.plan(raw)}.isFailure){"Accepted invalid abbreviation document: $raw"}
        }
        ReviewChecks.run(access,directory,TEXT,"abbreviation").put("rejected",rejected.size)
            .put("planned",plan.segments.size).put("dictionary_count",TamilAbbreviationFrontend.readings.size)
    }
}
