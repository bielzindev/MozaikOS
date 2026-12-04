package com.mozaik.rt.platform

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.graphics.toComposeImageBitmap
import java.awt.Desktop
import java.awt.image.BufferedImage
import java.io.File
import javax.swing.filechooser.FileSystemView

/**
 * What the shell reads from the real Windows installation: the user, their folders, the desktop
 * wallpaper and the icons of files and programs. Everything degrades gracefully on other systems.
 */
object WindowsShell {
    val isWindows: Boolean = System.getProperty("os.name").orEmpty().startsWith("Windows")

    /** The signed-in user's name, as Windows shows it on the Start screen. */
    val userName: String = System.getProperty("user.name").orEmpty().ifBlank { "Usuário" }

    private val home = File(System.getProperty("user.home"))

    /**
     * The user's libraries. Documents comes from the shell (it follows OneDrive and folder
     * redirection); the others use the standard profile folders.
     */
    fun folder(kind: UserFolder): File {
        val documents = runCatching { FileSystemView.getFileSystemView().defaultDirectory }.getOrNull()
        return when (kind) {
            UserFolder.Documents -> documents?.takeIf { it.isDirectory } ?: File(home, "Documents")
            UserFolder.Pictures -> File(home, "Pictures")
            UserFolder.Music -> File(home, "Music")
            UserFolder.Videos -> File(home, "Videos")
            UserFolder.Downloads -> File(home, "Downloads")
        }
    }

    /** Opens a file or folder with its Windows program (folders open in File Explorer). */
    fun open(file: File): Boolean = runCatching {
        if (!Desktop.isDesktopSupported()) return false
        Desktop.getDesktop().open(file)
        true
    }.getOrDefault(false)

    /** The current desktop wallpaper, or null (solid colour background, or not on Windows). */
    fun wallpaper(): ImageBitmap? {
        val candidates = buildList {
            System.getenv("APPDATA")?.let { add(File(it, "Microsoft\\Windows\\Themes\\TranscodedWallpaper")) }
            registryWallpaper()?.let { add(File(it)) }
        }
        return candidates.firstOrNull { it.isFile && it.length() > 0 }?.let { decode(it) }
    }

    private fun registryWallpaper(): String? = registryString("HKCU\\Control Panel\\Desktop", "WallPaper")

    /** The solid desktop colour chosen in Windows (shown when there is no wallpaper). */
    fun desktopColor(): Color? {
        val rgb = registryString("HKCU\\Control Panel\\Colors", "Background")?.split(' ')?.mapNotNull { it.toIntOrNull() }
        return rgb?.takeIf { it.size == 3 }?.let { (r, g, b) -> Color(r, g, b) }
    }

    private fun registryString(key: String, value: String): String? {
        if (!isWindows) return null
        return runCatching {
            val p = ProcessBuilder("reg", "query", key, "/v", value).redirectErrorStream(true).start()
            val out = p.inputStream.bufferedReader().readText()
            p.waitFor()
            Regex(Regex.escape(value) + "\\s+REG_SZ\\s+(.+)").find(out)?.groupValues?.get(1)?.trim()?.takeIf { it.isNotEmpty() }
        }.getOrNull()
    }

    private fun decode(file: File): ImageBitmap? = runCatching {
        org.jetbrains.skia.Image.makeFromEncoded(file.readBytes()).toComposeImageBitmap()
    }.getOrNull()

    /** The average colour of a picture (Windows 8 "automatic" window colour). */
    fun averageColor(image: ImageBitmap): Color? = runCatching {
        val awt = image.toAwtImage()
        var r = 0L
        var g = 0L
        var b = 0L
        var n = 0L
        val step = maxOf(1, minOf(awt.width, awt.height) / 48)
        for (y in 0 until awt.height step step) for (x in 0 until awt.width step step) {
            val p = awt.getRGB(x, y)
            r += p shr 16 and 0xFF
            g += p shr 8 and 0xFF
            b += p and 0xFF
            n++
        }
        Color((r / n).toInt(), (g / n).toInt(), (b / n).toInt())
    }.getOrNull()

    /** The icon Windows shows for a file, folder or program, at [size] pixels. */
    fun icon(file: File, size: Int): BufferedImage? = runCatching {
        val icon = FileSystemView.getFileSystemView().getSystemIcon(file, size, size) ?: return null
        val image = BufferedImage(icon.iconWidth, icon.iconHeight, BufferedImage.TYPE_INT_ARGB)
        val g = image.createGraphics()
        icon.paintIcon(null, g, 0, 0)
        g.dispose()
        image
    }.getOrNull()

    /**
     * The dominant colour of an icon: Windows 8.1 gives a desktop program's tile the main colour
     * of its icon. Transparent and near-grey pixels don't count.
     */
    fun dominantColor(image: BufferedImage): Color? {
        val buckets = HashMap<Int, Int>()
        for (y in 0 until image.height) for (x in 0 until image.width) {
            val argb = image.getRGB(x, y)
            if ((argb ushr 24) < 200) continue
            val r = argb shr 16 and 0xFF
            val g = argb shr 8 and 0xFF
            val b = argb and 0xFF
            if (maxOf(r, g, b) - minOf(r, g, b) < 40) continue
            val key = (r shr 5 shl 6) or (g shr 5 shl 3) or (b shr 5)
            buckets[key] = (buckets[key] ?: 0) + 1
        }
        val key = buckets.maxByOrNull { it.value }?.key ?: return null
        fun channel(bits: Int) = (bits shl 5) + 16
        return Color(channel(key shr 6 and 7), channel(key shr 3 and 7), channel(key and 7))
    }
}

enum class UserFolder { Documents, Pictures, Music, Videos, Downloads }
