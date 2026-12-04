package com.mozaik.rt.desktop

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerButton
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.mozaik.rt.apps.Notepad
import com.mozaik.rt.platform.WindowsShell
import com.mozaik.rt.shell.RtColors
import com.mozaik.rt.shell.RtMetrics
import com.mozaik.rt.shell.RtType
import com.wpreborn.core.ui.WpIcon
import com.wpreborn.core.ui.wpClickable
import java.io.File
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** What the desktop remembers while the shell runs: icon view, order, selection. */
class DesktopState {
    var view by mutableStateOf(IconView.Medium)
    var sort by mutableStateOf(IconSort.Name)
    var showIcons by mutableStateOf(true)
    var items by mutableStateOf(emptyList<DesktopItem>())
    var selected by mutableStateOf<DesktopItem?>(null)
    var renaming by mutableStateOf<DesktopItem?>(null)

    suspend fun refresh() {
        val sort = sort
        items = withContext(Dispatchers.IO) { runCatching { DesktopFolder.list(sort) }.getOrDefault(items) }
    }
}

/**
 * The Windows 8.1 desktop: the wallpaper, the icons of the Desktop folders, the windows of Mozaik
 * RT's desktop apps and the taskbar. Right-click opens the classic context menus.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun DesktopScreen(
    wallpaper: ImageBitmap?,
    wm: WindowManager,
    state: DesktopState,
    onStart: () -> Unit,
) {
    val density = LocalDensity.current.density
    val solid = remember { WindowsShell.desktopColor() }
    // Windows 8 "automatic" colour: the frames and the taskbar take the wallpaper's colour.
    val auto = remember(wallpaper) { wallpaper?.let { WindowsShell.averageColor(it) } ?: solid ?: RtColors.DesktopBackground }
    val frameColor = lerp(auto, Color.White, 0.25f)
    var pointer by remember { mutableStateOf(Offset.Zero) }
    var menu by remember { mutableStateOf<List<MenuEntry>?>(null) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    fun refresh() {
        scope.launch { state.refresh() }
    }

    LaunchedEffect(state.sort) {
        while (true) {
            state.refresh()
            delay(REFRESH_MS)
        }
    }

    fun open(item: DesktopItem) {
        val f = item.file
        when {
            f == null -> runCatching { ProcessBuilder("explorer.exe", "shell:RecycleBinFolder").start() }
            f.isFile && f.extension.equals("txt", ignoreCase = true) -> Notepad.open(wm, f)
            else -> WindowsShell.open(f)
        }
    }

    fun delete(item: DesktopItem) {
        val f = item.file ?: return
        runCatching { if (java.awt.Desktop.getDesktop().isSupported(java.awt.Desktop.Action.MOVE_TO_TRASH)) java.awt.Desktop.getDesktop().moveToTrash(f) }
        state.selected = null
        refresh()
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(solid ?: RtColors.DesktopBackground)
            .onPointerEvent(PointerEventType.Press, PointerEventPass.Initial) { e -> pointer = e.changes.first().position },
    ) {
        if (wallpaper != null) Image(wallpaper, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)

        BoxWithConstraints(Modifier.fillMaxSize().padding(bottom = RtMetrics.TaskbarHeight)) {
            val areaW = maxWidth.value
            val areaH = maxHeight.value
            val focus = remember { FocusRequester() }

            // The desktop surface: clicks on empty space clear the selection, right-click opens its menu.
            Box(
                Modifier
                    .fillMaxSize()
                    .focusRequester(focus)
                    .focusable()
                    .onPointerEvent(PointerEventType.Press) { e ->
                        runCatching { focus.requestFocus() }
                        if (e.changes.any { it.isConsumed }) return@onPointerEvent
                        state.selected = null
                        if (e.button == PointerButton.Secondary) menu = desktopMenu(state, wm) { refresh() }
                    }
                    .onKeyEvent { e ->
                        val item = state.selected ?: return@onKeyEvent false
                        if (e.type != KeyEventType.KeyDown || state.renaming != null) return@onKeyEvent false
                        when (e.key) {
                            Key.Enter -> { open(item); true }
                            Key.Delete -> { delete(item); true }
                            Key.F2 -> { if (item.file != null) state.renaming = item; true }
                            else -> false
                        }
                    },
            ) {
                if (state.showIcons) {
                    val cell = cellOf(state.view)
                    val rows = ((areaH - 4) / cell.second).toInt().coerceAtLeast(1)
                    state.items.forEachIndexed { i, item ->
                        Box(Modifier.offset((2 + (i / rows) * cell.first).dp, (2 + (i % rows) * cell.second).dp)) {
                            DesktopIconView(
                                item,
                                state.view,
                                cell.first - 2,
                                selected = state.selected == item,
                                renaming = state.renaming == item,
                                onSelect = { state.selected = item },
                                onOpen = { open(item) },
                                onMenu = { menu = iconMenu(item, { open(item) }, { state.renaming = item }, { delete(item) }) },
                                onRename = { name ->
                                    state.renaming = null
                                    val f = item.file
                                    if (name != null && f != null && name.isNotBlank() && name != item.name) {
                                        val target = File(f.parentFile, if (f.extension.equals("lnk", true) && !name.endsWith(".lnk")) "$name.lnk" else name)
                                        if (!target.exists()) f.renameTo(target)
                                    }
                                    refresh()
                                },
                            )
                        }
                    }
                }
            }

            for (win in wm.windows) {
                if (!win.minimized) androidx.compose.runtime.key(win.id) { WindowFrame(win, wm, frameColor, areaW, areaH) }
            }
        }

        Taskbar(Modifier.align(Alignment.BottomStart), wm, auto, onStart, onMenu = { menu = it })

        menu?.let { entries ->
            Win32Menu(entries, IntOffset(pointer.x.toInt(), pointer.y.toInt())) { menu = null }
        }
    }
}

private const val REFRESH_MS = 3_000L

/** Icon cells (dp): the Windows icon spacing of 75 px for medium icons, wider for large ones. */
private fun cellOf(view: IconView): Pair<Int, Int> = when (view) {
    IconView.Large -> 96 to 100
    IconView.Medium -> 75 to 75
    IconView.Small -> 75 to 58
}

/** The desktop's context menu (Windows 8.1 order; screen and personalization settings come later). */
private fun desktopMenu(state: DesktopState, wm: WindowManager, refresh: () -> Unit): List<MenuEntry> = listOf(
    MenuEntry.Sub(
        "Exibir",
        IconView.entries.map { v -> MenuEntry.Item(v.label, checked = state.view == v) { state.view = v } } +
            MenuEntry.Separator +
            MenuEntry.Item("Mostrar ícones da área de trabalho", checked = state.showIcons) { state.showIcons = !state.showIcons },
    ),
    MenuEntry.Sub("Classificar por", IconSort.entries.map { s -> MenuEntry.Item(s.label, checked = state.sort == s) { state.sort = s; refresh() } }),
    MenuEntry.Item("Atualizar") { refresh() },
    MenuEntry.Separator,
    MenuEntry.Sub(
        "Novo",
        listOf(
            MenuEntry.Item("Pasta") {
                val f = DesktopFolder.uniqueName("Nova pasta")
                if (f.mkdir()) {
                    state.items = state.items + DesktopItem(f, f.name)
                    state.renaming = state.items.last()
                    state.selected = state.renaming
                }
            },
            MenuEntry.Item("Documento de Texto") {
                val f = DesktopFolder.uniqueName("Novo Documento de Texto", ".txt")
                if (runCatching { f.createNewFile() }.getOrDefault(false)) {
                    state.items = state.items + DesktopItem(f, f.name)
                    state.renaming = state.items.last()
                    state.selected = state.renaming
                }
            },
        ),
    ),
)

private fun iconMenu(item: DesktopItem, open: () -> Unit, rename: () -> Unit, delete: () -> Unit): List<MenuEntry> =
    if (item.isRecycleBin) {
        listOf(MenuEntry.Item("Abrir", bold = true, onClick = open))
    } else {
        listOf(
            MenuEntry.Item("Abrir", bold = true, onClick = open),
            MenuEntry.Separator,
            MenuEntry.Item("Excluir", onClick = delete),
            MenuEntry.Item("Renomear", onClick = rename),
        )
    }

/**
 * The taskbar: Start, File Explorer, a button per open window (the active one lighter; click
 * minimizes or restores, right-click offers "Fechar janela"), the clock, and "show desktop" at the
 * far right.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun Taskbar(modifier: Modifier, wm: WindowManager, auto: Color, onStart: () -> Unit, onMenu: (List<MenuEntry>) -> Unit) {
    val bar = lerp(auto, Color.Black, 0.45f).copy(alpha = 0.88f)
    Row(
        modifier.fillMaxWidth().height(RtMetrics.TaskbarHeight).background(bar),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TaskbarButton(width = 48.dp, onClick = onStart) { StartGlyph(Modifier.align(Alignment.Center).size(18.dp)) }
        if (WindowsShell.isWindows) {
            val explorer = remember { File(System.getenv("WINDIR") ?: "C:\\Windows", "explorer.exe") }
            val icon = remember { WindowsShell.icon(explorer, 32)?.toComposeImageBitmap() }
            TaskbarButton(width = 60.dp, onClick = { runCatching { ProcessBuilder(explorer.path).start() } }) {
                if (icon != null) Image(icon, null, Modifier.align(Alignment.Center).size(24.dp))
            }
        }
        for (win in wm.windows) {
            val active = wm.active == win && !win.minimized
            TaskbarButton(
                width = 60.dp,
                running = true,
                active = active,
                onClick = { wm.taskbarClick(win) },
                onSecondary = { onMenu(listOf(MenuEntry.Item("Fechar janela") { wm.close(win) })) },
            ) {
                WpIcon(win.icon, Modifier.align(Alignment.Center), tint = Color.White, size = 22.dp)
            }
        }
        Spacer(Modifier.weight(1f))
        Clock(Modifier.padding(horizontal = 10.dp))
        // Show desktop: minimizes every window.
        TaskbarButton(width = 12.dp, onClick = { wm.windows.toList().forEach { wm.minimize(it) } }) {
            Box(Modifier.align(Alignment.CenterStart).width(1.dp).fillMaxHeight().background(Color.White.copy(alpha = 0.3f)))
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun TaskbarButton(
    width: Dp,
    running: Boolean = false,
    active: Boolean = false,
    onClick: () -> Unit,
    onSecondary: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val hover = remember { MutableInteractionSource() }
    val hovered by hover.collectIsHoveredAsState()
    val fill = when {
        active -> Color.White.copy(alpha = if (hovered) 0.35f else 0.28f)
        hovered -> Color.White.copy(alpha = 0.2f)
        running -> Color.White.copy(alpha = 0.1f)
        else -> Color.Transparent
    }
    Box(
        Modifier
            .width(width)
            .fillMaxHeight()
            .padding(horizontal = if (running) 1.dp else 0.dp)
            .hoverable(hover)
            .background(fill)
            .then(if (running) Modifier.border(1.dp, Color.White.copy(alpha = if (active) 0.45f else 0.2f)) else Modifier)
            .onPointerEvent(PointerEventType.Press) { e ->
                if (e.button == PointerButton.Secondary && onSecondary != null) {
                    e.changes.forEach { it.consume() }
                    onSecondary()
                }
            }
            .wpClickable(tilt = false, onClick = onClick),
        content = content,
    )
}

/**
 * The Start button glyph. The Windows logo is Microsoft's trademark and is not reproduced: the
 * button shows Mozaik's four squares instead.
 */
@Composable
fun StartGlyph(modifier: Modifier, color: Color = Color.White) {
    Canvas(modifier) {
        val gap = size.width * 0.08f
        val cell = (size.width - gap) / 2
        for (i in 0..1) for (j in 0..1) {
            drawRect(color, Offset(i * (cell + gap), j * (cell + gap)), Size(cell, cell))
        }
    }
}

/** The notification area clock: the time over the date. */
@Composable
private fun Clock(modifier: Modifier) {
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            delay(1000L - System.currentTimeMillis() % 1000L)
        }
    }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        BasicText(DateFormat.getTimeInstance(DateFormat.SHORT).format(now), style = RtType.Tray.copy(textAlign = TextAlign.Center))
        BasicText(DateFormat.getDateInstance(DateFormat.SHORT).format(now), style = RtType.Tray.copy(textAlign = TextAlign.Center))
    }
}
