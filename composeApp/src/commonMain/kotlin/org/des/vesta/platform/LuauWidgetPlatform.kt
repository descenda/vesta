package org.des.vesta.platform

import kotlinx.serialization.Serializable

/** One drawing primitive returned by a Luau widget's draw callback. */
@Serializable
data class LuauDrawCommand(
    val op: String = "rect",
    val x: Float = 0f,
    val y: Float = 0f,
    val w: Float = 0f,
    val h: Float = 0f,
    val radius: Float = 0f,
    val r: Float = 0f,
    val x2: Float = 0f,
    val y2: Float = 0f,
    val start: Float = 0f,
    val sweep: Float = 0f,
    val width: Float = 1f,
    val color: String = "#00000000",
    val text: String = "",
    val size: Float = 14f,
    val align: String = "left"
)

/** Result of one sandboxed widget frame. */
@Serializable
data class LuauRenderOutput(
    val ok: Boolean = false,
    val error: String? = null,
    val commands: List<LuauDrawCommand> = emptyList(),
    val stateJson: String = "{}",
    val animated: Boolean = false
)

/** A pointer tap in widget-local dp coordinates. */
data class LuauWidgetTap(
    val sequence: Int,
    val x: Float,
    val y: Float
)

data class LuauRenderRequest(
    val width: Float,
    val height: Float,
    val timeSeconds: Float,
    val dtSeconds: Float,
    val nowEpochSeconds: Double,
    val stateJson: String,
    val theme: String,
    val tap: LuauWidgetTap? = null
)

/** Platform-backed Luau runtime for a single widget item. */
interface LuauWidgetRuntime {
    /** Compiles and loads [source]. Returns an error message, or null on success. */
    fun load(source: String): String?

    /** Runs the widget for one frame. */
    fun render(request: LuauRenderRequest): LuauRenderOutput

    /** Releases the native VM and its memory. */
    fun close()
}

expect fun createLuauWidgetRuntime(): LuauWidgetRuntime
