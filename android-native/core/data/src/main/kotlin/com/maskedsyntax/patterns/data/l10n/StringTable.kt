package com.maskedsyntax.patterns.data.l10n

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.io.InputStream
import java.util.concurrent.ConcurrentHashMap

/**
 * The app's copy, read from Flutter's ARB files (`lib/l10n`), which stay the single source of
 * truth for Android and iOS. Lookups fall back the way gen_l10n's classes do: `pt-BR` → `pt`
 * → `en`, any other locale → `en`. Port of `StringTable.swift`.
 */
class StringTable(val locale: String, layers: List<Map<String, String>>) {
    private val layers = layers
    private val cache = ConcurrentHashMap<String, List<IcuMessage>>()

    fun source(key: String): String? = layers.firstNotNullOfOrNull { it[key] }

    val keys: Set<String> get() = layers.flatMapTo(HashSet()) { it.keys }

    /** The formatted message. A missing key returns the key, so a gap shows up in testing. */
    fun string(key: String, args: Map<String, Any> = emptyMap()): String = format(key, args, flutterPlurals = false)

    /** Exactly what Flutter shows, including its French/Portuguese zero plural bug (tests only). */
    internal fun flutterString(key: String, args: Map<String, Any>): String = format(key, args, flutterPlurals = true)

    private fun format(key: String, args: Map<String, Any>, flutterPlurals: Boolean): String {
        val parts = cache[key] ?: run {
            val source = source(key) ?: return key
            (runCatching { IcuMessage.parse(source) }.getOrNull() ?: listOf(IcuMessage.Text(source)))
                .also { cache[key] = it }
        }
        return IcuMessage.format(parts, locale, args, flutterPlurals)
    }

    fun string(key: String, vararg args: Pair<String, Any>) = string(key, args.toMap())

    companion object {
        /** ARB file names for [locale], most specific first. */
        fun files(locale: String): List<String> = when (locale) {
            "pt-BR" -> listOf("app_pt_BR.arb", "app_pt.arb", "app_en.arb")
            "en" -> listOf("app_en.arb")
            else -> listOf("app_$locale.arb", "app_en.arb")
        }

        /** [open] returns an ARB file's contents by name (from assets on device). */
        fun load(locale: String, open: (String) -> InputStream): StringTable =
            StringTable(locale, files(locale).map { name -> open(name).use { decode(it.readBytes().decodeToString()) } })

        fun decode(arb: String): Map<String, String> =
            (Json.parseToJsonElement(arb) as JsonObject)
                .filterKeys { !it.startsWith("@") }
                .mapNotNull { (k, v) -> (v as? JsonPrimitive)?.takeIf { it.isString }?.let { k to it.content } }
                .toMap()

        /** Asset folder the ARB files are packaged in. */
        const val ASSET_DIR = "l10n"
    }
}

/** Which language the app shows, matching `lib/l10n/app_language.dart`. */
object LocaleResolver {
    val SUPPORTED = listOf("en", "pt-BR", "de", "ja", "es", "fr")

    /**
     * `resolveSystemLocale`: the first preferred language the app has. Only Brazilian
     * Portuguese maps to pt-BR; other Portuguese is skipped. [preferred] are BCP-47 tags.
     */
    fun systemLocale(preferred: List<String>): String {
        for (tag in preferred) {
            val parts = tag.replace('_', '-').split('-')
            val language = parts.first().lowercase()
            val region = parts.drop(1).firstOrNull { it.length == 2 && it.all(Char::isLetter) }?.uppercase()
            if (language == "pt" && region == "BR") return "pt-BR"
            if (language in setOf("en", "de", "ja", "es", "fr")) return language
        }
        return "en"
    }

    /** `resolveEffectiveLocale`: an explicit choice wins over the system. */
    fun effectiveLocale(language: com.maskedsyntax.patterns.data.prefs.AppLanguage, preferred: List<String>): String =
        language.tag ?: systemLocale(preferred)
}
