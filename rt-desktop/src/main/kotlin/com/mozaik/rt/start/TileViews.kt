package com.mozaik.rt.start

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.input.pointer.PointerButton
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.ExperimentalComposeUiApi
import com.mozaik.rt.platform.AppCatalog
import com.mozaik.rt.platform.InstalledApp
import com.mozaik.rt.platform.UserFolder
import com.mozaik.rt.platform.WindowsShell
import com.mozaik.rt.shell.RtColors
import com.mozaik.rt.shell.RtType
import com.mozaik.rt.shell.Strings
import com.wpreborn.core.icons.WpIcons
import com.wpreborn.core.motion.WpDurations
import com.wpreborn.core.motion.WpEasing
import com.wpreborn.core.theme.Wp
import com.wpreborn.core.ui.WpIcon
import com.wpreborn.core.ui.wpClickable
import java.io.File
import javax.imageio.ImageIO
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** The content of a tile on Start. */
@Composable
fun TileView(
    tile: TileSpec,
    wallpaper: ImageBitmap?,
    selected: Boolean,
    onClick: () -> Unit,
    onSecondary: () -> Unit,
) {
    when (val kind = tile.kind) {
        TileKind.Desktop -> TileFrame(Strings.Desktop, remember { WindowsShell.desktopColor() } ?: RtColors.DesktopBackground, tile, selected, onClick, onSecondary) {
            if (wallpaper != null) Image(wallpaper, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
        TileKind.Photos -> TileFrame(Strings.Photos, PhotosColor, tile, selected, onClick, onSecondary) { PhotoCycle() }
        is TileKind.Folder -> {
            val folder = remember(kind) { WindowsShell.folder(kind.folder) }
            val icon = remember(folder) { WindowsShell.icon(folder, 48) }
            val color = remember(icon) { icon?.let { WindowsShell.dominantColor(it) } ?: FolderFallback }
            val bitmap = remember(icon) { icon?.toComposeImageBitmap() }
            TileFrame(Strings.folder(kind.folder), color, tile, selected, onClick, onSecondary) {
                TileIcon(bitmap, tile.size)
            }
        }
        is TileKind.App -> {
            val app = remember(kind) { AppCatalog.find(kind.appId, kind.name) ?: InstalledApp(kind.name, kind.appId, null) }
            val look by produceState<AppCatalog.Look?>(null, app) { value = AppCatalog.look(app) }
            TileFrame(kind.name, look?.color ?: Wp.accent, tile, selected, onClick, onSecondary) {
                val glyph = look?.glyph
                if (glyph != null) {
                    WpIcon(glyph, Modifier.align(Alignment.Center).offset(y = if (tile.size == TileSize.Small) 0.dp else (-6).dp), tint = Color.White, size = if (tile.size == TileSize.Small) 28.dp else 40.dp)
                } else {
                    TileIcon(look?.icon, tile.size, initial = kind.name)
                }
            }
        }
    }
}

/** Tile of a folder whose icon gave no colour (the yellow of the Windows folder icon). */
private val FolderFallback = Color(0xFFD8A01E)

/** The Photos tile before a picture is shown. */
private val PhotosColor = Color(0xFF008299)

/**
 * The icon of a folder or program, centred a little above the middle (the name sits below).
 * Small tiles show the icon alone. Programs without an icon show their initial.
 */
@Composable
private fun BoxScope.TileIcon(bitmap: ImageBitmap?, size: TileSize, initial: String? = null) {
    val iconSize: Dp = if (size == TileSize.Small) 32.dp else 48.dp
    val lift = if (size == TileSize.Small) 0.dp else (-6).dp
    val m = Modifier.align(Alignment.Center).offset(y = lift)
    when {
        bitmap != null -> Image(bitmap, null, m.size(iconSize))
        initial != null -> BasicText(initial.take(1).uppercase(), m, style = RtType.StartTitle)
        else -> WpIcon(WpIcons.Folder, m, tint = Color.White, size = iconSize * 0.85f)
    }
}

/**
 * A tile: its colour, the content, and the name at the bottom left (small tiles have no name).
 * Pressing tilts it; right-click selects it. A selected tile has a frame and a check mark.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun TileFrame(
    label: String,
    color: Color,
    tile: TileSpec,
    selected: Boolean,
    onClick: () -> Unit,
    onSecondary: () -> Unit,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        Modifier
            .fillMaxSize()
            .onPointerEvent(PointerEventType.Press) { e -> if (e.button == PointerButton.Secondary) onSecondary() }
            .wpClickable(onClick = onClick)
            .background(color)
            .clipToBounds(),
    ) {
        content()
        if (tile.size != TileSize.Small) {
            BasicText(
                label,
                style = RtType.TileLabel,
                maxLines = 1,
                modifier = Modifier.align(Alignment.BottomStart).padding(start = 8.dp, bottom = 6.dp, end = 8.dp),
            )
        }
        if (selected) SelectionMark()
    }
}

/** The selection of Windows 8.1: a frame in the accent colour and a check in the top right corner. */
@Composable
private fun BoxScope.SelectionMark() {
    val accent = Wp.accent
    Box(Modifier.matchParentSize().border(3.dp, accent))
    Canvas(Modifier.align(Alignment.TopEnd).size(28.dp)) {
        val tri = Path().apply {
            moveTo(0f, 0f)
            lineTo(size.width, 0f)
            lineTo(size.width, size.height)
            close()
        }
        drawPath(tri, accent)
        val s = size.width
        drawLine(Color.White, Offset(s * 0.52f, s * 0.30f), Offset(s * 0.64f, s * 0.42f), strokeWidth = 2.5f, cap = StrokeCap.Square)
        drawLine(Color.White, Offset(s * 0.64f, s * 0.42f), Offset(s * 0.86f, s * 0.16f), strokeWidth = 2.5f, cap = StrokeCap.Square)
    }
}

/**
 * The Photos live tile: pictures from the user's Pictures folder, each new one sliding up over the
 * last (the cycle tile motion of Mozaik: 850 ms, cubic ease-out).
 */
@Composable
private fun BoxScope.PhotoCycle() {
    val files by produceState(emptyList<File>()) { value = withContext(Dispatchers.IO) { pictures() } }
    var current by remember { mutableStateOf<ImageBitmap?>(null) }
    var next by remember { mutableStateOf<ImageBitmap?>(null) }
    val slide = remember { Animatable(0f) }
    LaunchedEffect(files) {
        if (files.isEmpty()) return@LaunchedEffect
        var i = Random.nextInt(files.size)
        current = withContext(Dispatchers.IO) { thumbnail(files[i]) }
        while (files.size > 1) {
            delay(PHOTO_INTERVAL_MS + Random.nextLong(PHOTO_JITTER_MS))
            i = (i + 1) % files.size
            next = withContext(Dispatchers.IO) { thumbnail(files[i]) } ?: continue
            slide.snapTo(0f)
            slide.animateTo(1f, tween(WpDurations.Flip, easing = WpEasing.CubicOut))
            current = next
            next = null
            slide.snapTo(0f)
        }
    }
    current?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
    next?.let {
        Image(
            it,
            null,
            Modifier.fillMaxSize().graphicsLayer { translationY = (1f - slide.value) * size.height },
            contentScale = ContentScale.Crop,
        )
    }
}

private const val PHOTO_INTERVAL_MS = 6_000L
private const val PHOTO_JITTER_MS = 3_000L
private val PictureTypes = setOf("jpg", "jpeg", "png", "bmp", "gif")

private fun pictures(): List<File> =
    WindowsShell.folder(UserFolder.Pictures).takeIf { it.isDirectory }?.walkTopDown()?.maxDepth(3)
        ?.filter { it.isFile && it.extension.lowercase() in PictureTypes }?.take(200)?.toList()?.shuffled().orEmpty()

/** Decodes a picture at about tile size (subsampled), so big photos don't fill the memory. */
private fun thumbnail(file: File, target: Int = 600): ImageBitmap? = runCatching {
    ImageIO.createImageInputStream(file).use { input ->
        val reader = ImageIO.getImageReaders(input).asSequence().firstOrNull() ?: return null
        try {
            reader.input = input
            val step = maxOf(1, minOf(reader.getWidth(0), reader.getHeight(0)) / target)
            val param = reader.defaultReadParam.apply { setSourceSubsampling(step, step, 0, 0) }
            reader.read(0, param).toComposeImageBitmap()
        } finally {
            reader.dispose()
        }
    }
}.getOrNull()
