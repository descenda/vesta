package org.des.vesta.platform

import androidx.compose.runtime.Composable

/** Intercepts hardware back presses on Android; no-op on desktop. */
@Composable
expect fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit)

/**
 * Returns a launcher that opens the platform image picker and delivers the
 * raw bytes of the chosen image to [onPicked].
 */
@Composable
expect fun rememberImagePickerLauncher(onPicked: (ByteArray) -> Unit): () -> Unit

/**
 * Returns a launcher that requests location permission (Android) or invokes
 * [onResult] immediately (desktop).
 */
@Composable
expect fun rememberLocationPermissionRequester(onResult: (Boolean) -> Unit): () -> Unit
