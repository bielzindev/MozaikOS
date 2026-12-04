package com.mozaik.rt.desktop

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerButton
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mozaik.rt.platform.WindowsShell
import com.mozaik.rt.shell.RtType
import com.wpreborn.core.icons.WpIcons
import com.wpreborn.core.ui.WpIcon
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Icon sizes of the desktop's "Exibir" menu. */
enum class IconView(val px: Int, val label: String) {
    Large(48, "Ícones grandes"),
    Medium(32, "Ícones médios"),
    Small(16, "Ícones pequenos"),
}

/** Orders of "Classificar por". */
enum class IconSort(val label: String) { Name("Nome"), Size("Tamanho"), Type("Tipo de item"), Date("Data de modificação") }

/** A desktop icon: a file or folder of the Desktop folders, or the Recycle Bin. */
data class DesktopItem(val file: File?, val name: String) {
    val isRecycleBin get() = file == null
}

object DesktopFolder {
    /** The user's Desktop (the shell's home directory on Windows) and the public one. */
    fun folders(): List<File> = buildList {
        val home = File(System.getProperty("user.home"))
        val user = runCatching { javax.swing.filechooser.FileSystemView.getFileSystemView().homeDirectory }.getOrNull()
            ?.takeIf { WindowsShell.isWindows && it.isDirectory } ?: File(home, "Desktop")
        add(user)
        System.getenv("PUBLIC")?.let { add(File(it, "Desktop")) }
    }.filter { it.isDirectory }.distinct()

    fun list(sort: IconSort): List<DesktopItem> {
        val files = folders().flatMap { it.listFiles()?.toList().orEmpty() }
            .filter { !it.isHidden && !it.name.equals("desktop.ini", ignoreCase = true) }
        val sorted = when (sort) {
            IconSort.Name -> files.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() }))
            IconSort.Size -> files.sortedWith(compareBy({ !it.isDirectory }, { it.length() }))
            IconSort.Type -> files.sortedWith(compareBy({ !it.isDirectory }, { it.extension.lowercase() }, { it.name.lowercase() }))
            IconSort.Date -> files.sortedByDescending { it.lastModified() }
        }
        val display = { f: File -> if (f.extension.equals("lnk", true) || f.extension.equals("url", true)) f.nameWithoutExtension else f.name }
        return listOf(DesktopItem(null, "Lixeira")) + sorted.map { DesktopItem(it, display(it)) }
    }

    /** "Nova pasta", "Nova pasta (2)"... in the user's Desktop. */
    fun uniqueName(base: String, ext: String = ""): File {
        val dir = folders().first()
        var n = 1
        while (true) {
            val name = if (n == 1) "$base$ext" else "$base ($n)$ext"
            val f = File(dir, name)
            if (!f.exists()) return f
            n++
        }
    }

    private val icons = ConcurrentHashMap<String, ImageBitmap>()

    suspend fun icon(file: File, px: Int): ImageBitmap? = icons["${file.path}@$px"] ?: withContext(Dispatchers.IO) {
        WindowsShell.icon(file, px)?.toComposeImageBitmap()?.also { icons["${file.path}@$px"] = it }
    }
}

/** One desktop icon: picture, the name under it (two lines, the whole name when selected). */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun DesktopIconView(
    item: DesktopItem,
    view: IconView,
    cellW: Int,
    selected: Boolean,
    renaming: Boolean,
    onSelect: () -> Unit,
    onOpen: () -> Unit,
    onMenu: (Offset) -> Unit,
    onRename: (String?) -> Unit,
) {
    val hover = remember { MutableInteractionSource() }
    val hovered by hover.collectIsHoveredAsState()
    val image by produceState<ImageBitmap?>(null, item, view) { value = item.file?.let { DesktopFolder.icon(it, view.px) } }
    Column(
        Modifier
            .width(cellW.dp)
            .hoverable(hover)
            .background(if (selected) SelectedFill else if (hovered) HoverFill else Color.Transparent)
            .border(1.dp, if (selected) SelectedBorder else if (hovered) HoverBorder else Color.Transparent)
            .onPointerEvent(PointerEventType.Press) { e ->
                // Windows selects on press, not on release.
                onSelect()
                if (e.button == PointerButton.Secondary) onMenu(e.changes.first().position)
                // The desktop below must not take the click as "empty space".
                e.changes.forEach { it.consume() }
            }
            .pointerInput(item) { detectTapGestures(onDoubleTap = { onOpen() }) }
            .padding(vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(view.px.dp), contentAlignment = Alignment.Center) {
            val img = image
            when {
                img != null -> Image(img, item.name, Modifier.size(view.px.dp))
                item.isRecycleBin -> WpIcon(WpIcons.Delete, tint = Color.White, size = view.px.dp * 0.9f)
                else -> WpIcon(WpIcons.Folder, tint = Color.White, size = view.px.dp * 0.9f)
            }
        }
        if (renaming) {
            RenameField(item.name, onRename)
        } else {
            BasicText(
                item.name,
                style = LabelStyle,
                maxLines = if (selected) 6 else 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp, start = 2.dp, end = 2.dp),
            )
        }
    }
}

/** In-place rename (F2): Enter confirms, Escape or leaving the box cancels. */
@Composable
private fun RenameField(name: String, onFinish: (String?) -> Unit) {
    var done by remember { mutableStateOf(false) }
    val onDone: (String?) -> Unit = { if (!done) { done = true; onFinish(it) } }
    val dot = name.lastIndexOf('.').takeIf { it > 0 } ?: name.length
    var value by remember { mutableStateOf(TextFieldValue(name, TextRange(0, dot))) }
    val focus = remember { FocusRequester() }
    var focused by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    BasicTextField(
        value,
        onValueChange = { value = it },
        textStyle = RtType.Tray.copy(color = Color.Black, textAlign = TextAlign.Center),
        modifier = Modifier
            .padding(top = 2.dp)
            .background(Color.White)
            .border(1.dp, Color.Black)
            .padding(horizontal = 2.dp)
            .focusRequester(focus)
            .onFocusChanged {
                if (focused && !it.isFocused) onDone(value.text)
                focused = it.isFocused
            }
            .onPreviewKeyEvent {
                if (it.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (it.key) {
                    Key.Enter -> { onDone(value.text); true }
                    Key.Escape -> { onDone(null); true }
                    else -> false
                }
            },
    )
}

private val LabelStyle = RtType.Tray.copy(
    color = Color.White,
    textAlign = TextAlign.Center,
    shadow = Shadow(Color.Black.copy(alpha = 0.8f), Offset(1f, 1f), 2f),
)

/** Windows 8 icon highlight: translucent blue, lighter when only hovered. */
private val SelectedFill = Color(0x6699D1FF)
private val SelectedBorder = Color(0xCC99D1FF)
private val HoverFill = Color(0x3399D1FF)
private val HoverBorder = Color(0x6699D1FF)
