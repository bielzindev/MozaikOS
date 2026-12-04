package com.mozaik.rt.start

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.paddingFromBaseline
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.mozaik.rt.platform.AppCatalog
import com.mozaik.rt.platform.InstalledApp
import com.mozaik.rt.platform.WindowsShell
import com.mozaik.rt.shell.RtColors
import com.mozaik.rt.shell.RtMetrics
import com.mozaik.rt.shell.RtType
import com.mozaik.rt.shell.Strings
import com.wpreborn.core.PlatformBackHandler
import com.wpreborn.core.icons.WpIcons
import com.wpreborn.core.motion.WpEasing
import com.wpreborn.core.motion.slideInStaggered
import com.wpreborn.core.ui.RoundButton
import com.wpreborn.core.ui.WpIcon
import com.wpreborn.core.ui.wpClickable
import kotlinx.coroutines.delay

/** Where Start is: the tiles or the Apps view below them, the Search pane, the selection. */
class StartHubState {
    var appsView by mutableStateOf(false)
    var searchOpen by mutableStateOf(false)
    var query by mutableStateOf("")
    val selectedTiles = mutableStateListOf<String>()
    var selectedApp by mutableStateOf<InstalledApp?>(null)

    fun openSearch(initial: String = "") {
        query = initial
        searchOpen = true
    }

    fun clearSelection() {
        selectedTiles.clear()
        selectedApp = null
    }
}

/**
 * Start in Windows 8.1: the tiles, and the Apps view one screen below them. Moving between them
 * slides the whole screen vertically (WinJS enterContent timing: 550 ms, decelerate curve).
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun StartHub(
    state: StartHubState,
    layout: StartLayout,
    wallpaper: ImageBitmap?,
    onOpenTile: (TileSpec) -> Unit,
    onLaunch: (InstalledApp) -> Unit,
    onSignOut: () -> Unit,
) {
    var moved by remember { mutableStateOf(0) }
    BoxWithConstraints(Modifier.fillMaxSize().background(RtColors.StartBackground).onPointerEvent(PointerEventType.Move) { moved++ }) {
        val height = maxHeight
        val page by animateFloatAsState(if (state.appsView) 1f else 0f, tween(PAGE_MS, easing = WpEasing.Decelerate), label = "page")
        Box(Modifier.fillMaxSize().graphicsLayer { translationY = -page * size.height }) {
            StartPage(state, layout, wallpaper, onOpenTile, onSignOut)
        }
        if (page > 0f) {
            Box(Modifier.fillMaxSize().graphicsLayer { translationY = (1f - page) * size.height }) {
                AppsView(state, layout, onLaunch)
            }
        }
        // The arrows between the two pages appear when the mouse moves, like in Windows 8.1.
        PageArrow(state, moved, Modifier.align(Alignment.BottomStart).padding(start = RtMetrics.Left, bottom = 24.dp))

        val tiles = state.selectedTiles.toList()
        val app = state.selectedApp
        if (tiles.isNotEmpty() && !state.appsView) {
            TileAppBar(tiles, layout, state, Modifier.align(Alignment.BottomStart))
        } else if (app != null && state.appsView) {
            val pinned = layout.isPinned(TileKind.App(app.appId, app.name))
            EdgeBar(
                left = listOf(
                    if (pinned) {
                        BarCommand(Strings.Unpin, WpIcons.Unpin) { layout.unpin(setOf(TileKind.App(app.appId, app.name).key)); state.clearSelection() }
                    } else {
                        BarCommand(Strings.Pin, WpIcons.Pin) { layout.pin(app); state.clearSelection() }
                    },
                ),
                right = listOf(BarCommand(Strings.ClearSelection, WpIcons.Close) { state.clearSelection() }),
                modifier = Modifier.align(Alignment.BottomStart),
            )
        }
        if (tiles.isNotEmpty() || app != null) PlatformBackHandler { state.clearSelection() }
        if (state.appsView) PlatformBackHandler { state.appsView = false }

        SearchPane(state, onLaunch, Modifier.align(Alignment.TopEnd), height)
    }
}

private const val PAGE_MS = 550

@Composable
private fun TileAppBar(ids: List<String>, layout: StartLayout, state: StartHubState, modifier: Modifier) {
    var resizeMenu by remember { mutableStateOf(false) }
    val single = ids.singleOrNull()?.let { id -> layout.groups.flatMap { it.tiles }.firstOrNull { it.id == id } }
    Box(modifier) {
        EdgeBar(
            left = buildList {
                add(BarCommand(Strings.Unpin, WpIcons.Unpin) { layout.unpin(ids.toSet()); state.clearSelection() })
                if (single != null && single.kind.sizes.size > 1) add(BarCommand(Strings.Resize, WpIcons.Resize) { resizeMenu = true })
            },
            right = listOf(BarCommand(Strings.ClearSelection, WpIcons.Close) { state.clearSelection() }),
        )
        if (resizeMenu && single != null) {
            FlyoutMenu(
                items = single.kind.sizes.map { size ->
                    (if (size == single.size) "✓ " else "") + Strings.size(size) to { layout.resize(single.id, size) }
                },
                offset = IntOffset(110, -8),
                alignment = Alignment.TopStart,
                onDismiss = { resizeMenu = false },
            )
        }
    }
}

/** The tiles page: "Start", the search button and the user at the top, groups of tiles below. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun StartPage(
    state: StartHubState,
    layout: StartLayout,
    wallpaper: ImageBitmap?,
    onOpenTile: (TileSpec) -> Unit,
    onSignOut: () -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // As many grid rows as fit between the header and the bottom margin, in whole medium tiles.
        val units = ((maxHeight - RtMetrics.TilesTop - RtMetrics.TilesBottom) / RtMetrics.Unit).toInt()
        val rows = (units - units % 2).coerceAtLeast(4)

        BasicText(
            Strings.Start,
            style = RtType.StartTitle,
            modifier = Modifier.padding(start = RtMetrics.Left).paddingFromBaseline(top = RtMetrics.TitleBaseline),
        )
        Row(Modifier.align(Alignment.TopEnd).padding(end = RtMetrics.Right), verticalAlignment = Alignment.Top) {
            // Windows 8.1 Update: the search button next to the user.
            Box(Modifier.padding(top = RtMetrics.UserPictureTop + 9.dp).size(30.dp).wpClickable(tilt = false) { state.openSearch() }, contentAlignment = Alignment.Center) {
                WpIcon(WpIcons.Search, tint = Color.White, size = 22.dp)
            }
            Spacer(Modifier.width(20.dp))
            UserTile(onSignOut)
        }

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
            layout.groups.forEachIndexed { index, group ->
                TileGroupView(group, rows, wallpaper, state, onOpenTile, Modifier.slideInStaggered(index))
            }
        }
    }
}

/** Pixels per wheel notch. */
const val WHEEL_STEP = 100f

@Composable
private fun TileGroupView(
    group: TileGroup,
    rows: Int,
    wallpaper: ImageBitmap?,
    state: StartHubState,
    onOpenTile: (TileSpec) -> Unit,
    modifier: Modifier,
) {
    val layout = remember(group, rows) { packGroup(group.tiles, rows) }
    Box(modifier.size(RtMetrics.Unit * layout.cols - RtMetrics.Gutter, RtMetrics.Unit * rows - RtMetrics.Gutter)) {
        for (p in layout.tiles) {
            Box(
                Modifier
                    .offset(RtMetrics.Unit * p.col, RtMetrics.Unit * p.row)
                    .size(RtMetrics.Unit * p.tile.size.w - RtMetrics.Gutter, RtMetrics.Unit * p.tile.size.h - RtMetrics.Gutter),
            ) {
                val id = p.tile.id
                TileView(
                    p.tile,
                    wallpaper,
                    selected = id in state.selectedTiles,
                    onClick = {
                        if (state.selectedTiles.isNotEmpty()) {
                            if (id in state.selectedTiles) state.selectedTiles.remove(id) else state.selectedTiles.add(id)
                        } else {
                            onOpenTile(p.tile)
                        }
                    },
                    onSecondary = { if (id in state.selectedTiles) state.selectedTiles.remove(id) else state.selectedTiles.add(id) },
                )
            }
        }
    }
}

/** The user at the top right; clicking opens the account menu. */
@Composable
private fun UserTile(onSignOut: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    Box {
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
            FlyoutMenu(listOf(Strings.SignOut to onSignOut), IntOffset(0, 90), Alignment.TopEnd) { menu = false }
        }
    }
}

/**
 * The round arrow at the bottom left: down to the Apps view from Start, up back to Start. It shows
 * while the mouse moves and fades out once the mouse rests.
 */
@Composable
private fun PageArrow(state: StartHubState, moved: Int, modifier: Modifier) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(moved) {
        if (moved == 0) return@LaunchedEffect
        visible = true
        delay(ARROW_IDLE_MS)
        visible = false
    }
    val alpha by animateFloatAsState(if (visible) 1f else 0f, tween(ARROW_FADE_MS), label = "arrow")
    if (alpha > 0f) {
        RoundButton(
            WpIcons.Back,
            modifier = modifier.graphicsLayer { this.alpha = alpha }.rotate(if (state.appsView) 90f else -90f),
            size = 32.dp,
            color = Color.White,
        ) { state.appsView = !state.appsView; state.clearSelection() }
    }
}

private const val ARROW_IDLE_MS = 3_000L
private const val ARROW_FADE_MS = 167

/** Loads the installed programs once. */
@Composable
fun LoadApps() {
    LaunchedEffect(Unit) { AppCatalog.load() }
}
