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
 * One deliberate difference from Flutter: `=0`, `=1` and `=2` match exactly, as in standard
 * ICU. gen_l10n folds `=1` into the "one" category, which in French and Portuguese also covers
 * 0, so Flutter shows "1 entrée de journal" for no entries (22 messages in fr, pt and pt-BR).
 * Here zero falls through to `other` ("0 entrées de journal"). Other languages are unaffected:
 * their "one" is exactly 1.
 */
sealed interface IcuMessage {
    data class Text(val text: String) : IcuMessage
    data class Argument(val name: String) : IcuMessage
    /** [exact] holds `=N` cases, matched first; [categories] holds zero/one/two/few/many/other. */
    data class Plural(
        val name: String,
        val exact: Map<Long, List<IcuMessage>>,
        val categories: Map<String, List<IcuMessage>>,
    ) : IcuMessage
    data class Select(val name: String, val cases: Map<String, List<IcuMessage>>) : IcuMessage

    class ParseException(message: String) : Exception(message)

    companion object {
        fun parse(source: String): List<IcuMessage> {
            val p = Parser(source)
            val parts = p.sequence(terminator = null)
            if (p.i != source.length) throw ParseException("Unbalanced '}' in $source")
            return parts
        }

        /**
         * Arguments are Strings or Ints; Dart interpolates both with `toString()`.
         * [flutterPlurals] reproduces gen_l10n exactly, zero bug included; tests use it to prove
         * the port matches Flutter everywhere else.
         */
        fun format(
            parts: List<IcuMessage>,
            locale: String,
            args: Map<String, Any>,
            flutterPlurals: Boolean = false,
        ): String = buildString {
            for (part in parts) when (part) {
                is Text -> append(part.text)
                is Argument -> append(args[part.name]?.toString().orEmpty())
                is Plural -> {
                    val n = when (val v = args[part.name]) {
                        is Number -> v.toLong()
                        is String -> v.toLongOrNull() ?: 0
                        else -> 0
                    }
                    val category = PluralRules.category(n, locale)
                    val body = if (flutterPlurals) {
                        // Intl.pluralLogic after gen_l10n folds =0/=1/=2 into zero/one/two.
                        fun slot(name: String, exactN: Long) = part.categories[name] ?: part.exact[exactN]
                        (if (n == 0L) slot("zero", 0) else null)
                            ?: (if (n == 1L) slot("one", 1) else null)
                            ?: (if (n == 2L) slot("two", 2) else null)
                            ?: when (category) { "zero" -> slot("zero", 0); "one" -> slot("one", 1); "two" -> slot("two", 2); else -> part.categories[category] }
                    } else {
                        // An exact =N case first, then the locale's category.
                        part.exact[n] ?: part.categories[category]
                    } ?: part.categories["other"] ?: emptyList()
                    append(format(body, locale, args, flutterPlurals))
                }
                is Select -> {
                    val key = args[part.name]?.toString() ?: "other"
                    append(format(part.cases[key] ?: part.cases["other"] ?: emptyList(), locale, args, flutterPlurals))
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
                    val exact = LinkedHashMap<Long, List<IcuMessage>>()
                    val categories = LinkedHashMap<String, List<IcuMessage>>()
                    cases { key, body ->
                        val n = if (key.startsWith("=")) key.substring(1).toLongOrNull() else null
                        // The first case written wins, as in gen_l10n.
                        if (n != null) exact.putIfAbsent(n, body) else categories.putIfAbsent(key, body)
                    }
                    Plural(name, exact, categories)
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
