package com.maskedsyntax.patterns.data.l10n

import com.maskedsyntax.patterns.data.codec.DartJson
import com.maskedsyntax.patterns.data.prefs.AppLanguage
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Every message in every language against what Flutter rendered (apple/Fixtures/flutter/l10n.json). */
class StringTableTest {

    /**
     * Messages reworded on purpose after the Flutter recording (the 2026-12 privacy wording about
     * phone backups). Flutter never rendered the new text, so they're left out of the comparison;
     * [everyArbMessageParses] still checks them.
     */
    private val rewordedSinceFlutter = setOf("onboardingPrivacy", "privacyLocalContent", "whatsNewNotificationNote")

    private val arbDir = File(System.getProperty("arbDir"))
    private fun table(locale: String) = StringTable.load(locale) { File(arbDir, it).inputStream() }

    @Test fun everyMessageMatchesFlutterInEveryLanguage() {
        val cases = DartJson.parse(File(System.getProperty("fixturesDir"), "l10n.json").readText()).jsonArray
        assertEquals(14280, cases.size)
        val tables = LocaleResolver.SUPPORTED.associateWith(::table)
        val mismatches = mutableListOf<String>()
        val zeroFixed = sortedSetOf<String>()
        for (c in cases) {
            val o = c.jsonObject
            val locale = o.getValue("locale").jsonPrimitive.content
            val key = o.getValue("key").jsonPrimitive.content
            if (key in rewordedSinceFlutter) continue
            val args = (o.getValue("args") as JsonObject).mapValues { (_, v) ->
                val p = v.jsonPrimitive
                if (p.isString) p.content else p.long
            }
            val expected = o.getValue("value").jsonPrimitive.content
            val table = tables.getValue(locale)
            // 1. Flutter's rules reproduce every recorded output.
            val flutter = table.flutterString(key, args)
            if (flutter != expected) mismatches += "$locale $key $args: Flutter «$expected», port «$flutter»"
            // 2. The app's rules differ only by fixing zero in French and Portuguese.
            val native = table.string(key, args)
            if (native != expected) {
                if (locale in setOf("fr", "pt-BR") && args.values.any { it == 0L }) zeroFixed += "$locale $key"
                else mismatches += "$locale $key $args: Flutter «$expected», native «$native»"
            }
        }
        assertTrue("${mismatches.size} mismatches\n" + mismatches.take(15).joinToString("\n"), mismatches.isEmpty())
        println("Zero plural fixed in ${zeroFixed.size} messages: $zeroFixed")
        assertTrue(zeroFixed.size >= 44)
    }

    @Test fun everyArbMessageParses() {
        for (name in arbDir.list()!!.filter { it.endsWith(".arb") }) {
            for ((key, source) in StringTable.decode(File(arbDir, name).readText())) {
                try { IcuMessage.parse(source) } catch (e: IcuMessage.ParseException) { throw AssertionError("$name $key: ${e.message}") }
            }
        }
    }

    @Test fun everyLanguageHasEveryEnglishKey() {
        val english = table("en").keys
        assertEquals(745, english.size)
        for (locale in LocaleResolver.SUPPORTED) assertEquals(locale, english, table(locale).keys)
    }

    @Test fun brazilianPortugueseOverridesGenericPortuguese() {
        val pt = StringTable.decode(File(arbDir, "app_pt.arb").readText())
        val ptBr = StringTable.decode(File(arbDir, "app_pt_BR.arb").readText())
        val key = pt.keys.first { pt[it] != ptBr[it] }
        assertEquals(ptBr[key], table("pt-BR").source(key))
    }

    @Test fun exactCasesMatchOnlyTheirNumber() {
        // Unlike Flutter, =1 is exact, so French zero is plural (Flutter shows "une entrée").
        val fr = StringTable("fr", listOf(mapOf("k" to "{count, plural, =1{une entrée} other{{count} entrées}}")))
        assertEquals("0 entrées", fr.string("k", "count" to 0))
        assertEquals("0 registros", StringTable("pt-BR", listOf(mapOf("k" to "{count, plural, =1{1 registro} other{{count} registros}}"))).string("k", "count" to 0))
        val en = StringTable("en", listOf(mapOf("k" to "{count, plural, =1{one entry} other{{count} entries}}")))
        assertEquals("one entry", en.string("k", "count" to 1))
        assertEquals("0 entries", en.string("k", "count" to 0))
        assertEquals("une entrée", fr.flutterString("k", mapOf("count" to 0))) // what Flutter shows
        assertEquals("une entrée", fr.string("k", "count" to 1))
        assertEquals("2 entrées", fr.string("k", "count" to 2))
        // An explicit =0 wins over the category.
        val zero = StringTable("fr", listOf(mapOf("k" to "{count, plural, =0{aucune} =1{une} other{{count}}}")))
        assertEquals("aucune", zero.string("k", "count" to 0))
        assertEquals("missingKey", fr.string("missingKey"))
    }

    @Test fun systemLanguageResolvesLikeFlutter() {
        assertEquals("pt-BR", LocaleResolver.systemLocale(listOf("pt-BR", "en-US")))
        assertEquals("de", LocaleResolver.systemLocale(listOf("pt-PT", "de-DE"))) // other Portuguese is skipped
        assertEquals("ja", LocaleResolver.systemLocale(listOf("ko-KR", "ja-JP")))
        assertEquals("en", LocaleResolver.systemLocale(listOf("ko-KR")))
        assertEquals("fr", LocaleResolver.systemLocale(listOf("fr-CA")))
        assertEquals("es", LocaleResolver.effectiveLocale(AppLanguage.Spanish, listOf("de-DE")))
        assertEquals("de", LocaleResolver.effectiveLocale(AppLanguage.System, listOf("de-DE")))
    }
}
