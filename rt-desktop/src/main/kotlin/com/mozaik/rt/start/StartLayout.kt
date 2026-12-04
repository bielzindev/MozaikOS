package com.mozaik.rt.start

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.mozaik.rt.platform.InstalledApp
import com.mozaik.rt.platform.UserFolder
import java.io.File

/**
 * The tiles on Start, kept in a text file in the user's profile (one tile per line:
 * group, size, kind). Every change is saved at once.
 */
class StartLayout(private val file: File?) {
    var groups by mutableStateOf(load())
        private set

    fun isPinned(kind: TileKind) = groups.any { g -> g.tiles.any { it.id == kind.key } }

    /** Pins a program at the end of the last group, as a medium tile. */
    fun pin(app: InstalledApp) {
        val kind = TileKind.App(app.appId, app.name)
        if (isPinned(kind)) return
        val tile = TileSpec(TileSize.Medium, kind)
        groups = if (groups.isEmpty()) listOf(TileGroup(listOf(tile))) else groups.dropLast(1) + groups.last().let { TileGroup(it.tiles + tile) }
        save()
    }

    fun unpin(ids: Set<String>) {
        groups = groups.map { g -> TileGroup(g.tiles.filter { it.id !in ids }) }.filter { it.tiles.isNotEmpty() }
        save()
    }

    fun resize(id: String, size: TileSize) {
        groups = groups.map { g -> TileGroup(g.tiles.map { if (it.id == id) it.copy(size = size) else it }) }
        save()
    }

    private fun load(): List<TileGroup> {
        val lines = file?.takeIf { it.isFile }?.let { runCatching { it.readLines() }.getOrNull() } ?: return DefaultGroups
        val groups = sortedMapOf<Int, MutableList<TileSpec>>()
        for (line in lines) {
            val parts = line.split(SEP)
            if (parts.size < 3) continue
            val group = parts[0].toIntOrNull() ?: continue
            val size = runCatching { TileSize.valueOf(parts[1]) }.getOrNull() ?: continue
            val kind = decode(parts.drop(2)) ?: continue
            groups.getOrPut(group) { mutableListOf() } += TileSpec(size, kind)
        }
        return groups.values.map { TileGroup(it) }
    }

    private fun save() {
        val f = file ?: return
        runCatching {
            f.parentFile?.mkdirs()
            f.writeText(
                groups.flatMapIndexed { i, g -> g.tiles.map { t -> (listOf(i.toString(), t.size.name) + encode(t.kind)).joinToString(SEP) } }
                    .joinToString("\n"),
            )
        }
    }

    private fun encode(kind: TileKind): List<String> = when (kind) {
        TileKind.Desktop -> listOf("desktop")
        TileKind.Photos -> listOf("photos")
        is TileKind.Folder -> listOf("folder", kind.folder.name)
        is TileKind.App -> listOf("app", kind.appId.orEmpty(), kind.name)
    }

    private fun decode(p: List<String>): TileKind? = when (p[0]) {
        "desktop" -> TileKind.Desktop
        "photos" -> TileKind.Photos
        "folder" -> p.getOrNull(1)?.let { n -> UserFolder.entries.firstOrNull { it.name == n } }?.let { TileKind.Folder(it) }
        "app" -> if (p.size >= 3) TileKind.App(p[1].ifEmpty { null }, p[2]) else null
        else -> null
    }

    companion object {
        private const val SEP = "\u001F"

        /** %APPDATA%\MozaikRT\start.txt on Windows, ~/.mozaikrt/start.txt elsewhere. */
        fun defaultFile(): File {
            val base = System.getenv("APPDATA")?.let { File(it, "MozaikRT") } ?: File(System.getProperty("user.home"), ".mozaikrt")
            return File(base, "start.txt")
        }
    }
}
