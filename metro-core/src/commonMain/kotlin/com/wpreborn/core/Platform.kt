package com.wpreborn.core

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize

/** Milliseconds of a monotonic clock (Android: SystemClock.uptimeMillis). */
expect fun uptimeMillis(): Long

/**
 * The size of the screen the UI is drawn on: the phone screen on Android, the shell's window on
 * the desktop. Turnstile hinges and entrance distances are measured against it.
 */
@Composable
expect fun screenSizeDp(): DpSize

/** Back navigation: the phone's back key on Android, Escape on the desktop. */
@Composable
expect fun PlatformBackHandler(enabled: Boolean = true, onBack: () -> Unit)
