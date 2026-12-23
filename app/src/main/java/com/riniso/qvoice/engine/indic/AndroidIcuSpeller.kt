package com.riniso.qvoice.engine.indic

import android.icu.text.MessageFormat
import android.icu.util.ULocale
import java.util.concurrent.ConcurrentHashMap

/**
 * [NumberSpeller] on Android's own ICU (API 24+), D-068. ICU's
 * RuleBasedNumberFormat isn't public on Android, but MessageFormat's
 * "spellout" argument type is, and it runs the same CLDR spell-out rules.
 * Which languages have rules depends on the phone's Android version (newer
 * ICU, more languages); SpelledRules checks the words before using them.
 */
object AndroidIcuSpeller : NumberSpeller {

    private class Format(val format: MessageFormat)

    // One formatter per language. MessageFormat isn't thread-safe, hence
    // the lock on each; requests for one voice come one at a time anyway.
    private val formats = ConcurrentHashMap<String, Format>()

    private fun format(language: String): Format =
        formats.getOrPut(language) { Format(MessageFormat("{0,spellout}", ULocale(language))) }

    override fun spell(language: String, value: Long): String? = run(language, value)

    override fun spell(language: String, value: Double): String? = run(language, value)

    private fun run(language: String, value: Number): String? = try {
        val f = format(language)
        synchronized(f) { f.format.format(arrayOf<Any>(value)) }
    } catch (_: RuntimeException) {
        // An ICU without spell-out data for this language, or a broken one:
        // no words, and the pack reads without numbers rather than failing.
        null
    }
}
