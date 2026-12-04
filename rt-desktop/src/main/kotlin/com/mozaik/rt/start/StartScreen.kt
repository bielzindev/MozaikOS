package com.mozaik.rt.start

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.paddingFromBaseline
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.mozaik.rt.platform.WindowsShell
import com.mozaik.rt.shell.RtColors
import com.mozaik.rt.shell.RtMetrics
import com.mozaik.rt.shell.RtType
import com.mozaik.rt.shell.Strings
import com.wpreborn.core.icons.WpIcons
import com.wpreborn.core.motion.slideInStaggered
import com.wpreborn.core.ui.WpIcon
import com.wpreborn.core.ui.wpClickable

/**
 * The Windows 8.1 Start screen: "Start" and the user at the top, groups of tiles scrolling
 * sideways (the mouse wheel scrolls them too).
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun StartScreen(
    groups: List<TileGroup>,
    wallpaper: ImageBitmap?,
    onOpen: (TileSpec) -> Unit,
    onSignOut: () -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize().background(RtColors.StartBackground)) {
        // As many grid rows as fit between the header and the bottom margin, in whole medium tiles.
        val units = ((maxHeight - RtMetrics.TilesTop - RtMetrics.TilesBottom) / RtMetrics.Unit).toInt()
        val rows = (units - units % 2).coerceAtLeast(4)

        BasicText(
            Strings.Start,
            style = RtType.StartTitle,
            modifier = Modifier.padding(start = RtMetrics.Left).paddingFromBaseline(top = RtMetrics.TitleBaseline),
        )
        UserTile(Modifier.align(Alignment.TopEnd).padding(end = RtMetrics.Right), onSignOut)

        val scroll = rememberScrollState()
        Row(
            Modifier
                .fillMaxSize()
                .padding(top = RtMetrics.TilesTop)
                .onPointerEvent(PointerEventType.Scroll) { event ->
                    val delta = event.changes.firstOrNull()?.scrollDelta ?: return@onPointerEvent
                    if (delta.y != 0f) scroll.dispatchRawDelta(delta.y * WHEEL_STEP)
                }
                .horizontalScroll(scroll)
                .padding(start = RtMetrics.Left, end = RtMetrics.Left),
            horizontalArrangement = Arrangement.spacedBy(RtMetrics.GroupGap),
        ) {
            groups.forEachIndexed { index, group ->
                TileGroupView(group, rows, wallpaper, onOpen, Modifier.slideInStaggered(index))
            }
        }
    }
}

/** Pixels per wheel notch. */
private const val WHEEL_STEP = 100f

@Composable
private fun TileGroupView(group: TileGroup, rows: Int, wallpaper: ImageBitmap?, onOpen: (TileSpec) -> Unit, modifier: Modifier) {
    val layout = remember(group, rows) { packGroup(group.tiles, rows) }
    Box(modifier.size(RtMetrics.Unit * layout.cols - RtMetrics.Gutter, RtMetrics.Unit * rows - RtMetrics.Gutter)) {
        for (p in layout.tiles) {
            Box(
                Modifier
                    .offset(RtMetrics.Unit * p.col, RtMetrics.Unit * p.row)
                    .size(RtMetrics.Unit * p.tile.size.w - RtMetrics.Gutter, RtMetrics.Unit * p.tile.size.h - RtMetrics.Gutter),
            ) {
                TileView(p.tile, wallpaper) { onOpen(p.tile) }
            }
        }
    }
}

@Composable
private fun TileView(tile: TileSpec, wallpaper: ImageBitmap?, onClick: () -> Unit) {
    when (val kind = tile.kind) {
        TileKind.Desktop -> TileFrame(Strings.Desktop, remember { WindowsShell.desktopColor() } ?: RtColors.DesktopBackground, onClick) {
            if (wallpaper != null) {
                Image(wallpaper, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            }
        }
        is TileKind.Folder -> {
            val folder = remember(kind) { WindowsShell.folder(kind.folder) }
            val icon = remember(folder) { WindowsShell.icon(folder, 48) }
            val color = remember(icon) { icon?.let { WindowsShell.dominantColor(it) }?.copy(alpha = 1f) ?: FolderFallback }
            val bitmap = remember(icon) { icon?.toComposeImageBitmap() }
            TileFrame(Strings.folder(kind.folder), color, onClick) {
                if (bitmap != null) {
                    Image(bitmap, null, Modifier.align(Alignment.Center).offset(y = (-6).dp).size(48.dp))
                } else {
                    WpIcon(WpIcons.Folder, Modifier.align(Alignment.Center).offset(y = (-6).dp), tint = Color.White, size = 40.dp)
                }
            }
        }
    }
}

/** Tile of a folder whose icon gave no colour (the yellow of the Windows folder icon). */
private val FolderFallback = Color(0xFFD8A01E)

/** A tile: its colour, the content, and the name at the bottom left. Pressing tilts it. */
@Composable
private fun TileFrame(label: String, color: Color, onClick: () -> Unit, content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit) {
    Box(Modifier.fillMaxSize().wpClickable(onClick = onClick).background(color)) {
        content()
        BasicText(
            label,
            style = RtType.TileLabel,
            maxLines = 1,
            modifier = Modifier.align(Alignment.BottomStart).padding(start = 8.dp, bottom = 6.dp, end = 8.dp),
        )
    }
}

/** The user at the top right; clicking opens the account menu. */
@Composable
private fun UserTile(modifier: Modifier, onSignOut: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    Box(modifier) {
        Row(Modifier.wpClickable(tilt = false) { menu = true }, verticalAlignment = Alignment.Top) {
            BasicText(
                WindowsShell.userName,
                style = RtType.UserName,
                modifier = Modifier.paddingFromBaseline(top = RtMetrics.UserBaseline),
            )
            Spacer(Modifier.width(12.dp))
            Box(
                Modifier.padding(top = RtMetrics.UserPictureTop).size(RtMetrics.UserPicture).background(Color(0xFF4F4F4F)),
                contentAlignment = Alignment.Center,
            ) {
                WpIcon(WpIcons.People, tint = Color.White, size = 28.dp)
            }
        }
        if (menu) {
            Popup(
                alignment = Alignment.TopEnd,
                offset = androidx.compose.ui.unit.IntOffset(0, 90),
                onDismissRequest = { menu = false },
                properties = PopupProperties(focusable = true),
            ) {
                Column(Modifier.width(220.dp).background(RtColors.FlyoutBackground).padding(vertical = 4.dp)) {
                    MenuCommand(Strings.SignOut) {
                        menu = false
                        onSignOut()
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuCommand(text: String, onClick: () -> Unit) {
    val hover = remember { MutableInteractionSource() }
    val hovered by hover.collectIsHoveredAsState()
    BasicText(
        text,
        style = RtType.Body.copy(color = RtColors.FlyoutText),
        modifier = Modifier
            .fillMaxWidth()
            .hoverable(hover)
            .background(if (hovered) RtColors.FlyoutHover else Color.Transparent)
            .wpClickable(tilt = false, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 10.dp),
    )
}
