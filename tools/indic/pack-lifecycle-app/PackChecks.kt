/* GPL-3.0-or-later. Private device test, not a user-facing install feature. */
package com.riniso.qvoice.integrationcheck

import android.content.Context
import android.os.SystemClock
import java.io.File
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.json.JSONObject

internal object PackChecks {
    private fun rejects(block: () -> Unit): Boolean = try { block(); false } catch (_: Exception) { true }
    fun run(ctx: Context, order: String): JSONObject {
        val start=SystemClock.elapsedRealtimeNanos()
        val parent=File(ctx.filesDir,"private-packs")
        val store=PrivateTamilPack.store(parent)
        val before=store.exists()
        val absent=Files.createTempDirectory(ctx.cacheDir.toPath(),"pack-absent-").toFile()
        try { check(rejects { PrivateTamilPack.store(absent).installed() }) } finally { check(absent.deleteRecursively()) }
        val incoming=File(ctx.filesDir,"private-tamil-import.zip")
        val invalid=File.createTempFile("pack-invalid-",".zip",ctx.cacheDir)
        try {
            ZipOutputStream(invalid.outputStream()).use { z -> z.putNextEntry(ZipEntry("../unexpected.onnx")); z.write(1); z.closeEntry() }
            check(rejects { store.install(invalid) })
            check(store.exists()==before)
            var startupRepaired=false
            val installedNow=if(order=="english-first") {
                check(incoming.isFile)
                if (before) { startupRepaired=store.repair(incoming); false }
                else store.install(incoming)
            } else { check(before && !incoming.exists()); false }
            check(installedNow == !before)
            val lifecycle=PackLifecycleChecks.run(ctx,order,incoming)
            if(order=="english-first") check(incoming.delete())
            val dir=store.installed()
            check(rejects { store.install(invalid) })
            check(store.installed()==dir)
            check(checkNotNull(dir.listFiles()).sumOf { it.length() }==PrivateTamilPack.BYTES)
            return JSONObject().put("installed_before",before).put("installed_now",installedNow)
                .put("missing_rejected",true).put("invalid_rejected",true).put("installed_preserved",true)
                .put("startup_repaired",startupRepaired).put("pack_lifecycle",lifecycle).put("verified_graphs",3).put("installed_bytes",PrivateTamilPack.BYTES)
                .put("elapsed_ms",(SystemClock.elapsedRealtimeNanos()-start)/1e6)
        } finally { check(invalid.delete()) }
    }
}
