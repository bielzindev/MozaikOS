package com.wpreborn.core.theme

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import com.wpreborn.R
import com.wpreborn.data.prefs.SettingsRepository
import com.wpreborn.data.prefs.WpSettings

val LocalSettings = staticCompositionLocalOf { WpSettings() }

/** Mozaik's settings, next to the shared Metro brushes ([Wp.palette], [Wp.accent]). */
val Wp.settings: WpSettings @Composable get() = LocalSettings.current

/**
 * Root theme. Reads the persisted theme/accent and hands them to the shared [MetroTheme].
 */
@Composable
fun WpTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val repo = remember { SettingsRepository.get(context) }
    val settings by repo.settings.collectAsState(initial = repo.cached)
    com.wpreborn.core.motion.WpMotion.classic = !settings.wpMotion
    CompositionLocalProvider(LocalSettings provides settings) {
        MetroTheme(dark = settings.darkTheme, accent = settings.accent.color, content = content)
    }
}

/** The name of an accent colour as shown in Settings. */
@get:StringRes
val AccentColor.label: Int
    get() = when (this) {
        AccentColor.Lime -> R.string.accent_lime
        AccentColor.Green -> R.string.accent_green
        AccentColor.Emerald -> R.string.accent_emerald
        AccentColor.Teal -> R.string.accent_teal
        AccentColor.Cyan -> R.string.accent_cyan
        AccentColor.Cobalt -> R.string.accent_cobalt
        AccentColor.Indigo -> R.string.accent_indigo
        AccentColor.Violet -> R.string.accent_violet
        AccentColor.Pink -> R.string.accent_pink
        AccentColor.Magenta -> R.string.accent_magenta
        AccentColor.Crimson -> R.string.accent_crimson
        AccentColor.Red -> R.string.accent_red
        AccentColor.Orange -> R.string.accent_orange
        AccentColor.Amber -> R.string.accent_amber
        AccentColor.Yellow -> R.string.accent_yellow
        AccentColor.Brown -> R.string.accent_brown
        AccentColor.Olive -> R.string.accent_olive
        AccentColor.Steel -> R.string.accent_steel
        AccentColor.Mauve -> R.string.accent_mauve
        AccentColor.Taupe -> R.string.accent_taupe
    }
