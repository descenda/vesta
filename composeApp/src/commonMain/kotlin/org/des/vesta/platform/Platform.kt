package org.des.vesta.platform

import kotlinx.coroutines.CoroutineDispatcher

/** Platform IO dispatcher (Dispatchers.IO on JVM targets). */
expect val ioDispatcher: CoroutineDispatcher

/** Human-readable device model/name used by the "Device" sticker. */
expect fun getDeviceName(): String

/**
 * Battery capacity percentage, or a negative value when the platform does not
 * expose battery information (desktop).
 */
expect fun getBatteryLevelPercent(): Int

/**
 * Resolves a human-readable location label (city name or coordinates) for the
 * "Location" sticker. Returns "Unknown" when no fix is available and "Error"
 * when resolving fails.
 */
expect suspend fun getLocationLabel(): String

/**
 * System-wide (Monet) contrast level: -1 = reduced, 0 = standard, 1 = high.
 * Returns 0 on platforms that do not expose a system contrast setting.
 */
expect fun getSystemContrastLevel(): Float

/**
 * Short month names (12 entries) in the user's current locale. Used by the
 * timestamp formatters and the "Date" sticker so dates follow the same
 * language as the rest of the UI.
 */
expect fun localizedShortMonthNames(): List<String>

/** Formats a decimal number using the current locale's decimal separator. */
expect fun formatDecimal(value: Float, digits: Int): String

/**
 * Applies the in-app UI language to the process-wide default locale so that
 * Compose resources, date formatting and number formatting all switch together.
 *
 * @param languageTag BCP-47 tag (for example `fr` or `zh-CN`), or `null` to
 *   restore the locale the app was started with (system / per-app locale).
 */
expect fun applyAppLocale(languageTag: String?)

/**
 * True when the effective app locale is written in Cyrillic. Used to select
 * the Google Sans face (with Cyrillic glyphs) for the Material You theme,
 * since Google Sans Flex is Latin-only.
 */
expect fun usesCyrillicLocale(): Boolean

private val cyrillicLanguageCodes = setOf(
    "ru", "uk", "be", "bg", "sr", "mk", "kk", "ky", "tg", "mn",
    "ba", "ce", "cv", "tt", "udm", "sah", "ab", "os"
)

fun isCyrillicLanguage(language: String): Boolean =
    language.lowercase() in cyrillicLanguageCodes

/** Sentinel returned by [getLocationLabel] when no fix is available. */
const val LOCATION_UNKNOWN: String = "Unknown"

/** Sentinel returned by [getLocationLabel] when resolving the location fails. */
const val LOCATION_ERROR: String = "Error"
