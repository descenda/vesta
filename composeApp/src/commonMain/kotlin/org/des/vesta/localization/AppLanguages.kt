package org.des.vesta.localization

import androidx.compose.runtime.Immutable

/**
 * One entry of the in-app language selector.
 *
 * @param tag BCP-47 language tag, or `null` for "follow the system / per-app locale".
 * @param endonym the language's own name. `null` means the label comes from the
 *   localized "System default" string resource instead.
 */
@Immutable
data class AppLanguageOption(val tag: String?, val endonym: String?)

/**
 * Languages shipped with the app. Must stay in sync with
 * `composeResources/values-*` and `androidMain/res/xml/locales_config.xml`.
 */
val appLanguageOptions: List<AppLanguageOption> = listOf(
    AppLanguageOption(tag = null, endonym = null),
    AppLanguageOption(tag = "en", endonym = "English"),
    AppLanguageOption(tag = "en-CA", endonym = "English (Canada)"),
    AppLanguageOption(tag = "en-GB", endonym = "English (UK)"),
    AppLanguageOption(tag = "es", endonym = "Español"),
    AppLanguageOption(tag = "fr", endonym = "Français"),
    AppLanguageOption(tag = "ru", endonym = "Русский"),
    AppLanguageOption(tag = "zh-CN", endonym = "中文（简体）")
)

/** Explicit language tags the app can switch to (excludes "system default"). */
val supportedAppLanguageTags: Set<String> = appLanguageOptions.mapNotNull { it.tag }.toSet()

/** The endonym for [tag], or `null` when the tag is unknown or means "system default". */
fun appLanguageEndonym(tag: String?): String? =
    appLanguageOptions.firstOrNull { it.tag == tag }?.endonym
