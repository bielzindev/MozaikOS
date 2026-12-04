package com.mozaik.rt.shell

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.DpSize
import com.mozaik.rt.desktop.DesktopScreen
import com.mozaik.rt.platform.WindowsShell
import com.mozaik.rt.start.DefaultGroups
import com.mozaik.rt.start.StartScreen
import com.mozaik.rt.start.TileKind
import com.wpreborn.core.LocalScreenSize
import com.wpreborn.core.theme.AccentColor
import com.wpreborn.core.theme.MetroTheme

enum class Screen { Start, Desktop }

class ShellState(initial: Screen = Screen.Start) {
    var screen by mutableStateOf(initial)
}

/** The whole environment: the Start screen and the desktop, on the shared Metro theme. */
@Composable
fun RtShell(
    state: ShellState = remember { ShellState() },
    wallpaper: ImageBitmap? = remember { WindowsShell.wallpaper() },
    onSignOut: () -> Unit,
) {
    MetroTheme(dark = true, accent = AccentColor.Violet.color) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            CompositionLocalProvider(LocalScreenSize provides DpSize(maxWidth, maxHeight)) {
                Crossfade(state.screen, animationSpec = tween(SCREEN_FADE_MS), label = "screen") { screen ->
                    when (screen) {
                        Screen.Start -> StartScreen(
                            groups = DefaultGroups,
                            wallpaper = wallpaper,
                            onOpen = { tile ->
                                when (val kind = tile.kind) {
                                    TileKind.Desktop -> state.screen = Screen.Desktop
                                    // File Explorer of Windows until our own arrives (phase 5).
                                    is TileKind.Folder -> WindowsShell.open(WindowsShell.folder(kind.folder))
                                }
                            },
                            onSignOut = onSignOut,
                        )
                        Screen.Desktop -> DesktopScreen(wallpaper) { state.screen = Screen.Start }
                    }
                }
            }
        }
    }
}

private const val SCREEN_FADE_MS = 200
