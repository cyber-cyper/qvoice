package com.riniso.qvoice.voices
import com.riniso.qvoice.catalog.CatalogEntry
import java.io.File
@Suppress("UNUSED_PARAMETER")
class ArchiveInstaller(private val paths:QVoicePaths, prepareSharedData:()->Unit, private val freeBytes:(File)->Long) {
 enum class Phase { VERIFYING, EXTRACTING }
 enum class Failure { CHECKSUM, NO_SPACE, CANCELLED, IO, CORRUPT }
 class InstallException(val failure:Failure, message:String):Exception(message)
 fun interface Progress { fun update(phase:Phase,done:Long,total:Long) }
 fun install(entry:CatalogEntry,archive:File,progress:Progress,isCancelled:()->Boolean):VoiceManifest { freeBytes(paths.filesDir); if (isCancelled()) throw InstallException(Failure.CANCELLED, "cancelled in verification stand-in"); error("Real archive installation is not supported in this focused harness") }
 companion object {const val SPACE_MARGIN:Long=64L*1024*1024}
}
@Suppress("UNUSED_PARAMETER")
object VoiceManifestJson {
 // Fixture-only serialization, used by the focused delete test. NOT JSON verification.
 private val fixtures = mutableMapOf<String, VoiceManifest>()
 fun toJson(manifest:VoiceManifest):String = "fixture-${fixtures.size}".also { fixtures[it] = manifest }
 fun parse(text:String):VoiceManifest = fixtures[text] ?: error("Unknown verification fixture")
}
