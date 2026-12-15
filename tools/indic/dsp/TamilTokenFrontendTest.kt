package com.riniso.qvoice.research.indic

import java.io.File

fun main(args: Array<String>) {
    var cases = 0
    for (line in File(args.single()).readLines(Charsets.UTF_8)) {
        val fields = line.split('\t'); check(fields.size == 3)
        val chunks = TamilTokenFrontend.encodeNormalized(fields[0]); val texts = fields[1].split('|')
        val ids = fields[2].split('|').map { s -> s.split(',').map(String::toLong).toLongArray() }
        check(chunks.size == texts.size && chunks.size == ids.size)
        for (i in chunks.indices) {
            check(chunks[i].text == texts[i]); check(chunks[i].tokens.contentEquals(ids[i])) { "token mismatch: ${chunks[i].text}" }
        }
        cases++
    }
    val rejected = listOf("", " ", "10 மணிக்கு", "₹500", "hello", "வணக்கம் 😀", "வணக்கம்\nநன்றி", " வணக்கம்", "வணக்கம்  நன்றி", "!", "வணக்கம்! !", "க".repeat(251), "க".repeat(1001), "க\u0bc6\u0bbe", "\uD800", "க\u200d", (1..17).joinToString(" "){"நன்றி!"})
    for (s in rejected) check(runCatching { TamilTokenFrontend.encodeNormalized(s) }.exceptionOrNull() is IllegalArgumentException) { "should reject: $s" }
    println("$cases reference input cases and ${rejected.size} rejection checks passed")
}
