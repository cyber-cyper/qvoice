package com.riniso.qvoice.voices

import java.io.File
import java.io.IOException

/**
 * Adds a Basic voice (D-070): writes its folder (the file naming its eSpeak
 * NG voice, the length receipt, the manifest last) in staging and swaps it
 * into place, exactly as a downloaded voice is installed. Nothing to
 * download or unpack, so it takes milliseconds, but it is still disk I/O:
 * call it off the main thread.
 */
class BasicVoiceInstaller(private val paths: QVoicePaths) {

    /** @throws IOException if the folder can't be written (storage full, for example). */
    fun install(language: BasicVoices.BasicLanguage): VoiceManifest {
        val manifest = BasicVoices.manifest(language)
        synchronized(paths.installLock) {
            val staging = paths.newStagingDir(manifest.id)
            try {
                File(staging, BasicVoices.MODEL_FILE).writeText(language.identifier + "\n")
                VoiceIntegrity.record(staging, manifest)
                // Manifest last: its presence is what marks the install complete.
                File(staging, VoiceManifest.FILE_NAME).writeText(VoiceManifestJson.toJson(manifest))
                swapIntoPlace(staging, paths.voiceDir(manifest.id), paths.stagingRoot)
            } catch (e: IOException) {
                staging.deleteRecursively()
                throw e
            }
        }
        return manifest
    }
}
