package org.des.vesta.platform

actual fun createLuauWidgetRuntime(): LuauWidgetRuntime =
    JvmLuauWidgetRuntime {
        System.loadLibrary("vesta_luau")
    }
