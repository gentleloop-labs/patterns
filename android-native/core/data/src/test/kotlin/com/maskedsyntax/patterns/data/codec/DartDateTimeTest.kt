package com.maskedsyntax.patterns.data.codec

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** Same cases the Swift tests use: apple/Fixtures/flutter/dates.json, written by Dart. */
class DartDateTimeTest {

    private val fixture = Json.parseToJsonElement(
        File(System.getProperty("fixturesDir"), "dates.json").readText(),
    ).jsonArray[0].jsonObject

    private fun JsonObject.ints(key: String) = getValue(key).jsonArray.map { it.jsonPrimitive.int }

    private fun fields(t: LocalDateTime) =
        listOf(t.year, t.monthValue, t.dayOfMonth, t.hour, t.minute, t.second, t.nano / 1_000_000, (t.nano / 1000) % 1000)

    private fun micros(i: Instant) = i.epochSecond * 1_000_000 + i.nano / 1000

    private val zones = listOf("UTC", "Asia/Kolkata", "America/Los_Angeles", "Pacific/Chatham").map(ZoneId::of)

    @Test fun parsesLikeDart() {
        val cases = fixture.getValue("parse").jsonArray.map { it.jsonObject }
        assertEquals(22, cases.size)
        for (c in cases) {
            val input = c.getValue("input").jsonPrimitive.content
            val parsed = DartDateTime.parse(input)
            if (!c.getValue("valid").jsonPrimitive.boolean) {
                assertNull(input, parsed); continue
            }
            if (c.getValue("utc").jsonPrimitive.boolean) {
                val utc = parsed as DartDateTime.Value.Utc
                assertEquals(input, c.getValue("epochMicros").jsonPrimitive.long, micros(utc.instant))
            } else {
                val local = parsed as DartDateTime.Value.Local
                assertEquals(input, c.ints("local"), fields(local.dateTime))
                // Same wall-clock time back in every zone, as the Swift tests check.
                for (zone in zones) {
                    val back = LocalDateTime.ofInstant(local.toInstant(zone), zone)
                    assertEquals("$input in $zone", c.ints("local"), fields(back))
                }
            }
        }
    }

    @Test fun formatsLikeDart() {
        val cases = fixture.getValue("format").jsonArray.map { it.jsonObject }
        assertEquals(7, cases.size)
        for (c in cases) {
            val want = c.getValue("string").jsonPrimitive.content
            val got = if ("utcEpochMicros" in c) {
                val us = c.getValue("utcEpochMicros").jsonPrimitive.long
                DartDateTime.formatUtc(Instant.EPOCH.plus(us, ChronoUnit.MICROS))
            } else {
                val f = c.ints("local")
                DartDateTime.format(LocalDateTime.of(f[0], f[1], f[2], f[3], f[4], f[5], (f[6] * 1000 + f[7]) * 1000))
            }
            assertEquals(want, got)
        }
    }

    @Test fun formatThenParseRoundTrips() {
        val t = LocalDateTime.of(2026, 11, 9, 14, 3, 5, 120_045_000)
        assertEquals(DartDateTime.Value.Local(t), DartDateTime.parse(DartDateTime.format(t)))
        assertTrue(DartDateTime.now().matches(Regex("""\d{4}-\d\d-\d\dT\d\d:\d\d:\d\d\.\d{3}(\d{3})?""")))
    }

    @Test fun storedTimestampsInFlutterDatabaseAllParse() {
        // Every date-like column in the v10 fixture database is valid Dart text.
        val expected = Json.parseToJsonElement(File(System.getProperty("fixturesDir"), "v10.expected.json").readText()).jsonObject
        var checked = 0
        for ((table, rows) in expected) {
            if (rows !is JsonArray) continue
            for (row in rows) for ((col, v) in row.jsonObject) {
                if (col in setOf("created_at", "updated_at", "datetime", "completed_at")) {
                    val text = (v as? kotlinx.serialization.json.JsonPrimitive)?.takeIf { it.isString }?.content ?: continue
                    assertTrue("$table.$col = $text", DartDateTime.parse(text) != null)
                    assertEquals("$table.$col keeps its text", text, DartTimestamp(text).raw)
                    checked++
                }
            }
        }
        assertTrue("checked $checked timestamps", checked > 20)
    }
}
