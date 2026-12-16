package com.maskedsyntax.patterns.data.prefs

import android.annotation.SuppressLint
import android.content.Context
import android.content.SharedPreferences
import android.util.Base64
import android.util.Log

/**
 * Reads and writes the Flutter app's preferences in place, in Flutter's own format
 * (see [FlutterPreferenceCodec]). Keys are passed without the `flutter.` prefix, as in
 * Dart: `getBoolean("appLockEnabled")` reads `flutter.appLockEnabled`.
 *
 * A value stored with a different type than asked for reads as null, where Dart would
 * throw; callers fall back to their default.
 */
class FlutterPreferences(private val prefs: SharedPreferences) {

    fun contains(key: String): Boolean = prefs.contains(FlutterPreferenceCodec.KEY_PREFIX + key)

    fun getBoolean(key: String): Boolean? = typed(key)
    fun getLong(key: String): Long? = typed(key)
    fun getDouble(key: String): Double? = typed(key)
    fun getString(key: String): String? = typed(key)
    fun getStringList(key: String): List<String>? = typed<List<*>>(key)?.map { it as String }

    /** Dart's `getKeys()`: every key under the `flutter.` prefix, without it, whatever its value. */
    fun keys(): Set<String> = prefs.all.keys
        .filter { it.startsWith(FlutterPreferenceCodec.KEY_PREFIX) }
        .map { it.removePrefix(FlutterPreferenceCodec.KEY_PREFIX) }
        .toSet()

    /** Everything stored under the `flutter.` prefix, decoded, keys without the prefix. */
    fun all(): Map<String, Any> = buildMap {
        for ((rawKey, raw) in prefs.all) {
            if (!rawKey.startsWith(FlutterPreferenceCodec.KEY_PREFIX)) continue
            val value = decodeOrNull(rawKey, raw) ?: continue
            put(rawKey.removePrefix(FlutterPreferenceCodec.KEY_PREFIX), value)
        }
    }

    /** Dart's `clear()`: removes every `flutter.` key, synchronously, and leaves other keys alone. */
    @SuppressLint("ApplySharedPref") // A wipe must be on disk before it's reported done.
    fun clearAll() {
        val editor = prefs.edit()
        for (key in prefs.all.keys) if (key.startsWith(FlutterPreferenceCodec.KEY_PREFIX)) editor.remove(key)
        editor.commit()
    }

    fun edit(block: Editor.() -> Unit) {
        val editor = Editor(prefs.edit())
        editor.block()
        editor.editor.apply()
    }

    class Editor internal constructor(internal val editor: SharedPreferences.Editor) {
        private fun k(key: String) = FlutterPreferenceCodec.KEY_PREFIX + key
        fun putBoolean(key: String, value: Boolean) { editor.putBoolean(k(key), value) }
        fun putLong(key: String, value: Long) { editor.putLong(k(key), value) }
        fun putDouble(key: String, value: Double) { editor.putString(k(key), FlutterPreferenceCodec.encodeDouble(value)) }
        fun putString(key: String, value: String) {
            require(FlutterPreferenceCodec.isStorableString(value)) { "String clashes with a Flutter type prefix" }
            editor.putString(k(key), value)
        }
        fun putStringList(key: String, value: List<String>) {
            editor.putString(k(key), FlutterPreferenceCodec.encodeStringList(value))
        }
        fun remove(key: String) { editor.remove(k(key)) }
    }

    private inline fun <reified T> typed(key: String): T? {
        val rawKey = FlutterPreferenceCodec.KEY_PREFIX + key
        return decodeOrNull(rawKey, prefs.all[rawKey]) as? T
    }

    private fun decodeOrNull(rawKey: String, raw: Any?): Any? = try {
        FlutterPreferenceCodec.decode(raw) { Base64.decode(it, Base64.DEFAULT) }
    } catch (e: Exception) {
        Log.w(TAG, "Could not decode $rawKey; treating it as unset", e)
        null
    }

    companion object {
        private const val TAG = "FlutterPreferences"

        fun open(context: Context, name: String = FlutterPreferenceCodec.FILE_NAME) =
            FlutterPreferences(context.getSharedPreferences(name, Context.MODE_PRIVATE))
    }
}
