package com.maskedsyntax.patterns.data.prefs

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.io.ObjectInputStream
import java.io.ObjectStreamClass
import java.math.BigInteger

/**
 * Flutter's `shared_preferences` encoding on Android (plugin 2.4.x, legacy API), so the
 * native app reads exactly what Flutter wrote and writes what a Flutter build can read
 * back after a rollback.
 *
 * Stored in `FlutterSharedPreferences.xml`, every key prefixed with `flutter.`:
 * - bool: Boolean; int: Long; String: String
 * - double: String, [DOUBLE_PREFIX] + Java `Double.toString()`
 * - List<String>: String, [JSON_LIST_PREFIX] + a JSON array (current Flutter), or
 *   [LIST_PREFIX] + base64 of a Java-serialized list (older installs; read only)
 * - very old BigInteger and Set<String> values are read for completeness.
 */
object FlutterPreferenceCodec {
    const val FILE_NAME = "FlutterSharedPreferences"
    const val KEY_PREFIX = "flutter."
    const val LIST_PREFIX = "VGhpcyBpcyB0aGUgcHJlZml4IGZvciBhIGxpc3Qu"
    const val JSON_LIST_PREFIX = "$LIST_PREFIX!"
    const val DOUBLE_PREFIX = "VGhpcyBpcyB0aGUgcHJlZml4IGZvciBEb3VibGUu"
    const val BIG_INTEGER_PREFIX = "VGhpcyBpcyB0aGUgcHJlZml4IGZvciBCaWdJbnRlZ2Vy"

    /**
     * Turns a raw stored value into what Dart would see: Boolean, Long, Double, String
     * or List<String>. [base64Decode] must accept Android's `Base64.DEFAULT` output
     * (with line breaks); it is passed in so this stays testable off-device.
     */
    fun decode(raw: Any?, base64Decode: (String) -> ByteArray): Any? = when (raw) {
        null -> null
        is Boolean, is Long -> raw
        is Int -> raw.toLong()
        is Float -> raw.toDouble()
        is Set<*> -> raw.map { it as String }
        is String -> when {
            raw.startsWith(JSON_LIST_PREFIX) ->
                Json.parseToJsonElement(raw.substring(JSON_LIST_PREFIX.length)).jsonArray
                    .map { it.jsonPrimitive.content }
            raw.startsWith(LIST_PREFIX) -> decodeSerializedList(base64Decode(raw.substring(LIST_PREFIX.length)))
            raw.startsWith(DOUBLE_PREFIX) -> raw.substring(DOUBLE_PREFIX.length).toDouble()
            raw.startsWith(BIG_INTEGER_PREFIX) ->
                BigInteger(raw.substring(BIG_INTEGER_PREFIX.length), Character.MAX_RADIX).toLong()
            else -> raw
        }
        else -> raw
    }

    fun encodeDouble(value: Double): String = DOUBLE_PREFIX + value.toString()

    /** What Dart's `setStringList` stores: the JSON list form. */
    fun encodeStringList(value: List<String>): String =
        JSON_LIST_PREFIX + JsonArray(value.map(::JsonPrimitive)).toString()

    /** Flutter refuses to store strings that start with a type prefix; so does this. */
    fun isStorableString(value: String): Boolean =
        !value.startsWith(LIST_PREFIX) && !value.startsWith(DOUBLE_PREFIX) && !value.startsWith(BIG_INTEGER_PREFIX)

    private fun decodeSerializedList(bytes: ByteArray): List<String> =
        StringListObjectInputStream(ByteArrayInputStream(bytes)).use { stream ->
            @Suppress("UNCHECKED_CAST")
            (stream.readObject() as List<String>)
        }

    /** Same allow-list as the Flutter plugin: only lists of strings can be deserialized. */
    private class StringListObjectInputStream(input: InputStream) : ObjectInputStream(input) {
        override fun resolveClass(desc: ObjectStreamClass): Class<*> {
            if (desc.name !in ALLOWED) throw ClassNotFoundException(desc.name)
            return super.resolveClass(desc)
        }
    }

    private val ALLOWED = setOf("java.util.Arrays\$ArrayList", "java.util.ArrayList", "java.lang.String", "[Ljava.lang.String;")
}
