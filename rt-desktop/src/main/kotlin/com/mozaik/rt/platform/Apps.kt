package com.mozaik.rt.platform

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import java.io.File
import java.text.Collator
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext

/**
 * A program as the Windows Start menu lists it. [appId] is the Start menu's AppUserModelID (it
 * opens Store apps and desktop programs alike); [shortcut] is its .lnk file when there is one.
 */
data class InstalledApp(val name: String, val appId: String?, val shortcut: File?)

/**
 * The programs installed on Windows: Get-StartApps (everything the Start menu shows, Store apps
 * included), with the Start menu shortcuts for icons, or the shortcuts alone without PowerShell.
 */
object AppCatalog {
    private val _apps = MutableStateFlow<List<InstalledApp>>(emptyList())
    val apps: StateFlow<List<InstalledApp>> = _apps

    private val collator = Collator.getInstance(Locale.forLanguageTag("pt-BR")).apply { strength = Collator.PRIMARY }

    /**
     * Mozaik RT's own apps (appId "mozaik:..."): listed with the Windows programs, opened by
     * [internalLauncher] inside the environment.
     */
    private val internal = mutableListOf<Pair<InstalledApp, androidx.compose.ui.graphics.vector.ImageVector>>()
    var internalLauncher: (String) -> Unit = {}

    fun registerInternal(name: String, appId: String, glyph: androidx.compose.ui.graphics.vector.ImageVector) {
        if (internal.none { it.first.appId == appId }) internal += InstalledApp(name, appId, null) to glyph
    }

    suspend fun load() {
        val list = withContext(Dispatchers.IO) { runCatching { read() }.getOrDefault(emptyList()) }
        publish(list)
    }

    /** For offscreen snapshots and tests. */
    fun setForPreview(list: List<InstalledApp>) = publish(list)

    private fun publish(list: List<InstalledApp>) {
        _apps.value = (internal.map { it.first } + list).sortedWith(compareBy(collator) { it.name })
    }

    fun find(appId: String?, name: String): InstalledApp? =
        _apps.value.firstOrNull { appId != null && it.appId == appId } ?: _apps.value.firstOrNull { it.name == name }

    private fun read(): List<InstalledApp> {
        if (!WindowsShell.isWindows) return emptyList()
        val shortcuts = shortcuts().associateBy { it.nameWithoutExtension }
        val started = startApps()
        if (started.isEmpty()) return shortcuts.map { (name, file) -> InstalledApp(name, null, file) }
        return started.map { (name, id) -> InstalledApp(name, id, shortcuts[name]) }
    }

    private fun startApps(): List<Pair<String, String>> = runCatching {
        val script = "[Console]::OutputEncoding=[Text.Encoding]::UTF8; Get-StartApps | ForEach-Object { \$_.Name + \"`t\" + \$_.AppID }"
        val p = ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive", "-Command", script).redirectErrorStream(true).start()
        val lines = p.inputStream.bufferedReader(Charsets.UTF_8).readLines()
        p.waitFor()
        lines.mapNotNull { line ->
            val parts = line.split('\t')
            if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) parts[0].trim() to parts[1].trim() else null
        }.distinctBy { it.second }
    }.getOrDefault(emptyList())

    private fun shortcuts(): List<File> {
        val roots = listOfNotNull(
            System.getenv("ProgramData")?.let { File(it, "Microsoft\\Windows\\Start Menu\\Programs") },
            System.getenv("APPDATA")?.let { File(it, "Microsoft\\Windows\\Start Menu\\Programs") },
        )
        return roots.filter { it.isDirectory }.flatMap { root ->
            root.walkTopDown().maxDepth(4).filter { it.isFile && it.extension.equals("lnk", ignoreCase = true) }.toList()
        }
    }

    /** Opens the program: through its AppUserModelID, else its shortcut. */
    fun launch(app: InstalledApp): Boolean = runCatching {
        when {
            app.appId?.startsWith(INTERNAL) == true -> {
                internalLauncher(app.appId)
                true
            }
            app.appId != null -> {
                ProcessBuilder("explorer.exe", "shell:AppsFolder\\${app.appId}").start()
                true
            }
            app.shortcut != null -> WindowsShell.open(app.shortcut)
            else -> false
        }
    }.getOrDefault(false)

    /** Icon and tile colour of a program, computed once. */
    class Look(val icon: ImageBitmap?, val color: Color?, val glyph: androidx.compose.ui.graphics.vector.ImageVector? = null)

    private const val INTERNAL = "mozaik:"

    /** Tile colour of Mozaik RT's own desktop apps. */
    private val InternalColor = Color(0xFF2B579A)

    private val looks = ConcurrentHashMap<String, Look>()

    suspend fun look(app: InstalledApp): Look = internal.firstOrNull { it.first.appId == app.appId }?.let { Look(null, InternalColor, it.second) }
        ?: looks[app.name] ?: withContext(Dispatchers.IO) {
        val image = app.shortcut?.let { WindowsShell.icon(it, 48) }
        Look(image?.toComposeImageBitmap(), image?.let { WindowsShell.dominantColor(it) }).also { looks[app.name] = it }
    }
}
