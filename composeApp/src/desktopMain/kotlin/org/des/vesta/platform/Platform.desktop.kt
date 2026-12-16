package org.des.vesta.platform

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

actual val ioDispatcher: CoroutineDispatcher = Dispatchers.IO

actual fun getDeviceName(): String = System.getProperty("os.name") ?: "Desktop"

actual fun getBatteryLevelPercent(): Int = -1

actual suspend fun getLocationLabel(): String = LOCATION_UNKNOWN

actual fun getSystemContrastLevel(): Float = 0f

actual fun localizedShortMonthNames(): List<String> =
    java.text.DateFormatSymbols.getInstance(java.util.Locale.getDefault())
        .shortMonths
        .take(12)

actual fun formatDecimal(value: Float, digits: Int): String =
    java.lang.String.format(java.util.Locale.getDefault(), "%.${digits}f", value)

/** The locale the app started with, kept so "system default" can be restored. */
private var startLocale: java.util.Locale? = null

actual fun usesCyrillicLocale(): Boolean =
    isCyrillicLanguage(java.util.Locale.getDefault().language)

actual fun applyAppLocale(languageTag: String?) {
    val base = startLocale ?: java.util.Locale.getDefault().also { startLocale = it }
    val target = languageTag
        ?.takeIf { it.isNotBlank() }
        ?.let { java.util.Locale.forLanguageTag(it) }
        ?: base
    java.util.Locale.setDefault(target)
}
