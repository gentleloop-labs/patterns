package com.maskedsyntax.patterns.data.files

import android.util.Log
import java.io.File
import java.io.IOException

/**
 * Files for Pro "Exposure Material" (loop-tape audio, images), in `filesDir/materials/`,
 * Flutter's folder (`getApplicationSupportDirectory()` is `filesDir` on Android). The
 * database stores only the file name. Port of `lib/services/material_file_store.dart`.
 *
 * Every read, write and delete stays inside the folder: names can come from a backup, so
 * anything that is not a plain file name is refused ([isSafeFileName]).
 *
 * A restore replaces all media: files go to a staging folder, the database rows commit, then
 * staging replaces the live folder. A restore interrupted half way is finished or rolled
 * back the first time the store is used again.
 */
class MaterialFileStore(
    private val supportDir: File,
    private val temporaryDir: File,
    private val clockMicros: () -> Long = { java.time.Instant.now().let { it.epochSecond * 1_000_000 + it.nano / 1000 } },
) {
    private val live = File(supportDir, FOLDER)
    private val staging = File(supportDir, STAGING_FOLDER)
    private val previous = File(supportDir, PREVIOUS_FOLDER)
    private var recovered = false

    /** The materials folder, created if needed. */
    @Synchronized
    fun dir(): File {
        if (!recovered) {
            recoverInterruptedRestore()
            recovered = true
        }
        if (!live.isDirectory && !live.mkdirs()) throw IOException("Could not create $live")
        return live
    }

    /**
     * Copies [source] in under a new name keeping [extension] (Flutter's `m_<micros>.<ext>`).
     * Returns the name to store in the database.
     */
    fun save(source: File, extension: String): String {
        val folder = dir()
        var micros = clockMicros()
        var name: String
        do {
            name = "m_$micros.${extension.replaceFirst(".", "")}"
            micros++
        } while (File(folder, name).exists())
        source.copyTo(File(folder, name))
        return name
    }

    fun writeBytes(fileName: String, bytes: ByteArray) {
        if (!isSafeFileName(fileName)) throw IllegalArgumentException("Invalid material file name")
        File(dir(), fileName).writeBytes(bytes)
    }

    /** The file for a stored name. It may not exist (media missing after a metadata-only restore). */
    fun resolve(fileName: String): File =
        if (isSafeFileName(fileName)) File(dir(), fileName) else File(dir(), ".invalid")

    fun delete(fileName: String) {
        if (!isSafeFileName(fileName)) return
        File(dir(), fileName).takeIf { it.exists() }?.delete()
    }

    /** Existing files for [names], skipping unsafe or missing ones, in first-seen order. */
    fun filesNamed(names: Iterable<String>): List<File> {
        val folder = dir()
        return names.toSet().filter(::isSafeFileName).map { File(folder, it) }.filter { it.isFile }
    }

    /** Removes every stored file ("Wipe all data"). */
    fun deleteAll() {
        val folder = dir()
        folder.deleteRecursively()
    }

    // Restore staging ---------------------------------------------------------------------

    /** A fresh, empty staging folder for a restore. */
    fun beginStaging(): File {
        dir()
        if (staging.exists()) staging.deleteRecursively()
        if (!staging.mkdirs()) throw IOException("Could not create $staging")
        return staging
    }

    fun stageBytes(staging: File, fileName: String, bytes: ByteArray) {
        if (!isSafeFileName(fileName)) throw IllegalArgumentException("Invalid material file name")
        java.io.FileOutputStream(File(staging, fileName)).use { out ->
            out.write(bytes)
            out.fd.sync()
        }
    }

    /** Drops a staging folder after a failed restore. The live media is untouched. */
    fun discardStaging(staging: File) {
        if (staging.exists()) staging.deleteRecursively()
    }

    /** Replaces the live media with [staging]. Call only after the restore's rows committed. */
    fun commitStaging(staging: File) {
        File(staging, COMMITTED_MARKER).writeBytes(ByteArray(0))
        swapIn()
    }

    private fun swapIn() {
        if (previous.exists()) previous.deleteRecursively()
        if (live.exists()) rename(live, previous)
        rename(staging, live)
        File(live, COMMITTED_MARKER).takeIf { it.exists() }?.delete()
        if (previous.exists()) previous.deleteRecursively()
    }

    private fun rename(from: File, to: File) {
        if (!from.renameTo(to)) throw IOException("Could not move $from to $to")
    }

    /** Finishes or rolls back a restore that was interrupted (crash, process kill). Best effort. */
    private fun recoverInterruptedRestore() {
        try {
            if (staging.exists()) {
                if (File(staging, COMMITTED_MARKER).exists()) {
                    swapIn()
                    return
                }
                staging.deleteRecursively()
            }
            if (previous.exists()) {
                if (live.exists()) previous.deleteRecursively() else rename(previous, live)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Could not recover an interrupted restore; the next restore starts clean", e)
        }
    }

    /**
     * Deletes loop-tape recordings (`rec_*.m4a`) left in the temporary folder by a session that
     * never saved or cancelled. Newer ones are kept so an open recorder is not disturbed; pass
     * 0 to remove all ("Wipe all data").
     */
    fun sweepRecordingScratch(olderThanMillis: Long = 60 * 60 * 1000L, nowMillis: Long = System.currentTimeMillis()): Int {
        var removed = 0
        temporaryDir.listFiles()?.forEach { f ->
            if (!f.isFile || !f.name.startsWith(RECORDING_PREFIX) || !f.name.endsWith(RECORDING_EXTENSION)) return@forEach
            if (nowMillis - f.lastModified() < olderThanMillis) return@forEach
            if (f.delete()) removed++
        }
        return removed
    }

    companion object {
        private const val TAG = "MaterialFileStore"
        const val FOLDER = "materials"
        const val STAGING_FOLDER = "materials.restore"
        const val PREVIOUS_FOLDER = "materials.old"
        const val COMMITTED_MARKER = ".restore-committed"
        const val RECORDING_PREFIX = "rec_"
        const val RECORDING_EXTENSION = ".m4a"

        /** One plain file name: no directory parts, no `.`/`..`, no separators of either platform, no NUL. */
        fun isSafeFileName(name: String): Boolean =
            name.isNotEmpty() && name != "." && name != ".." &&
                '/' !in name && '\\' !in name && '\u0000' !in name

        fun forContext(context: android.content.Context) = MaterialFileStore(context.filesDir, context.cacheDir)
    }
}
