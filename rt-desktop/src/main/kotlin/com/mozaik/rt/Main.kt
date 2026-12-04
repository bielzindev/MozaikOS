package com.mozaik.rt

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.mozaik.rt.shell.RtShell
import com.wpreborn.core.BackDispatcher

/**
 * Mozaik RT runs full screen, like the Windows RT shell. F11 switches to a window (for working
 * next to other programs) and back; Escape closes the topmost flyout.
 */
fun main() = application {
    val state = rememberWindowState(placement = WindowPlacement.Fullscreen, width = 1366.dp, height = 768.dp)
    Window(
        onCloseRequest = ::exitApplication,
        state = state,
        title = "Mozaik RT",
        undecorated = true,
        onKeyEvent = { event ->
            if (event.type != KeyEventType.KeyDown) return@Window false
            when (event.key) {
                Key.F11 -> {
                    state.placement = if (state.placement == WindowPlacement.Fullscreen) WindowPlacement.Floating else WindowPlacement.Fullscreen
                    true
                }
                Key.Escape -> BackDispatcher.dispatch()
                else -> false
            }
        },
    ) {
        RtShell(onSignOut = ::exitApplication)
    }
}
