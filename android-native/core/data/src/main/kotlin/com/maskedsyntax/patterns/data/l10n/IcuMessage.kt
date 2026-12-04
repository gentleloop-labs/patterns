package com.maskedsyntax.patterns.data.l10n

/**
 * The ICU MessageFormat subset Flutter's gen_l10n supports, evaluated the way Dart's `intl`
 * does: `{name}`, `{n, plural, =0{} one{} other{}}` and `{x, select, a{} other{}}`, nested to
 * any depth, no apostrophe escaping (gen_l10n's default). Port of `ICUMessage.swift`.
 *
 * Kept as ICU rather than converted to `strings.xml`: resources have no `select` (53
 * messages use it, some nested), and running Flutter's own rules on the ARB files keeps one
 * source of text for Android and iOS.
 *
 * gen_l10n folds `=1` into the "one" category, so in French and Portuguese, where "one" also
 * covers 0, Flutter shows the `=1` text for zero. This reproduces that, as Flutter does.
 */
sealed interface IcuMessage {
    data class Text(val text: String) : IcuMessage
    data class Argument(val name: String) : IcuMessage
    /** `=0`, `=1`, `=2` are folded into zero/one/two, as gen_l10n passes them to `Intl.pluralLogic`. */
    data class Plural(val name: String, val categories: Map<String, List<IcuMessage>>) : IcuMessage
    data class Select(val name: String, val cases: Map<String, List<IcuMessage>>) : IcuMessage

    class ParseException(message: String) : Exception(message)

    companion object {
        fun parse(source: String): List<IcuMessage> {
            val p = Parser(source)
            val parts = p.sequence(terminator = null)
            if (p.i != source.length) throw ParseException("Unbalanced '}' in $source")
            return parts
        }

        /** Arguments are Strings or Ints; Dart interpolates both with `toString()`. */
        fun format(parts: List<IcuMessage>, locale: String, args: Map<String, Any>): String = buildString {
            for (part in parts) when (part) {
                is Text -> append(part.text)
                is Argument -> append(args[part.name]?.toString().orEmpty())
                is Plural -> {
                    val n = when (val v = args[part.name]) {
                        is Number -> v.toLong()
                        is String -> v.toLongOrNull() ?: 0
                        else -> 0
                    }
                    // Intl.pluralLogic: exact zero/one/two first, then the locale's category, then other.
                    val body = (if (n == 0L) part.categories["zero"] else null)
                        ?: (if (n == 1L) part.categories["one"] else null)
                        ?: (if (n == 2L) part.categories["two"] else null)
                        ?: part.categories[PluralRules.category(n, locale)]
                        ?: part.categories["other"]
                        ?: emptyList()
                    append(format(body, locale, args))
                }
                is Select -> {
                    val key = args[part.name]?.toString() ?: "other"
                    append(format(part.cases[key] ?: part.cases["other"] ?: emptyList(), locale, args))
                }
            }
        }
    }

    private class Parser(val s: String) {
        var i = 0

        fun sequence(terminator: Char?): List<IcuMessage> {
            val parts = mutableListOf<IcuMessage>()
            val buf = StringBuilder()
            fun flush() { if (buf.isNotEmpty()) { parts.add(Text(buf.toString())); buf.clear() } }
            while (i < s.length) {
                val c = s[i]
                if (c == '}') {
                    if (terminator == '}') { flush(); return parts }
                    buf.append(c); i++; continue // a stray brace is literal text in intl
                }
                if (c == '{') {
                    val placeholder = placeholder()
                    if (placeholder != null) { flush(); parts.add(placeholder); continue }
                }
                buf.append(c); i++
            }
            if (terminator != null) throw ParseException("Unterminated '{'")
            flush()
            return parts
        }

        /** At a `{`. Returns null, consuming nothing, when it is not a placeholder (literal brace). */
        fun placeholder(): IcuMessage? {
            val start = i
            i++
            skipSpaces()
            val name = identifier()
            if (name.isEmpty()) { i = start; return null }
            skipSpaces()
            if (i >= s.length) { i = start; return null }
            if (s[i] == '}') { i++; return Argument(name) }
            if (s[i] != ',') { i = start; return null }
            i++
            skipSpaces()
            val kind = identifier()
            skipSpaces()
            if (i >= s.length || s[i] != ',') { i = start; return null }
            i++
            return when (kind) {
                "plural" -> {
                    val categories = LinkedHashMap<String, List<IcuMessage>>()
                    cases { key, body ->
                        val slot = when (key) { "=0" -> "zero"; "=1" -> "one"; "=2" -> "two"; else -> key }
                        categories.putIfAbsent(slot, body) // gen_l10n keeps the first case for a slot
                    }
                    Plural(name, categories)
                }
                "select" -> {
                    val cases = LinkedHashMap<String, List<IcuMessage>>()
                    cases { key, body -> cases[key] = body }
                    Select(name, cases)
                }
                else -> { i = start; null }
            }
        }

        fun cases(add: (String, List<IcuMessage>) -> Unit) {
            while (true) {
                skipWhitespace()
                if (i >= s.length) throw ParseException("Unterminated plural/select")
                if (s[i] == '}') { i++; return }
                val key = StringBuilder()
                while (i < s.length && s[i] != '{' && !s[i].isWhitespace()) key.append(s[i++])
                skipWhitespace()
                if (i >= s.length || s[i] != '{' || key.isEmpty()) throw ParseException("Expected '{' after case $key")
                i++
                val body = sequence(terminator = '}')
                if (i >= s.length || s[i] != '}') throw ParseException("Unterminated case")
                i++
                add(key.toString(), body)
            }
        }

        fun identifier(): String {
            val start = i
            while (i < s.length && (s[i].isLetterOrDigit() || s[i] == '_')) i++
            return s.substring(start, i)
        }

        fun skipSpaces() { while (i < s.length && s[i] == ' ') i++ }
        fun skipWhitespace() { while (i < s.length && s[i].isWhitespace()) i++ }
    }
}

/** CLDR cardinal plural rules for the app's languages and integer counts, as in Dart's `intl`. */
object PluralRules {
    fun category(n: Long, locale: String): String {
        val i = kotlin.math.abs(n)
        return when (locale.substringBefore('-').substringBefore('_')) {
            "ja" -> "other"
            "fr", "pt" -> when { i == 0L || i == 1L -> "one"; i % 1_000_000 == 0L -> "many"; else -> "other" }
            "es" -> when { i == 1L -> "one"; i != 0L && i % 1_000_000 == 0L -> "many"; else -> "other" }
            else -> if (i == 1L) "one" else "other" // en, de
        }
    }
}
