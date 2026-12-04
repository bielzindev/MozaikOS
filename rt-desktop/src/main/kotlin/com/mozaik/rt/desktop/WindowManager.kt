package com.mozaik.rt.desktop

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * A window on the desktop. Position and size are in dp inside the desktop area (above the
 * taskbar). [content] draws the client area; [onCloseRequest] may refuse closing (unsaved work).
 */
class DesktopWindow(
    val id: Int,
    title: String,
    val icon: ImageVector,
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    val content: @Composable (DesktopWindow) -> Unit,
) {
    var title by mutableStateOf(title)
    var x by mutableStateOf(x)
    var y by mutableStateOf(y)
    var w by mutableStateOf(w)
    var h by mutableStateOf(h)
    var minimized by mutableStateOf(false)
    var maximized by mutableStateOf(false)

    /** Asked before the window closes; return false to keep it open (it then asks the user). */
    var onCloseRequest: () -> Boolean = { true }
}

/** The windows of the desktop, back to front, and which one is active. */
class WindowManager {
    val windows = mutableStateListOf<DesktopWindow>()
    var active by mutableStateOf<DesktopWindow?>(null)
        private set
    private var nextId = 1

    /**
     * Opens a window, cascading from the last one like Windows does (each new window 26 px lower
     * and to the right).
     */
    fun open(title: String, icon: ImageVector, w: Float = 640f, h: Float = 440f, content: @Composable (DesktopWindow) -> Unit): DesktopWindow {
        val n = windows.count { !it.minimized } % 8
        val win = DesktopWindow(nextId++, title, icon, 80f + n * CASCADE, 60f + n * CASCADE, w, h, content)
        windows += win
        active = win
        return win
    }

    fun focus(win: DesktopWindow) {
        win.minimized = false
        if (windows.lastOrNull() != win) {
            windows.remove(win)
            windows += win
        }
        active = win
    }

    fun minimize(win: DesktopWindow) {
        win.minimized = true
        if (active == win) active = windows.lastOrNull { !it.minimized && it != win }
    }

    fun toggleMaximize(win: DesktopWindow) {
        win.maximized = !win.maximized
        focus(win)
    }

    /** Closes the window when its content agrees. */
    fun close(win: DesktopWindow) {
        if (!win.onCloseRequest()) return
        forceClose(win)
    }

    fun forceClose(win: DesktopWindow) {
        windows.remove(win)
        if (active == win) active = windows.lastOrNull { !it.minimized }
    }

    /** The taskbar button: restores a minimized or inactive window, minimizes the active one. */
    fun taskbarClick(win: DesktopWindow) {
        if (active == win && !win.minimized) minimize(win) else focus(win)
    }

    private companion object {
        const val CASCADE = 26f
    }
}
