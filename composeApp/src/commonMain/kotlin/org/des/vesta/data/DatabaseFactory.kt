package org.des.vesta.data

import androidx.room.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver

/**
 * Platform-specific Room builder. Android resolves the app database path from
 * its Context, desktop resolves a stable per-user file.
 */
expect fun createAppDatabase(): AppDatabase

/**
 * Shared builder finishing step: the SQLite driver and destructive fallback are
 * identical on all platforms.
 */
fun buildDatabase(builder: RoomDatabase.Builder<AppDatabase>): AppDatabase {
    return builder
        .setDriver(BundledSQLiteDriver())
        .fallbackToDestructiveMigration(dropAllTables = true)
        .build()
}
