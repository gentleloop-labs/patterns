package com.maskedsyntax.patterns.data

import android.content.Context
import android.database.DatabaseErrorHandler
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import android.util.Log
import androidx.sqlite.db.SupportSQLiteDatabase
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.maskedsyntax.patterns.data.db.PatternsDatabase
import java.io.File

/** Outcome of opening the on-device database. */
sealed interface DatabaseOpenResult {
    /** The database is open at [SchemaVersion.CURRENT]. Close [driver] when done. */
    class Ready(val database: PatternsDatabase, val driver: SqlDriver) : DatabaseOpenResult

    /**
     * The file was written by a newer build of Patterns. It was not opened for
     * writing and nothing in it was changed. Ask the person to update the app.
     */
    data class NewerThanSupported(val fileVersion: Long) : DatabaseOpenResult

    /** The file exists but SQLite cannot read it. It is left exactly as it is. */
    data class Unreadable(val cause: SQLiteException) : DatabaseOpenResult
}

/**
 * Opens the database the Flutter app created, in place.
 *
 * Flutter (sqflite + path_provider) keeps it at `filesDir/patterns.db`, not in
 * Android's default `databases/` folder, and versions it with `PRAGMA user_version`:
 * - no file: create schema v10, exactly as Flutter's `_createDB` would;
 * - version below 10: run Flutter's additive `_onUpgrade` steps (`1.sqm` to `9.sqm`);
 * - version 10: open as is;
 * - version above 10: refuse without touching the file, like the iOS app.
 *
 * Android's default corruption handler deletes the database file. Like sqflite,
 * this opener replaces it so a damaged file is never deleted.
 */
class PatternsDatabaseOpener(private val context: Context) {

    val file: File get() = File(context.filesDir, FILE_NAME)

    fun open(file: File = this.file): DatabaseOpenResult {
        val fileVersion = try {
            readUserVersion(file)
        } catch (e: SQLiteException) {
            return DatabaseOpenResult.Unreadable(e)
        }
        if (fileVersion != null && !SchemaVersion.canOpen(fileVersion)) {
            return DatabaseOpenResult.NewerThanSupported(fileVersion)
        }
        val driver = AndroidSqliteDriver(
            schema = PatternsDatabase.Schema,
            context = context,
            name = file.absolutePath,
            callback = KeepFileCallback(),
        )
        return DatabaseOpenResult.Ready(PatternsDatabase(driver), driver)
    }

    /** Reads `PRAGMA user_version` read-only, so a newer file is never modified. */
    private fun readUserVersion(file: File): Long? {
        if (!file.exists()) return null
        return SQLiteDatabase.openDatabase(
            file.path,
            null,
            SQLiteDatabase.OPEN_READONLY,
            KeepFileErrorHandler,
        ).use { it.version.toLong() }
    }

    private class KeepFileCallback : AndroidSqliteDriver.Callback(PatternsDatabase.Schema) {
        override fun onCorruption(db: SupportSQLiteDatabase) {
            Log.e(TAG, "SQLite reported corruption in ${db.path}; keeping the file")
        }
    }

    private object KeepFileErrorHandler : DatabaseErrorHandler {
        override fun onCorruption(dbObj: SQLiteDatabase) {
            Log.e(TAG, "SQLite reported corruption in ${dbObj.path}; keeping the file")
        }
    }

    companion object {
        const val FILE_NAME = "patterns.db"
        private const val TAG = "PatternsDatabase"
    }
}
