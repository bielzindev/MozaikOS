package com.mozaik.rt.dev

import androidx.compose.runtime.remember
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import com.mozaik.rt.shell.RtShell
import com.mozaik.rt.shell.Screen
import com.mozaik.rt.shell.ShellState
import java.io.File
import org.jetbrains.skia.EncodedImageFormat

/**
 * Renders the shell offscreen at common screen sizes and writes PNG files to the folder given as
 * the first argument. Used by `gradlew :rt-desktop:snapshot` to check layouts on any machine.
 */
fun main(args: Array<String>) {
    val out = File(args.firstOrNull() ?: "snapshots").apply { mkdirs() }
    val sizes = listOf(1366 to 768, 1920 to 1080)
    for ((w, h) in sizes) for (screen in Screen.entries) {
        val scene = ImageComposeScene(w, h, Density(1f)) {
            RtShell(state = remember { ShellState(screen) }, onSignOut = {})
        }
        // Real time passes between frames: the entrance animations wait with delay().
        var t = 0L
        repeat(40) {
            scene.render(t)
            Thread.sleep(40)
            t += 40_000_000L
        }
        val image = scene.render(t)
        val png = image.encodeToData(EncodedImageFormat.PNG)!!.bytes
        File(out, "${screen.name.lowercase()}-${w}x$h.png").writeBytes(png)
        scene.close()
    }
    println("snapshots in ${out.absolutePath}")
    System.exit(0)
}
