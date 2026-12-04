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

    private val arbDir = File(System.getProperty("arbDir"))
    private fun table(locale: String) = StringTable.load(locale) { File(arbDir, it).inputStream() }

    @Test fun everyMessageMatchesFlutterInEveryLanguage() {
        val cases = DartJson.parse(File(System.getProperty("fixturesDir"), "l10n.json").readText()).jsonArray
        assertEquals(14280, cases.size)
        val tables = LocaleResolver.SUPPORTED.associateWith(::table)
        val mismatches = mutableListOf<String>()
        for (c in cases) {
            val o = c.jsonObject
            val locale = o.getValue("locale").jsonPrimitive.content
            val key = o.getValue("key").jsonPrimitive.content
            val args = (o.getValue("args") as JsonObject).mapValues { (_, v) ->
                val p = v.jsonPrimitive
                if (p.isString) p.content else p.long
            }
            val actual = tables.getValue(locale).string(key, args)
            val expected = o.getValue("value").jsonPrimitive.content
            if (actual != expected) mismatches += "$locale $key $args: Flutter «$expected», native «$actual»"
        }
        assertTrue("${mismatches.size} mismatches\n" + mismatches.take(15).joinToString("\n"), mismatches.isEmpty())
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
        assertEquals(712, english.size)
        for (locale in LocaleResolver.SUPPORTED) assertEquals(locale, english, table(locale).keys)
    }

    @Test fun brazilianPortugueseOverridesGenericPortuguese() {
        val pt = StringTable.decode(File(arbDir, "app_pt.arb").readText())
        val ptBr = StringTable.decode(File(arbDir, "app_pt_BR.arb").readText())
        val key = pt.keys.first { pt[it] != ptBr[it] }
        assertEquals(ptBr[key], table("pt-BR").source(key))
    }

    @Test fun pluralsFollowIntlPluralLogic() {
        // gen_l10n folds =1 into "one", and French "one" covers 0: Flutter shows the =1 text for 0.
        val fr = StringTable("fr", listOf(mapOf("k" to "{count, plural, =1{une entrée} other{{count} entrées}}")))
        assertEquals("une entrée", fr.string("k", "count" to 0))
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
