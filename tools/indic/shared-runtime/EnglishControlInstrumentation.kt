/* GPL-3.0-or-later. Private English-only control. */
package com.riniso.qvoice.indicprobe
import android.app.Activity
import android.app.Instrumentation
import android.os.Bundle
import android.os.Process
import org.json.JSONObject
import org.json.JSONArray

class EnglishControlInstrumentation: Instrumentation() {
    override fun onCreate(arguments: Bundle?) { super.onCreate(arguments); start() }
    override fun onStart() {
        val report=JSONObject().put("control_mode","CONTROL_MODE").put("process_id",Process.myPid())
        val result=Bundle()
        try {
            // CONTROL_INIT
            val rows=JSONArray()
            for (sid in 0..7) rows.put(EnglishControl.run(targetContext,sid,"english-$sid.wav"))
            rows.put(EnglishControl.run(targetContext,0,"english-repeat.wav"))
            report.put("english",rows).put("status","completed")
            result.putString("stream","\nQVOICE_INDIC_PROBE_COMPLETED\n$report\n")
            finish(Activity.RESULT_OK,result)
        } catch (t:Throwable) {
            report.put("status","failed").put("error",t.toString())
            result.putString("stream","\nQVOICE_INDIC_PROBE_FAILED\n$report\n")
            finish(Activity.RESULT_CANCELED,result)
        }
    }
}
