package com.riniso.qvoice.engine

import com.riniso.qvoice.reader.ReaderText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class TextRangeTest {
    private fun source(raw: String, chunk: TextChunker.Chunk) = raw.substring(chunk.range.start, chunk.range.endExclusive)

    @Test fun repeatedSentencesAndWhitespace() {
        val raw = "  Hello\t  there.\r\n Hello  there.  "
        val chunks = TextChunker.sentencesWithRanges(raw)
        assertEquals(listOf("Hello there.", "Hello there."), chunks.map { it.text })
        assertEquals(listOf("Hello\t  there.", "Hello  there."), chunks.map { source(raw, it) })
        assertEquals(raw.indexOf("Hello"), chunks[0].range.start)
        assertEquals(raw.lastIndexOf("Hello"), chunks[1].range.start)
    }

    @Test fun openingClauseHasOriginalOffsets() {
        val raw = "\tThis is   QVoice,  a natural-sounding voice that works offline.  "
        val chunks = TextChunker.splitWithRanges(raw)
        assertEquals(listOf("This is QVoice,", "a natural-sounding voice that works offline."), chunks.map { it.text })
        assertEquals("This is   QVoice,", source(raw, chunks[0]))
        assertEquals("a natural-sounding voice that works offline.", source(raw, chunks[1]))
    }

    @Test fun packedSpanIncludesOriginalLineBreaks() {
        val raw = "  One.\r\n Two.\t Three.  "
        val chunk = TextChunker.groupWithRanges(raw, 80).single()
        assertEquals("One. Two. Three.", chunk.text)
        assertEquals("One.\r\n Two.\t Three.", source(raw, chunk))
    }

    @Test fun indicCombiningMarksAndCjkOffsets() {
        val raw = "  வணக்கம்!\n नमस्ते।  आप कैसे हैं?\n 你好。今天天气很好！"
        val chunks = TextChunker.sentencesWithRanges(raw)
        assertEquals(listOf("வணக்கம்!", "नमस्ते।", "आप कैसे हैं?", "你好。", "今天天气很好！"), chunks.map { it.text })
        assertEquals(chunks.map { it.text }, chunks.map { source(raw, it) })
    }

    @Test fun supplementaryCharactersNeverSplit() {
        val raw = "  " + "😀".repeat(30) + "  "
        val chunks = TextChunker.splitWithRanges(raw, 21)
        assertEquals(raw.trim(), chunks.joinToString("") { source(raw, it) })
        for (chunk in chunks) {
            assertFalse(chunk.text.first().isLowSurrogate())
            assertFalse(chunk.text.last().isHighSurrogate())
            assertEquals(chunk.text, source(raw, chunk))
        }
    }

    @Test fun hardSplitCombiningTextRetainsAllCodeUnits() {
        val raw = "e\u0301".repeat(60) + "வணக்கம்".repeat(8)
        val chunks = TextChunker.splitWithRanges(raw, 21)
        assertEquals(raw, chunks.joinToString("") { source(raw, it) })
        assertEquals(raw, chunks.joinToString("") { it.text })
    }

    @Test fun whitespaceOnlyHasNoSpeechRange() {
        assertTrue(TextChunker.splitWithRanges("\t\r\n  ").isEmpty())
        assertTrue(TextChunker.groupWithRanges("\u00a0 ", 20).isEmpty())
    }

    @Test fun readerUsesOriginalOffsetsRatherThanNormalisedSearch() {
        val raw = "  Hello\t there.\n Hello  there. "
        val parts = ReaderText.sentenceRanges(raw).map { raw.substring(it.first, it.last + 1) }
        assertEquals(listOf("Hello\t there.", "Hello  there."), parts)
    }

    @Test fun randomRangesCoverAllNonWhitespaceInOrder() {
        val random = Random(28)
        val words = listOf("hello", "Dr.", "வணக்கம்", "नमस्ते", "😀", "你好。", "e\u0301", "End!")
        val gaps = listOf(" ", "\t", "\r\n", "   ")
        repeat(250) {
            val raw = buildString {
                repeat(random.nextInt(1, 150)) { append(gaps.random(random)); append(words.random(random)) }
                append("  ")
            }
            for (chunks in listOf(TextChunker.splitWithRanges(raw, 31), TextChunker.groupWithRanges(raw, 31))) {
                var last = 0
                for (chunk in chunks) {
                    assertTrue(chunk.range.start >= last)
                    assertTrue(chunk.range.endExclusive <= raw.length)
                    assertTrue(chunk.text.length <= 31)
                    assertTrue(raw.substring(last, chunk.range.start).all { it.isWhitespace() })
                    assertEquals(source(raw, chunk).filterNot { it.isWhitespace() }, chunk.text.filterNot { it.isWhitespace() })
                    last = chunk.range.endExclusive
                }
                assertTrue(raw.substring(last).all { it.isWhitespace() })
            }
        }
    }

    @Test fun readAheadPreservesRangesAndRepeatedNativeBuffers() {
        val a = TextChunker.SourceRange(0, 5)
        val b = TextChunker.SourceRange(9, 20)
        val packets = listOf(SpeechAudioChunk(floatArrayOf(1f), a), SpeechAudioChunk(floatArrayOf(2f, 3f), a), SpeechAudioChunk(floatArrayOf(4f), b), SpeechAudioChunk(floatArrayOf(5f), null))
        val seen = mutableListOf<SpeechAudioChunk>()
        val result = ReadAhead(2).runWithRanges(
            produce = { sink -> packets.forEach { assertTrue(sink(it)) } },
            consume = { seen += it; true },
        )
        assertEquals(packets, seen)
        assertEquals(5L, result.samples)
        assertFalse(result.cancelled)
    }

    @Test fun readAheadCancellationDoesNotPublishLaterRange() {
        val seen = mutableListOf<TextChunker.SourceRange?>()
        val first = TextChunker.SourceRange(0, 1)
        val result = ReadAhead(2).runWithRanges(
            produce = { sink -> for (i in 0 until 30) if (!sink(SpeechAudioChunk(floatArrayOf(1f), TextChunker.SourceRange(i, i + 1)))) break },
            consume = { seen += it.sourceRange; false },
        )
        assertEquals(listOf(first), seen)
        assertTrue(result.cancelled)
    }
}
