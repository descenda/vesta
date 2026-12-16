package org.des.vesta.platform

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.app.UiModeManager
import android.os.BatteryManager
import android.os.Build
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.des.vesta.AndroidPlatform
import java.util.Locale
import kotlin.coroutines.resume

actual val ioDispatcher: CoroutineDispatcher = Dispatchers.IO

actual fun getDeviceName(): String = Build.MODEL

actual fun getBatteryLevelPercent(): Int {
    val context = AndroidPlatform.application
    val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        ?: return -1
    return batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
}

actual suspend fun getLocationLabel(): String {
    val app = AndroidPlatform.application
    val hasPermission =
        ContextCompat.checkSelfPermission(app, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(app, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
    if (!hasPermission) return LOCATION_UNKNOWN
    return try {
        val fusedLocationClient = LocationServices.getFusedLocationProviderClient(app)
        val location = suspendCancellableCoroutine<Location?> { continuation ->
            fusedLocationClient
                .getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null)
                .addOnCompleteListener { task ->
                    if (continuation.isActive) {
                        continuation.resume(if (task.isSuccessful) task.result else null)
                    }
                }
        }

        if (location == null) {
            "Unknown"
        } else {
            val geocoder = Geocoder(app, Locale.getDefault())
            val addresses = withContext(ioDispatcher) {
                @Suppress("DEPRECATION")
                runCatching {
                    geocoder.getFromLocation(location.latitude, location.longitude, 1)
                }.getOrNull()
            }
            addresses?.firstOrNull()?.locality
                ?: "${location.latitude.toString().take(5)}, " +
                location.longitude.toString().take(5)
        }
    } catch (e: Exception) {
        LOCATION_ERROR
    }
}

actual fun getSystemContrastLevel(): Float {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.BAKLAVA) return 0f
    val manager = AndroidPlatform.application
        .getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager ?: return 0f
    val contrast = runCatching { manager.contrast }.getOrDefault(0f)
    return if (contrast.isFinite()) contrast.coerceIn(-1f, 1f) else 0f
}

private fun currentLocale(): java.util.Locale {
    appOverrideLocale()?.let { return it }
    // The process-wide Application is not initialized in plain JVM unit tests.
    val app = runCatching { AndroidPlatform.application }.getOrNull()
        ?: return java.util.Locale.getDefault()
    val locales = app.resources.configuration.locales
    return if (locales.isEmpty) java.util.Locale.getDefault() else locales[0]
}

actual fun localizedShortMonthNames(): List<String> =
    java.text.DateFormatSymbols.getInstance(currentLocale()).shortMonths.take(12)

actual fun formatDecimal(value: Float, digits: Int): String =
    java.lang.String.format(currentLocale(), "%.${digits}f", value)

/** The locale the app was started with (system or Android per-app locale). */
private var startLocale: java.util.Locale? = null

/** In-app language override, or `null` when following the platform locale. */
private var overrideLocale: java.util.Locale? = null

internal fun appOverrideLocale(): java.util.Locale? = overrideLocale

actual fun usesCyrillicLocale(): Boolean =
    isCyrillicLanguage(appOverrideLocale()?.language ?: currentLocale().language)

actual fun applyAppLocale(languageTag: String?) {
    val base = startLocale ?: java.util.Locale.getDefault().also { startLocale = it }
    val target = languageTag
        ?.takeIf { it.isNotBlank() }
        ?.let { java.util.Locale.forLanguageTag(it) }
    overrideLocale = target
    java.util.Locale.setDefault(target ?: base)
}

/**
 * Resolves an Android string resource using the in-app language instead of the
 * platform locale. Used for notification channels and foreground-service text,
 * which are rendered by the system rather than by Compose.
 */
internal fun Context.appLocalizedString(resId: Int): String {
    val locale = overrideLocale ?: return getString(resId)
    val configuration = android.content.res.Configuration(resources.configuration).apply {
        setLocale(locale)
    }
    return createConfigurationContext(configuration).getString(resId)
}
