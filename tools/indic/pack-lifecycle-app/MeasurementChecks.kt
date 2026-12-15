/* GPL-3.0-or-later. Private measurement review corpus, not listening approval. */
package com.riniso.qvoice.integrationcheck
import java.io.File
import org.json.JSONObject
import com.riniso.qvoice.research.indic.TamilNumberFrontend
import com.riniso.qvoice.research.indic.TamilMeasurementFrontend
import com.riniso.qvoice.research.indic.TamilMeasurementFixture
import com.riniso.qvoice.research.indic.TamilDocumentPlan
internal object MeasurementChecks {
    fun run(access:PrivateModelAccess, directory:File):JSONObject = with(TamilMeasurementFixture) {
        check(TamilNumberFrontend.normalize(TEXT)==EXPECTED)
        val plan=TamilDocumentPlan.plan(TEXT)
        check(plan.normalized==EXPECTED && plan.segments.joinToString(" ")==EXPECTED && plan.segments.size==2)
        for (raw in rejected) {
            check(runCatching { TamilNumberFrontend.normalize(raw) }.isFailure) { "Accepted invalid measurement: $raw" }
            check(runCatching { TamilDocumentPlan.plan(raw) }.isFailure) { "Accepted invalid document measurement: $raw" }
        }
        for((symbol,spoken) in TamilMeasurementFrontend.units) check(TamilNumberFrontend.normalize("1 $symbol")=="ஒன்று $spoken")
        ReviewChecks.run(access,directory,TEXT,"measurement").put("rejected",rejected.size).put("planned",plan.segments.size).put("unit_count",TamilMeasurementFrontend.units.size)
    }
}
