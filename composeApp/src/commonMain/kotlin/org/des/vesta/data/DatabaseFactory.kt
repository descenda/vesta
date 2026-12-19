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

val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `canvas_items` (
                `uid` TEXT NOT NULL,
                `contactId` TEXT NOT NULL,
                `kind` TEXT NOT NULL,
                `text` TEXT,
                `image` TEXT,
                `x` REAL NOT NULL,
                `y` REAL NOT NULL,
                `width` REAL NOT NULL,
                `height` REAL NOT NULL,
                `zIndex` INTEGER NOT NULL,
                `color` TEXT,
                `authorId` TEXT NOT NULL,
                `authorName` TEXT NOT NULL,
                `createdAt` INTEGER NOT NULL,
                `updatedAt` INTEGER NOT NULL,
                PRIMARY KEY(`uid`)
            )
            """.trimIndent()
        )
    }
}

fun buildDatabase(builder: RoomDatabase.Builder<AppDatabase>): AppDatabase {
    return builder
        .setDriver(BundledSQLiteDriver())
        .addMigrations(MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
        .fallbackToDestructiveMigration(dropAllTables = true)
        .build()
}
