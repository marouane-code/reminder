package com.eyecare.app.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Schema migrations registry for EyeCareDatabase.
 * Add explicit non-destructive migrations whenever database version is incremented
 * so user medications and dose history are never lost.
 */
object DatabaseMigrations {
    val ALL_MIGRATIONS: Array<Migration> = arrayOf(
        // Example for future schema changes:
        // val MIGRATION_1_2 = object : Migration(1, 2) { ... }
    )

    /**
     * Ensures referential integrity is enforced on every SQLite connection.
     */
    fun enableForeignKeys(db: SupportSQLiteDatabase) {
        db.execSQL("PRAGMA foreign_keys=ON;")
    }
}
