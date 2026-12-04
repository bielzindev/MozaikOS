package com.mozaik.rt.start

import com.mozaik.rt.platform.UserFolder

/** Tile sizes of Windows 8.1, in grid units (a unit is a small tile plus its gutter). */
enum class TileSize(val w: Int, val h: Int) {
    Small(1, 1),
    Medium(2, 2),
    Wide(4, 2),
    Large(4, 4),
}

sealed interface TileKind {
    /** The sizes this tile offers under "Resize", as in Windows 8.1. */
    val sizes: List<TileSize>

    /** Stable key: one tile per kind on Start. */
    val key: String

    /** The Desktop tile: shows the wallpaper and opens the desktop. */
    data object Desktop : TileKind {
        override val sizes = listOf(TileSize.Medium, TileSize.Wide)
        override val key = "desktop"
    }

    /** The user's pictures, cycling on the tile. */
    data object Photos : TileKind {
        override val sizes = TileSize.entries.toList()
        override val key = "photos"
    }

    /** A pinned folder of the user. */
    data class Folder(val folder: UserFolder) : TileKind {
        override val sizes = listOf(TileSize.Small, TileSize.Medium)
        override val key = "folder:${folder.name}"
    }

    /** A pinned program (desktop programs only have small and medium tiles in Windows 8.1). */
    data class App(val appId: String?, val name: String) : TileKind {
        override val sizes = listOf(TileSize.Small, TileSize.Medium)
        override val key = "app:${appId ?: name}"
    }
}

data class TileSpec(val size: TileSize, val kind: TileKind) {
    val id: String get() = kind.key
}

data class TileGroup(val tiles: List<TileSpec>)

data class PlacedTile(val tile: TileSpec, val col: Int, val row: Int)

class GroupLayout(val tiles: List<PlacedTile>, val cols: Int)

/**
 * Packs a group the way Windows 8.1 does: the group is cut into 4-unit wide columns (the width of
 * a wide tile), each filled top to bottom before the next one starts.
 */
fun packGroup(tiles: List<TileSpec>, rows: Int): GroupLayout {
    val taken = HashSet<Long>()
    fun key(c: Int, r: Int) = c.toLong() shl 32 or r.toLong()
    fun free(c: Int, r: Int, s: TileSize) =
        (0 until s.w).all { dx -> (0 until s.h).all { dy -> key(c + dx, r + dy) !in taken } }

    val placed = ArrayList<PlacedTile>()
    var cols = 0
    var firstBand = 0
    for (tile in tiles) {
        val s = tile.size
        var band = firstBand
        var spot: Pair<Int, Int>? = null
        while (spot == null) {
            search@ for (r in 0..rows - s.h) {
                for (c in band * 4..band * 4 + 4 - s.w) {
                    if (free(c, r, s)) {
                        spot = c to r
                        break@search
                    }
                }
            }
            if (spot == null) band++
        }
        val (c, r) = spot
        for (dx in 0 until s.w) for (dy in 0 until s.h) taken += key(c + dx, r + dy)
        placed += PlacedTile(tile, c, r)
        cols = maxOf(cols, c + s.w)
        // Tiles keep their order: a later tile never goes back into an earlier column.
        firstBand = band
    }
    return GroupLayout(placed, cols)
}

/** The tiles a new user starts with: the desktop, pictures and their libraries. */
val DefaultGroups = listOf(
    TileGroup(
        listOf(
            TileSpec(TileSize.Wide, TileKind.Desktop),
            TileSpec(TileSize.Wide, TileKind.Photos),
            TileSpec(TileSize.Medium, TileKind.Folder(UserFolder.Documents)),
            TileSpec(TileSize.Medium, TileKind.Folder(UserFolder.Downloads)),
        ),
    ),
    TileGroup(
        listOf(
            TileSpec(TileSize.Medium, TileKind.Folder(UserFolder.Pictures)),
            TileSpec(TileSize.Medium, TileKind.Folder(UserFolder.Music)),
            TileSpec(TileSize.Medium, TileKind.Folder(UserFolder.Videos)),
        ),
    ),
)
