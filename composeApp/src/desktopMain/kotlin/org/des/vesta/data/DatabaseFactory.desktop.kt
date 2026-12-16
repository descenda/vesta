package org.des.vesta.data

import androidx.room.Room
import org.des.vesta.config.VestaConfig
import java.io.File

actual fun createAppDatabase(): AppDatabase {
    val home = System.getProperty("user.home") ?: "."
    val osName = System.getProperty("os.name") ?: ""
    val dataDir = when {
        osName.startsWith("Windows", ignoreCase = true) -> {
            File(System.getenv("APPDATA") ?: home, "Vesta")
        }

        osName.contains("Mac", ignoreCase = true) -> {
            File(home, "Library/Application Support/Vesta")
        }

        else -> File(home, ".vesta")
    }
    if (!dataDir.exists()) {
        dataDir.mkdirs()
    }

    val path = File(dataDir, VestaConfig.DATABASE_NAME).absolutePath
    return buildDatabase(
        Room.databaseBuilder<AppDatabase>(name = path)
    )
}
