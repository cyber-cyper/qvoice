/* GPL-3.0-or-later. Private shared-runtime experiment. */
package com.riniso.qvoice.indicprobe

// Candidate-only policy; never normalize the pinned asset name.
object EnglishAssetNames {
    // APK names contain only hex; exact eSpeak filenames are restored in private storage.
    fun assetPath(name: String): String = if (name.startsWith("espeak/"))
        "espeak-files/" + java.security.MessageDigest.getInstance("SHA-256")
            .digest(name.toByteArray(Charsets.UTF_8)).joinToString(""){ "%02x".format(it.toInt() and 255) }
        else name
    private val allowed = Regex("[A-Za-z0-9_.!+ -]+")
    private val device = Regex("(?:CON|PRN|AUX|NUL|COM[1-9]|LPT[1-9])(?:\\..*)?", RegexOption.IGNORE_CASE)
    fun safeComponent(n: String): Boolean = allowed.matches(n) && n !in setOf(".", "..") &&
        !n.startsWith(' ') && !n.endsWith(' ') && !n.endsWith('.') && !device.matches(n)
}

