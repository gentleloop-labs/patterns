package com.maskedsyntax.patterns.data

import com.maskedsyntax.patterns.data.db.PatternsDatabase

/** The Flutter schema version this build reads and writes (`db_helper.dart`: `version: 10`). */
object SchemaVersion {
    const val CURRENT: Long = 10

    init {
        check(PatternsDatabase.Schema.version == CURRENT) {
            "SQLDelight schema is v${PatternsDatabase.Schema.version}, expected v$CURRENT"
        }
    }

    /** Whether this build may open a file stamped with [fileVersion]. */
    fun canOpen(fileVersion: Long): Boolean = fileVersion <= CURRENT
}
