package com.mozaik.rt.dev

import androidx.compose.runtime.remember
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import com.mozaik.rt.platform.AppCatalog
import com.mozaik.rt.platform.InstalledApp
import com.mozaik.rt.shell.RtShell
import com.mozaik.rt.shell.Screen
import com.mozaik.rt.shell.ShellState
import java.io.File
import org.jetbrains.skia.EncodedImageFormat

/**
 * Renders the shell offscreen and writes PNG files to the folder given as the first argument.
 * Used by `gradlew :rt-desktop:snapshot` to check layouts on any machine (sample programs stand in
 * for the Windows Start menu).
 */
fun main(args: Array<String>) {
    val out = File(args.firstOrNull() ?: "snapshots").apply { mkdirs() }
    // A sample profile, so the desktop has icons to show.
    val home = kotlin.io.path.createTempDirectory("rt-home").toFile()
    File(home, "Desktop").apply {
        mkdirs()
        File(this, "Projetos").mkdir()
        File(this, "Lista de compras.txt").writeText("arroz\nfeijão\ncafé")
        File(this, "Relatório anual 2014.docx").writeText("")
        File(this, "Notas.txt").writeText("")
    }
    System.setProperty("user.home", home.absolutePath)
    AppCatalog.setForPreview(
        listOf(
            "Bloco de Notas", "Calculadora", "Configurações", "Explorador de Arquivos", "Ferramenta de Captura",
            "Google Chrome", "Microsoft Edge", "Microsoft Store", "Mozaik RT", "Paint", "Prompt de Comando",
            "Spotify", "Steam", "Visual Studio Code", "VLC media player", "WhatsApp", "Windows PowerShell", "Word", "Xbox",
            "7-Zip File Manager", "Adobe Acrobat", "Audacity", "Discord", "Excel", "GIMP", "OneNote", "Outlook", "PowerPoint",
        ).map { InstalledApp(it, it, null) },
    )
    val shots: List<Pair<String, (ShellState) -> Unit>> = listOf(
        "start" to {},
        "selection" to { it.hub.selectedTiles.add("desktop") },
        "apps" to { it.hub.appsView = true },
        "search" to { it.hub.openSearch("o") },
        "desktop" to { it.screen = Screen.Desktop },
        "windows" to { st ->
            st.screen = Screen.Desktop
            com.mozaik.rt.apps.Notepad.open(st.wm, File(home, "Desktop/Lista de compras.txt"))
            com.mozaik.rt.apps.Notepad.open(st.wm)
        },
    )
    for ((w, h) in listOf(1366 to 768, 1920 to 1080)) for ((name, setup) in shots) {
        val scene = ImageComposeScene(w, h, Density(1f)) {
            RtShell(state = remember { ShellState(layoutFile = null).also(setup) }, loadApps = false, onSignOut = {})
        }
        // Real time passes between frames: entrance animations wait with delay().
        var t = 0L
        repeat(40) {
            scene.render(t)
            Thread.sleep(40)
            t += 40_000_000L
        }
        val png = scene.render(t).encodeToData(EncodedImageFormat.PNG)!!.bytes
        File(out, "$name-${w}x$h.png").writeBytes(png)
        scene.close()
    }
    println("snapshots in ${out.absolutePath}")
    System.exit(0)
}
