package com.riniso.qvoice.settings

import com.riniso.qvoice.engine.Pronunciation
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class PronunciationStoreTest {
    private val dir: File = Files.createTempDirectory("pron").toFile()
    private val file = File(dir, "p/corrections.json")

    @After fun cleanup() { dir.deleteRecursively() }

    @Test
    fun entriesSurviveARestartAndReplaceBySameWordAndLanguage() {
        val store = PronunciationStore(file)
        assertTrue(store.put(Pronunciation(" Nguyen ", "Win")))
        assertTrue(store.put(Pronunciation("Bank", "பேங்க்", language = "TA")))
        assertTrue(store.put(Pronunciation("nguyen", "Nwin")))
        val again = PronunciationStore(file)
        assertEquals(listOf("Bank" to "பேங்க்", "nguyen" to "Nwin"), again.entries.map { it.word to it.sayAs })
        assertEquals("ta", again.entries.first().language)
    }

    @Test
    fun invalidEntriesAreRefusedAndRemoveWorks() {
        val store = PronunciationStore(file)
        assertFalse(store.put(Pronunciation("", "x")))
        assertFalse(store.put(Pronunciation("x", "")))
        assertFalse(store.put(Pronunciation("x", "y", language = "tamil")))
        assertTrue(store.put(Pronunciation("x", "y")))
        store.remove(Pronunciation("X", "anything"))
        assertTrue(PronunciationStore(file).entries.isEmpty())
    }

    @Test
    fun aDamagedFileLosesOnlyItsBadEntries() {
        file.parentFile!!.mkdirs()
        file.writeText("""{"schema":1,"entries":[{"word":"ok","sayAs":"okay"},{"word":"","sayAs":"bad"},"junk"]}""")
        assertEquals(listOf("ok"), PronunciationStore(file).entries.map { it.word })
        file.writeText("not json")
        assertTrue(PronunciationStore(file).entries.isEmpty())
    }
}
