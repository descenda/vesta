package org.des.vesta.ui.theme

import android.app.UiModeManager
import android.content.Context
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import org.des.vesta.platform.getSystemContrastLevel

/**
 * Monet dynamic scheme, boosted by the native system contrast level
 * (`UiModeManager.getContrast()`) and/or the in-app high-contrast toggle.
 * Changes to the system contrast setting are picked up live.
 */
@Composable
actual fun platformColorScheme(
    darkTheme: Boolean,
    highContrast: Boolean,
    seasonalTheme: SeasonalTheme?
): ColorScheme {
    val context = LocalContext.current
    var systemContrast by remember(context) {
        mutableFloatStateOf(getSystemContrastLevel())
    }

    DisposableEffect(context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
            val manager = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
            val listener = UiModeManager.ContrastChangeListener { level ->
                systemContrast = level.coerceIn(-1f, 1f)
            }
            if (manager != null) {
                registerContrastListener(manager, listener, context)
            }
            onDispose { removeContrastListenerIfAvailable(manager, listener) }
        } else {
            onDispose { }
        }
    }

    val platformScheme = when {
        seasonalTheme?.usesCupertinoTheme == true ->
            cupertinoMaterialColorScheme(darkTheme)
        darkTheme -> dynamicDarkColorScheme(context)
        else -> dynamicLightColorScheme(context)
    }
    val seasonalScheme = if (seasonalTheme != null && !seasonalTheme.usesMonetColors && !seasonalTheme.usesCupertinoTheme) {
        platformScheme.withSeasonalTheme(seasonalTheme, darkTheme)
    } else {
        platformScheme
    }
    return seasonalScheme.withContrastBoost(
        effectiveContrastLevel(highContrast, systemContrast)
    )
}

@RequiresApi(Build.VERSION_CODES.BAKLAVA)
private fun registerContrastListener(
    manager: UiModeManager,
    listener: UiModeManager.ContrastChangeListener,
    context: Context
) {
    manager.addContrastChangeListener(context.mainExecutor, listener)
}

@RequiresApi(Build.VERSION_CODES.BAKLAVA)
private fun removeContrastListenerIfAvailable(
    manager: UiModeManager?,
    listener: UiModeManager.ContrastChangeListener
) {
    manager?.removeContrastChangeListener(listener)
}
