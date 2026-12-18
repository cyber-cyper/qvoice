package com.riniso.qvoice.settings

import com.riniso.qvoice.engine.Pronunciation
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * The user's pronunciation corrections (D-066), in one JSON file in
 * noBackupFilesDir: names of people and places can be personal, so they stay
 * on the phone, out of cloud backups, like the reader's text (D-050).
 *
 * The TTS service reads [entries], an in-memory snapshot, on its binder
 * threads (D-009: no disk on the hot path); changes write the file atomically
 * (temporary file, then rename) and swap the snapshot.
 */
class PronunciationStore(private val file: File) {

    @Volatile
    var entries: List<Pronunciation> = load()
        private set

    /** Adds or replaces the entry for the same word and language. Returns false when invalid or the list is full. */
    @Synchronized
    fun put(entry: Pronunciation): Boolean {
        val clean = entry.copy(word = entry.word.trim(), sayAs = entry.sayAs.trim(), language = entry.language?.trim()?.lowercase()?.ifEmpty { null })
        if (!valid(clean)) return false
        val rest = entries.filterNot { same(it, clean) }
        if (rest.size >= MAX_ENTRIES) return false
        save(rest + clean)
        return true
    }

    @Synchronized
    fun remove(entry: Pronunciation) {
        save(entries.filterNot { same(it, entry) })
    }

    private fun same(a: Pronunciation, b: Pronunciation) = a.word.equals(b.word, ignoreCase = true) && a.language == b.language

    private fun save(list: List<Pronunciation>) {
        file.parentFile?.mkdirs()
        val tmp = File(file.path + ".tmp")
        tmp.writeText(encode(list))
        if (!tmp.renameTo(file)) {
            file.delete()
            if (!tmp.renameTo(file)) throw java.io.IOException("could not save ${file.name}")
        }
        entries = list
    }

    private fun load(): List<Pronunciation> = runCatching { if (file.isFile) decode(file.readText()) else emptyList() }.getOrDefault(emptyList())

    companion object {
        const val MAX_ENTRIES = 500
        const val MAX_WORD = 100
        const val MAX_SAY_AS = 200

        fun valid(e: Pronunciation): Boolean =
            e.word.isNotBlank() && e.sayAs.isNotBlank() && e.word.length <= MAX_WORD && e.sayAs.length <= MAX_SAY_AS &&
                (e.language == null || e.language.matches(Regex("[a-z]{2,3}")))

        fun encode(list: List<Pronunciation>): String = JSONObject()
            .put("schema", 1)
            .put("entries", JSONArray().apply {
                for (e in list) put(JSONObject().put("word", e.word).put("sayAs", e.sayAs).put("language", e.language ?: "").put("matchCase", e.matchCase))
            })
            .toString(2)

        /** Entries that don't pass [valid] are dropped, not fatal: one bad line mustn't lose the rest. */
        fun decode(json: String): List<Pronunciation> {
            val a = JSONObject(json).optJSONArray("entries") ?: return emptyList()
            return (0 until a.length()).mapNotNull { i ->
                val o = a.optJSONObject(i) ?: return@mapNotNull null
                Pronunciation(
                    word = o.optString("word"),
                    sayAs = o.optString("sayAs"),
                    language = o.optString("language").ifEmpty { null },
                    matchCase = o.optBoolean("matchCase", false),
                ).takeIf(::valid)
            }.take(MAX_ENTRIES)
        }
    }
}
