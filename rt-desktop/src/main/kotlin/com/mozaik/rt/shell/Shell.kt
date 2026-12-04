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
import com.mozaik.rt.platform.AppCatalog
import com.mozaik.rt.platform.WindowsShell
import com.mozaik.rt.start.LoadApps
import com.mozaik.rt.start.StartHub
import com.mozaik.rt.start.StartHubState
import com.mozaik.rt.start.StartLayout
import com.mozaik.rt.start.TileKind
import com.wpreborn.core.LocalScreenSize
import com.wpreborn.core.theme.AccentColor
import com.wpreborn.core.theme.MetroTheme

enum class Screen { Start, Desktop }

class ShellState(initial: Screen = Screen.Start, layoutFile: java.io.File? = StartLayout.defaultFile()) {
    var screen by mutableStateOf(initial)
    val hub = StartHubState()
    val layout = StartLayout(layoutFile)
    val wm = com.mozaik.rt.desktop.WindowManager()
    val desktop = com.mozaik.rt.desktop.DesktopState()

    init {
        AppCatalog.registerInternal(com.mozaik.rt.apps.Notepad.Name, com.mozaik.rt.apps.Notepad.AppId, com.wpreborn.core.icons.WpIcons.Edit)
        // Mozaik RT's desktop apps open on the desktop, like desktop programs in Windows 8.1.
        AppCatalog.internalLauncher = { id ->
            when (id) {
                com.mozaik.rt.apps.Notepad.AppId -> {
                    screen = Screen.Desktop
                    com.mozaik.rt.apps.Notepad.open(wm)
                }
            }
        }
    }

    /** A key typed on Start opens the Search pane with that letter, as in Windows 8.1. */
    fun typed(c: Char): Boolean {
        if (screen != Screen.Start || hub.searchOpen || !c.isLetterOrDigit()) return false
        hub.clearSelection()
        hub.openSearch(c.toString())
        return true
    }
}

/** The whole environment: Start (tiles, Apps view, Search) and the desktop, on the shared Metro theme. */
@Composable
fun RtShell(
    state: ShellState = remember { ShellState() },
    wallpaper: ImageBitmap? = remember { WindowsShell.wallpaper() },
    loadApps: Boolean = true,
    onSignOut: () -> Unit,
) {
    if (loadApps) LoadApps()
    MetroTheme(dark = true, accent = AccentColor.Violet.color) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            CompositionLocalProvider(LocalScreenSize provides DpSize(maxWidth, maxHeight)) {
                Crossfade(state.screen, animationSpec = tween(SCREEN_FADE_MS), label = "screen") { screen ->
                    when (screen) {
                        Screen.Start -> StartHub(
                            state = state.hub,
                            layout = state.layout,
                            wallpaper = wallpaper,
                            onOpenTile = { tile ->
                                when (val kind = tile.kind) {
                                    TileKind.Desktop -> state.screen = Screen.Desktop
                                    // The Windows programs until our own apps arrive (phases 5 and 6).
                                    TileKind.Photos -> WindowsShell.open(WindowsShell.folder(com.mozaik.rt.platform.UserFolder.Pictures))
                                    is TileKind.Folder -> WindowsShell.open(WindowsShell.folder(kind.folder))
                                    is TileKind.App -> AppCatalog.find(kind.appId, kind.name)?.let { AppCatalog.launch(it) }
                                }
                            },
                            onLaunch = { AppCatalog.launch(it) },
                            onSignOut = onSignOut,
                        )
                        Screen.Desktop -> DesktopScreen(wallpaper, state.wm, state.desktop) { state.screen = Screen.Start }
                    }
                }
            }
        }
    }
}

private const val SCREEN_FADE_MS = 200
