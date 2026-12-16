package org.des.vesta.data

import androidx.room.Room
import org.des.vesta.AndroidPlatform
import org.des.vesta.config.VestaConfig

actual fun createAppDatabase(): AppDatabase {
    val context = AndroidPlatform.application
    return buildDatabase(
        Room.databaseBuilder<AppDatabase>(context, name = VestaConfig.DATABASE_NAME)
    )
}
