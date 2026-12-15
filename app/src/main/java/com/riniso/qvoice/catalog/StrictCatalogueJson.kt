package com.riniso.qvoice.catalog

import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction

/** Strict, bounded JSON subset reader for the remote trust boundary only. No coercion,
 * comments, duplicate keys, non-JSON whitespace or trailing documents. Numbers are
 * kept as lexical tokens so integer fields cannot silently round or truncate. */
internal object StrictCatalogueJson {
    const val MAX_BYTES = 1024 * 1024
    private const val MAX_DEPTH = 16
    private const val MAX_NODES = 100_000
    private const val MAX_STRING = 4096

    data class NumberToken(val text: String)

    fun parse(bytes: ByteArray): Any? {
        if (bytes.isEmpty() || bytes.size > MAX_BYTES) invalid("payload size")
        val text = try {
            Charsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString()
        } catch (_: java.nio.charset.CharacterCodingException) {
            invalid("invalid UTF-8")
        }
        return Parser(text).document()
    }

    private class Parser(private val s: String) {
        private var i = 0
        private var nodes = 0
        private fun ws() { while (i < s.length && s[i] in " \t\n\r") i++ }
        private fun take(c: Char): Boolean { ws(); return if (i < s.length && s[i] == c) { i++; true } else false }
        private fun expect(c: Char) { if (!take(c)) invalid("JSON syntax at offset $i") }
        fun document(): Any? {
            val v = value(0)
            ws()
            if (i != s.length) invalid("trailing JSON data")
            return v
        }
        private fun value(depth: Int): Any? {
            if (depth > MAX_DEPTH || ++nodes > MAX_NODES) invalid("JSON complexity")
            ws()
            return when (s.getOrNull(i)) {
                '{' -> {
                    i++
                    val out = linkedMapOf<String, Any?>()
                    if (!take('}')) {
                        do {
                            ws(); val key = string()
                            if (out.containsKey(key)) invalid("duplicate JSON key")
                            expect(':'); out[key] = value(depth + 1)
                        } while (take(','))
                        expect('}')
                    }
                    out
                }
                '[' -> {
                    i++
                    val out = arrayListOf<Any?>()
                    if (!take(']')) {
                        do { out.add(value(depth + 1)) } while (take(','))
                        expect(']')
                    }
                    out
                }
                '"' -> string()
                'n' -> literal("null", null)
                't' -> literal("true", true)
                'f' -> literal("false", false)
                '-', in '0'..'9' -> number()
                else -> invalid("JSON value at offset $i")
            }
        }
        private fun literal(token: String, result: Any?): Any? {
            if (!s.startsWith(token, i)) invalid("JSON literal")
            i += token.length
            return result
        }
        private fun number(): NumberToken {
            val start = i
            if (s.getOrNull(i) == '-') i++
            if (s.getOrNull(i) == '0') i++ else digits()
            if (s.getOrNull(i) == '.') { i++; digits() }
            if (s.getOrNull(i) == 'e' || s.getOrNull(i) == 'E') {
                i++
                if (s.getOrNull(i) == '+' || s.getOrNull(i) == '-') i++
                digits()
            }
            if (i - start > 64) invalid("number length")
            return NumberToken(s.substring(start, i))
        }
        private fun digits() {
            val start = i
            while (i < s.length && s[i] in '0'..'9') i++
            if (start == i) invalid("JSON number")
        }
        private fun string(): String {
            if (s.getOrNull(i++) != '"') invalid("JSON string")
            val b = StringBuilder()
            while (i < s.length) {
                val c = s[i++]
                if (c == '"') {
                    val result = b.toString()
                    var p = 0
                    while (p < result.length) {
                        val ch = result[p++]
                        if (ch.isHighSurrogate()) {
                            if (p >= result.length || !result[p++].isLowSurrogate()) invalid("unpaired surrogate")
                        } else if (ch.isLowSurrogate()) invalid("unpaired surrogate")
                    }
                    return result
                }
                if (c.code < 32) invalid("unescaped control")
                if (c != '\\') b.append(c) else {
                    b.append(when (s.getOrNull(i++)) {
                        '"' -> '"'; '\\' -> '\\'; '/' -> '/'; 'b' -> '\b'; 'f' -> '\u000c'; 'n' -> '\n'; 'r' -> '\r'; 't' -> '\t'
                        'u' -> {
                            if (i + 4 > s.length) invalid("unicode escape")
                            val hex = s.substring(i, i + 4)
                            if (hex.any { it !in "0123456789abcdefABCDEF" }) invalid("unicode escape")
                            i += 4; hex.toInt(16).toChar()
                        }
                        else -> invalid("JSON escape")
                    })
                }
                if (b.length > MAX_STRING) invalid("string length")
            }
            invalid("unterminated JSON string")
        }
    }
}

internal fun invalid(reason: String): Nothing = throw InvalidRemoteCatalogue(reason)
internal class InvalidRemoteCatalogue(message: String) : IllegalArgumentException(message)
