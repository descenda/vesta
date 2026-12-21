package org.des.vesta.platform

import java.io.File
import java.nio.file.Files

private object DesktopLuauLibraryLoader {
    @Volatile
    private var loaded = false

    fun ensureLoaded() {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            val os = System.getProperty("os.name").orEmpty().lowercase()
            val arch = System.getProperty("os.arch").orEmpty().lowercase()
            val resourcePath = when {
                (os.contains("linux") || os.contains("nux")) && (arch == "amd64" || arch == "x86_64") ->
                    "/native/linux-x64/libvesta_luau.so"
                else -> error("Luau widgets are not available for $os/$arch.")
            }
            val stream = DesktopLuauLibraryLoader::class.java.getResourceAsStream(resourcePath)
                ?: error("Missing bundled widget runtime $resourcePath.")
            val directory = Files.createTempDirectory("vesta-luau-").toFile()
            val libraryFile = File(directory, "libvesta_luau.so")
            try {
                stream.use { input -> libraryFile.outputStream().use { output ->
                    input.copyTo(output)
                } }
                libraryFile.deleteOnExit()
                directory.deleteOnExit()
                System.load(libraryFile.absolutePath)
                loaded = true
            } catch (error: Throwable) {
                libraryFile.delete()
                directory.delete()
                throw error
            }
        }
    }
}

actual fun createLuauWidgetRuntime(): LuauWidgetRuntime =
    JvmLuauWidgetRuntime { DesktopLuauLibraryLoader.ensureLoaded() }
