package com.maskedsyntax.patterns.data.codec

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Same cases as the Swift tests: apple/Fixtures/flutter/journal-content.json, produced by Flutter. */
class JournalContentTest {

    private fun fixture(name: String) = File(System.getProperty("fixturesDir"), name).readText()
    private val cases = DartJson.parse(fixture("journal-content.json")).jsonArray.map { it.jsonObject }
    private fun JsonObject.str(k: String) = getValue(k).jsonPrimitive.content

    @Test fun plainTextAndRunsMatchFlutter() {
        assertEquals(19, cases.size)
        for (c in cases) {
            val body = JournalContent.fromStored(c.str("content"))
            assertEquals("plainText of ${c.str("content")}", c.str("plainText"), body.plainText)
            val runs = c.getValue("runs").jsonArray.map {
                val o = it.jsonObject
                RichRun(o.str("text"), o.getValue("bold").jsonPrimitive.boolean, o.getValue("italic").jsonPrimitive.boolean)
            }
            assertEquals("runs of ${c.str("content")}", runs, body.richRuns)
        }
    }

    @Test fun resavingMatchesFlutterByteForByte() {
        for (c in cases) {
            assertEquals("resave of ${c.str("content")}", c.str("resaved"), RichDocument.fromStored(c.str("content")).stored)
        }
    }

    @Test fun uneditedDeltaKeepsEveryAttribute() {
        val rich = cases[0].str("content")
        val body = JournalContent.fromStored(rich)
        assertTrue(body is JournalContent.Delta)
        assertEquals(rich, body.stored)
        assertTrue(body.stored.contains("\"header\":2"))
    }

    @Test fun deltaMissingClosingNewlineReadsAsReleaseFlutterDoes() {
        val body = JournalContent.fromStored("""[{"insert":"no newline"}]""")
        assertEquals("no newline", body.plainText)
        assertEquals(listOf(RichRun("no newline")), body.richRuns)
        assertEquals("""[{"insert":"no newline\n"}]""", body.stored)
    }

    @Test fun legacyPlainTextUpgradesToDelta() {
        val body = JournalContent.fromStored("Old note")
        assertEquals(JournalContent.Plain("Old note"), body)
        assertEquals("""[{"insert":"Old note\n"}]""", body.stored)
        assertEquals("Old note", JournalContent.fromStored(body.stored).plainText)
    }

    @Test fun editingKeepsUnknownAttributes() {
        val doc = RichDocument.fromStored(cases[0].str("content"))
        val first = doc.lines[0]
        val bolded = first.copy(segments = first.segments.map { it.copy(attributes = it.attributes.withAttribute("bold", JsonPrimitive(true))) })
        val edited = RichDocument.of(listOf(bolded) + doc.lines.drop(1))
        assertTrue(edited.stored.contains("\"header\":2"))
        assertTrue(edited.stored.startsWith("""[{"insert":"Today I paused before checking. ","attributes":{"bold":true}}"""))
    }

    @Test fun everyJournalRowInFlutterDatabasesResavesUnchanged() {
        // Flutter's own saves are canonical, so an unedited re-save must not change a byte.
        var checked = 0
        for (v in listOf("v4", "v9", "v10")) {
            val rows = DartJson.parse(fixture("$v.expected.json")).jsonObject["journal"] as? JsonArray ?: continue
            for (row in rows) {
                val content = row.jsonObject["content"]?.jsonPrimitive?.content ?: continue
                val body = JournalContent.fromStored(content)
                if (body is JournalContent.Delta) {
                    assertEquals("$v: $content", content, RichDocument.fromStored(content).stored); checked++
                }
            }
        }
        assertTrue("checked $checked rich journal rows", checked > 0)
    }

    @Test fun dartJsonEdgeCases() {
        assertEquals("""["\u0001","a\\b","\"","é🌱"]""".replace("\\u0001", "\\u0001"),
            DartJson.encode(DartJson.parse("""["\u0001","a\\b","\"","é🌱"]""")))
        assertEquals("[2,2.0,100.0,1.5,1e-7,1e+21]", DartJson.encode(DartJson.parse("[2,2.0,1e2,1.50,1e-7,1e21]")))
        assertEquals("x", DartJson.trim("﻿ x\u0085"))
    }
}
