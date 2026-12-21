package org.des.vesta.platform

import kotlinx.serialization.json.Json

/** JNI entry points implemented in libvesta_luau (built from the bundled Luau source). */
@Suppress("unused")
object NativeLuauWidgetBridge {
    @JvmStatic external fun nativeCreate(): Long

    @JvmStatic external fun nativeLoad(handle: Long, source: String): String?

    @JvmStatic external fun nativeRender(
        handle: Long,
        width: Float,
        height: Float,
        timeSeconds: Float,
        dtSeconds: Float,
        nowEpochSeconds: Double,
        stateJson: String,
        theme: String,
        hasTap: Boolean,
        tapX: Float,
        tapY: Float
    ): String

    @JvmStatic external fun nativeDestroy(handle: Long)
}

internal class JvmLuauWidgetRuntime(
    private val libraryLoader: () -> Unit
) : LuauWidgetRuntime {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }
    private var handle: Long = 0L
    private var closed = false
    private var loadFailure: String? = null
    private var libraryChecked = false
    private var libraryError: String? = null

    private fun ensureLibrary(): String? {
        if (!libraryChecked) {
            libraryChecked = true
            libraryError = try {
                libraryLoader()
                null
            } catch (error: Throwable) {
                error.message?.takeIf { it.isNotBlank() }
                    ?: "The widget runtime isn't available on this platform."
            }
        }
        return libraryError
    }

    private fun ensureHandle(): Long {
        if (closed) return 0L
        if (handle != 0L) return handle
        if (ensureLibrary() != null) return 0L
        handle = try {
            NativeLuauWidgetBridge.nativeCreate()
        } catch (error: Throwable) {
            loadFailure = error.message?.takeIf { it.isNotBlank() }
                ?: "The widget runtime isn't available on this platform."
            0L
        }
        return handle
    }

    override fun load(source: String): String? {
        if (closed) return "Widget runtime is closed."
        ensureLibrary()?.let { return it }
        val instance = ensureHandle()
        if (instance == 0L) return loadFailure ?: "The widget runtime isn't available."
        return try {
            NativeLuauWidgetBridge.nativeLoad(instance, source)
        } catch (error: Throwable) {
            error.message?.takeIf { it.isNotBlank() } ?: "Couldn't load widget script."
        }
    }

    override fun render(request: LuauRenderRequest): LuauRenderOutput {
        if (closed) return errorOutput(request.stateJson, "Widget runtime is closed.")
        ensureLibrary()?.let { return errorOutput(request.stateJson, it) }
        val instance = ensureHandle()
        if (instance == 0L) {
            return errorOutput(
                request.stateJson,
                loadFailure ?: "The widget runtime isn't available."
            )
        }
        val raw = try {
            val tap = request.tap
            NativeLuauWidgetBridge.nativeRender(
                handle = instance,
                width = request.width,
                height = request.height,
                timeSeconds = request.timeSeconds,
                dtSeconds = request.dtSeconds,
                nowEpochSeconds = request.nowEpochSeconds,
                stateJson = request.stateJson,
                theme = request.theme,
                hasTap = tap != null,
                tapX = tap?.x ?: 0f,
                tapY = tap?.y ?: 0f
            )
        } catch (error: Throwable) {
            return errorOutput(
                request.stateJson,
                error.message?.takeIf { it.isNotBlank() } ?: "Widget render failed."
            )
        }
        return runCatching {
            json.decodeFromString(LuauRenderOutput.serializer(), raw)
        }.getOrElse {
            errorOutput(request.stateJson, "Widget returned an invalid frame.")
        }
    }

    override fun close() {
        if (closed) return
        closed = true
        val instance = handle
        handle = 0L
        if (instance != 0L) {
            runCatching { NativeLuauWidgetBridge.nativeDestroy(instance) }
        }
    }

    private fun errorOutput(stateJson: String, message: String): LuauRenderOutput =
        LuauRenderOutput(
            ok = false,
            error = message,
            commands = emptyList(),
            stateJson = stateJson.ifBlank { "{}" },
            animated = false
        )
}
