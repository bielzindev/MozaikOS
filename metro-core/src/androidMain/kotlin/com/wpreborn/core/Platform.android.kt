package com.wpreborn.core

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp

actual fun uptimeMillis(): Long = SystemClock.uptimeMillis()

@Composable
actual fun screenSizeDp(): DpSize {
    val config = LocalConfiguration.current
    return DpSize(config.screenWidthDp.dp, config.screenHeightDp.dp)
}

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) = BackHandler(enabled, onBack)
