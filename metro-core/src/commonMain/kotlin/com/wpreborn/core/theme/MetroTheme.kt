package com.wpreborn.core.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val LocalPalette = staticCompositionLocalOf { WpPalette.Dark }
val LocalAccent = staticCompositionLocalOf { AccentColor.Cobalt.color }

/** The current Metro brushes. Each product adds its own settings next to them. */
object Wp {
    val palette: WpPalette @Composable get() = LocalPalette.current
    val accent: Color @Composable get() = LocalAccent.current
}

/**
 * The Metro theme shared by Mozaik (Windows Phone 8.1) and the desktop (Windows RT 8.1): dark or
 * light brushes and the accent colour. Theme and accent changes cross-fade.
 */
@Composable
fun MetroTheme(dark: Boolean, accent: Color, content: @Composable () -> Unit) {
    val target = if (dark) WpPalette.Dark else WpPalette.Light
    val anim = tween<Color>(durationMillis = 300)
    val bg by animateColorAsState(target.background, anim, label = "bg")
    val fg by animateColorAsState(target.foreground, anim, label = "fg")
    val accentColor by animateColorAsState(accent, anim, label = "accent")
    CompositionLocalProvider(
        LocalPalette provides target.copy(background = bg, foreground = fg),
        LocalAccent provides accentColor,
        LocalTextSelectionColors provides TextSelectionColors(accentColor, accentColor.copy(alpha = 0.4f)),
        content = content,
    )
}
