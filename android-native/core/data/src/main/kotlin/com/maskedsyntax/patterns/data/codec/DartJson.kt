package com.maskedsyntax.patterns.data.codec

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.math.BigDecimal

/**
 * JSON text the way Dart's `jsonDecode` / `jsonEncode` read and write it, so values the
 * Flutter app stored are written back byte for byte. Objects keep their key order.
 */
object DartJson {

    fun parse(text: String): JsonElement = Json.parseToJsonElement(text)

    /** Dart's `jsonEncode`: compact, keys in order, only `"`, `\` and control characters escaped. */
    fun encode(value: JsonElement): String = StringBuilder().also { write(value, it) }.toString()

    /** Dart's `String.trim()`, which trims a few more characters than Kotlin's. */
    fun trim(s: String): String = s.trim(::isDartWhitespace)

    private fun isDartWhitespace(c: Char): Boolean = when (c.code) {
        in 0x09..0x0D, 0x20, 0x85, 0xA0, 0x1680, in 0x2000..0x200A,
        0x2028, 0x2029, 0x202F, 0x205F, 0x3000, 0xFEFF -> true
        else -> false
    }

    private fun write(value: JsonElement, out: StringBuilder) {
        when (value) {
            JsonNull -> out.append("null")
            is JsonPrimitive -> when {
                value.isString -> writeString(value.content, out)
                value.content == "true" || value.content == "false" -> out.append(value.content)
                else -> out.append(number(value.content))
            }
            is JsonArray -> {
                out.append('[')
                value.forEachIndexed { i, item -> if (i > 0) out.append(','); write(item, out) }
                out.append(']')
            }
            is JsonObject -> {
                out.append('{')
                var first = true
                for ((k, v) in value) {
                    if (!first) out.append(',')
                    first = false
                    writeString(k, out); out.append(':'); write(v, out)
                }
                out.append('}')
            }
        }
    }

    /** Dart reads `2` as int and `2.0`/`1e2` as double, and prints doubles like JavaScript. */
    private fun number(text: String): String {
        if (text.none { it == '.' || it == 'e' || it == 'E' }) text.toLongOrNull()?.let { return it.toString() }
        val d = text.toDouble()
        if (!d.isFinite()) return d.toString()
        val abs = kotlin.math.abs(d)
        if (d == Math.rint(d) && abs < 1e21) return BigDecimal(d).toPlainString() + ".0"
        val shortest = BigDecimal(d.toString())
        if (abs >= 1e-6 && abs < 1e21) return shortest.stripTrailingZeros().toPlainString()
        // Exponent form, as Dart/JavaScript print it: 1.5e-7, 1e+21.
        val s = shortest.stripTrailingZeros()
        val exponent = s.precision() - s.scale() - 1
        val mantissa = s.movePointLeft(exponent).stripTrailingZeros().toPlainString()
        return mantissa + "e" + (if (exponent >= 0) "+" else "") + exponent
    }

    private fun writeString(s: String, out: StringBuilder) {
        out.append('"')
        var i = 0
        while (i < s.length) {
            val c = s[i]
            when {
                c == '"' -> out.append("\\\"")
                c == '\\' -> out.append("\\\\")
                c == '\b' -> out.append("\\b")
                c == '\u000C' -> out.append("\\f")
                c == '\n' -> out.append("\\n")
                c == '\r' -> out.append("\\r")
                c == '\t' -> out.append("\\t")
                c.code < 0x20 -> out.append("\\u").append(c.code.toString(16).padStart(4, '0'))
                c.isHighSurrogate() && i + 1 < s.length && s[i + 1].isLowSurrogate() -> {
                    out.append(c).append(s[i + 1]); i++
                }
                // Dart escapes unpaired surrogates.
                c.isSurrogate() -> out.append("\\u").append(c.code.toString(16))
                else -> out.append(c)
            }
            i++
        }
        out.append('"')
    }
}
