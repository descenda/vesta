package org.des.vesta.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset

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
 * Handles mouse-wheel/trackpad scrolling on desktop (used to pan/zoom the
 * canvas). Android is a no-op because touch gestures handle panning there.
 */
expect fun Modifier.canvasWheelZoom(
    onScroll: (position: Offset, scrollDelta: Offset) -> Unit
): Modifier

/**
 * Returns a launcher that requests location permission (Android) or invokes
 * [onResult] immediately (desktop).
 */
@Composable
expect fun rememberLocationPermissionRequester(onResult: (Boolean) -> Unit): () -> Unit
