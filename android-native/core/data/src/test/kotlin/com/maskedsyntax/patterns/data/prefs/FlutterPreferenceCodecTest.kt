package com.maskedsyntax.patterns.data.prefs

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.ByteArrayOutputStream
import java.io.ObjectOutputStream
import java.util.Base64
import javax.xml.parsers.DocumentBuilderFactory

/** Checks the codec against a FlutterSharedPreferences.xml written by Flutter 1.10.4 on Android 17. */
class FlutterPreferenceCodecTest {

    private val mime: (String) -> ByteArray = { Base64.getMimeDecoder().decode(it) }
    private val raw = readSharedPreferencesXml("/flutter-prefs/flutter-1.10.4-android17.xml")
    private fun decoded(key: String) = FlutterPreferenceCodec.decode(raw["flutter.$key"], mime)

    @Test fun readsEveryTypeFlutterWrote() {
        assertEquals(true, decoded("hasStarted"))
        assertEquals(true, decoded("calmInsightsEnabled"))
        assertEquals(0L, decoded("meaningfulActionCount"))
        assertEquals(1796408941170L, decoded("rating_first_seen_ts"))
        assertEquals("system", decoded("appLanguage"))
        assertEquals("undecided", decoded("analyticsConsentDecision"))
        assertEquals("patterns_1_10", decoded("lastSeenReleaseId"))
        assertEquals(emptyList<String>(), decoded("rating_request_attempt_timestamps"))
        assertEquals(listOf("1"), decoded("tel_returned_days"))
        @Suppress("UNCHECKED_CAST")
        val log = decoded("tel_log") as List<String>
        assertEquals(7, log.size)
        assertEquals("""{"t":"2026-12-04T23:59:01.124773","e":"first_open"}""", log[1])
    }

    @Test fun everyStoredValueDecodes() {
        val keys = raw.keys.filter { it.startsWith(FlutterPreferenceCodec.KEY_PREFIX) }
        assertEquals(raw.size, keys.size)
        keys.forEach { FlutterPreferenceCodec.decode(raw[it], mime) }
    }

    @Test fun reEncodedListsMatchFlutterByteForByte() {
        for ((key, value) in raw) {
            if (value is String && value.startsWith(FlutterPreferenceCodec.JSON_LIST_PREFIX)) {
                @Suppress("UNCHECKED_CAST")
                val list = FlutterPreferenceCodec.decode(value, mime) as List<String>
                assertEquals(key, value, FlutterPreferenceCodec.encodeStringList(list))
            }
        }
    }

    @Test fun readsOldJavaSerializedLists() {
        val bytes = ByteArrayOutputStream().also { out ->
            ObjectOutputStream(out).use { it.writeObject(arrayListOf("a", "b, c", "ü \"quoted\"")) }
        }.toByteArray()
        // Android's Base64.DEFAULT wraps lines, as MIME does.
        val stored = FlutterPreferenceCodec.LIST_PREFIX + Base64.getMimeEncoder().encodeToString(bytes)
        assertEquals(listOf("a", "b, c", "ü \"quoted\""), FlutterPreferenceCodec.decode(stored, mime))
    }

    @Test fun doublesUseJavaToString() {
        assertEquals(FlutterPreferenceCodec.DOUBLE_PREFIX + "1.5", FlutterPreferenceCodec.encodeDouble(1.5))
        assertEquals(2.0, FlutterPreferenceCodec.decode(FlutterPreferenceCodec.DOUBLE_PREFIX + "2.0", mime))
    }

    @Test fun refusesStringsThatLookLikeTypedValues() {
        assertFalse(FlutterPreferenceCodec.isStorableString(FlutterPreferenceCodec.JSON_LIST_PREFIX + "[]"))
        assertFalse(FlutterPreferenceCodec.isStorableString(FlutterPreferenceCodec.DOUBLE_PREFIX + "1.0"))
        assertTrue(FlutterPreferenceCodec.isStorableString("system"))
    }

    @Test fun legacyStringSetsReadAsLists() {
        assertEquals(listOf("x"), FlutterPreferenceCodec.decode(setOf("x"), mime))
    }

    /** Parses SharedPreferences XML the way Android's XmlUtils does, for the types Flutter uses. */
    private fun readSharedPreferencesXml(resource: String): Map<String, Any> {
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(javaClass.getResourceAsStream(resource))
        val nodes = doc.documentElement.childNodes
        return buildMap {
            for (i in 0 until nodes.length) {
                val e = nodes.item(i) as? Element ?: continue
                val name = e.getAttribute("name")
                put(name, when (e.tagName) {
                    "string" -> e.textContent
                    "long" -> e.getAttribute("value").toLong()
                    "int" -> e.getAttribute("value").toInt()
                    "boolean" -> e.getAttribute("value").toBoolean()
                    "float" -> e.getAttribute("value").toFloat()
                    else -> error("unexpected tag ${e.tagName}")
                })
            }
        }
    }
}
