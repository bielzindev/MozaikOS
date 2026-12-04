package com.wpreborn.core

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp

actual fun uptimeMillis(): Long = System.nanoTime() / 1_000_000

/** The shell's window size, provided by the desktop at its root. */
val LocalScreenSize = compositionLocalOf { DpSize(1366.dp, 768.dp) }

@Composable
actual fun screenSizeDp(): DpSize = LocalScreenSize.current

/**
 * Escape closes the innermost overlay. Handlers stack: the last one registered (the topmost
 * overlay) gets the key, like the back key on the phone.
 */
object BackDispatcher {
    private val handlers = ArrayList<() -> Boolean>()

    fun register(handler: () -> Boolean): () -> Unit {
        handlers += handler
        return { handlers -= handler }
    }

    /** Called by the shell on Escape. Returns true when an overlay took it. */
    fun dispatch(): Boolean = handlers.asReversed().any { it() }
}

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) {
    val current = rememberUpdatedState(onBack)
    val on = rememberUpdatedState(enabled)
    DisposableEffect(Unit) {
        BackDispatcher.register {
            if (on.value) {
                current.value()
                true
            } else {
                false
            }
        }.let { unregister -> onDispose { unregister() } }
    }
}
