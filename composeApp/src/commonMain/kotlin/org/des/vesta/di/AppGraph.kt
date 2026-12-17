package org.des.vesta.di

import org.des.vesta.data.AppDatabase
import org.des.vesta.data.MessengerDao
import org.des.vesta.data.createAppDatabase
import org.des.vesta.fonts.GoogleFontsRepository
import org.des.vesta.network.AuthApi
import org.des.vesta.service.ConnectionController
import org.des.vesta.service.createConnectionController

/**
 * Lightweight shared dependency graph. Everything is lazy so the platform
 * application context / database directory is only touched when needed.
 */
object AppGraph {
    val database: AppDatabase by lazy { createAppDatabase() }
    val dao: MessengerDao by lazy { database.messengerDao() }
    val authApi: AuthApi by lazy { AuthApi() }
    val connection: ConnectionController by lazy { createConnectionController(database) }
    val googleFonts: GoogleFontsRepository by lazy { GoogleFontsRepository() }
}
