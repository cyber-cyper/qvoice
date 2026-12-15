/* GPL-3.0-or-later. Private real pack lifecycle checks, no production activation. */
package com.riniso.qvoice.integrationcheck

import android.content.Context
import java.io.File
import java.io.RandomAccessFile
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.json.JSONObject

internal object PackLifecycleChecks {
    private fun rejects(block: () -> Unit): Boolean = try { block(); false } catch (_: Exception) { true }
    fun busy(ctx: Context): Boolean {
        val s = PrivateTamilPack.store(File(ctx.filesDir,"private-packs"))
        fun blocked(block: () -> Unit): Boolean = try { block(); false } catch (_: PinnedPackStore.Busy) { true }
        // Must reject specifically for ownership, not just an invalid archive.
        return blocked { s.remove() } && blocked { s.repair(File(ctx.filesDir,"private-tamil-import.zip")) }
    }
    fun run(ctx: Context, order: String, incoming: File): JSONObject {
        val store=PrivateTamilPack.store(File(ctx.filesDir,"private-packs"))
        if (order=="java-first") {
            check(!incoming.exists()); store.installed()
            return JSONObject().put("persisted_after_repair",true)
        }
        val invalid=File.createTempFile("pack-repair-invalid-",".zip",ctx.cacheDir)
        try {
            ZipOutputStream(invalid.outputStream()).use { z -> z.putNextEntry(ZipEntry("bad.onnx")); z.write(1); z.closeEntry() }
            check(!store.repair(incoming)) // Valid installed pack is never replaced.
            val removed=store.remove(); check(removed && !store.exists())
            check(!store.remove() && rejects { store.installed() })
            check(store.install(incoming)); val dir=store.installed()
            val graph=File(dir,"text_encoder.onnx")
            RandomAccessFile(graph,"rw").use { f -> val first=f.read(); check(first>=0); f.seek(0); f.write(first xor 1); f.fd.sync() }
            check(rejects { store.installed() })
            check(rejects { store.repair(invalid) } && store.exists() && rejects { store.installed() })
            check(store.repair(incoming)); check(store.installed().listFiles()!!.sumOf { it.length() } == PrivateTamilPack.BYTES)
            return JSONObject().put("valid_repair_reused",true).put("removed",true).put("absent_rejected",true)
                .put("reinstalled",true).put("corruption_rejected",true).put("bad_repair_preserved",true)
                .put("repaired",true).put("verified_bytes",PrivateTamilPack.BYTES)
        } finally { check(invalid.delete()) }
    }
}
