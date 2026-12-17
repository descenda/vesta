package org.des.vesta.data

import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL

/**
 * Platform-specific Room builder. Android resolves the app database path from
 * its Context, desktop resolves a stable per-user file.
 */
expect fun createAppDatabase(): AppDatabase

/**
 * Shared builder finishing step: the SQLite driver and destructive fallback are
 * identical on all platforms.
 */
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE chats ADD COLUMN banner TEXT")
        connection.execSQL("ALTER TABLE chats ADD COLUMN font TEXT")
    }
}

val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE chats ADD COLUMN color TEXT")
    }
}

fun buildDatabase(builder: RoomDatabase.Builder<AppDatabase>): AppDatabase {
    return builder
        .setDriver(BundledSQLiteDriver())
        .addMigrations(MIGRATION_3_4, MIGRATION_4_5)
        .fallbackToDestructiveMigration(dropAllTables = true)
        .build()
}
