/* GPL-3.0-or-later. Private instrumentation evidence. */
package com.riniso.qvoice.integrationcheck
import org.json.JSONObject
import org.json.JSONArray

internal object CatalogueChecks {
    fun run(): JSONObject {
        val c = PrivatePackCatalogue
        c.selfCheck()
        val graphs = JSONObject()
        for ((name,pin) in c.pins()) graphs.put(name, JSONObject().put("bytes",pin.size).put("sha256",pin.sha256))
        val voices = JSONArray()
        for (v in c.voices()) voices.put(JSONObject().put("id",v.id).put("speaker",v.speaker))
        return JSONObject().put("schema",c.schema).put("pack_id",c.packId).put("revision",c.revision)
            .put("locale",c.language).put("sample_rate",c.sampleRate).put("runtime",c.runtime)
            .put("public_enabled",c.publicEnabled).put("graph_bytes",c.bytes).put("graphs",graphs)
            .put("voices",voices).put("unknown_identity_rejected",true)
    }
}
