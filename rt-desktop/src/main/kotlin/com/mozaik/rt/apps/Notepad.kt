package com.mozaik.rt.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mozaik.rt.desktop.DesktopWindow
import com.mozaik.rt.desktop.MenuEntry
import com.mozaik.rt.desktop.Win32Menu
import com.mozaik.rt.desktop.WindowManager
import com.mozaik.rt.shell.RtType
import com.wpreborn.core.icons.WpIcons
import java.awt.FileDialog
import java.io.File
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction
import java.text.DateFormat
import java.util.Date

/** Notepad of Windows 8.1: plain text files, opened and saved on the real disk. */
object Notepad {
    const val Name = "Bloco de Notas"
    const val AppId = "mozaik:notepad"

    fun open(wm: WindowManager, file: File? = null) {
        val doc = NotepadDocument(file)
        wm.open(doc.title(), WpIcons.Edit, w = 720f, h = 480f) { win -> NotepadContent(doc, win, wm) }.also { win ->
            win.onCloseRequest = {
                if (doc.dirty) {
                    doc.askToSave = true
                    false
                } else {
                    true
                }
            }
        }
    }
}

class NotepadDocument(file: File?) {
    var file by mutableStateOf(file)
    var value by mutableStateOf(TextFieldValue(file?.let { readText(it) }.orEmpty()))
    var saved by mutableStateOf(value.text)
    var wordWrap by mutableStateOf(false)
    var askToSave by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
    val dirty get() = value.text != saved

    fun title() = "${file?.name ?: "Sem título"} - ${Notepad.Name}"

    /** Saves to the file, asking for a name first when there is none. Returns false when cancelled. */
    fun save(saveAs: Boolean = false): Boolean {
        val target = if (saveAs || file == null) chooseFile(FileDialog.SAVE, file?.name ?: "*.txt") ?: return false else file!!
        val target2 = if (target.extension.isEmpty()) File(target.path + ".txt") else target
        return runCatching {
            target2.writeText(value.text.replace("\r\n", "\n").replace("\n", "\r\n"), Charsets.UTF_8)
            file = target2
            saved = value.text
            true
        }.getOrElse {
            error = "Não foi possível salvar ${target2.name}: ${it.message}"
            false
        }
    }

    fun openFile(): Boolean {
        val f = chooseFile(FileDialog.LOAD, "*.txt") ?: return false
        file = f
        value = TextFieldValue(readText(f))
        saved = value.text
        return true
    }

    fun reset() {
        file = null
        value = TextFieldValue("")
        saved = ""
    }
}

/** The Windows open/save dialog. */
private fun chooseFile(mode: Int, name: String): File? {
    val dialog = FileDialog(null as java.awt.Frame?, if (mode == FileDialog.LOAD) "Abrir" else "Salvar como", mode)
    dialog.file = name
    dialog.isVisible = true
    val f = dialog.file ?: return null
    return File(dialog.directory, f)
}

/** UTF-8 when the file is valid UTF-8, else the Windows code page (old Notepad files). */
private fun readText(file: File): String {
    val bytes = runCatching { file.readBytes() }.getOrDefault(ByteArray(0))
    val utf8 = Charsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT)
    val text = runCatching { utf8.decode(ByteBuffer.wrap(bytes)).toString() }.getOrElse { String(bytes, charset("windows-1252")) }
    return text.removePrefix("﻿").replace("\r\n", "\n")
}

@Composable
private fun NotepadContent(doc: NotepadDocument, win: DesktopWindow, wm: WindowManager) {
    LaunchedEffect(doc.file) { win.title = doc.title() }
    val clipboard = LocalClipboardManager.current
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }

    fun edit(transform: (TextFieldValue) -> TextFieldValue) { doc.value = transform(doc.value) }
    fun replaceSelection(v: TextFieldValue, insert: String): TextFieldValue {
        val s = v.selection.min
        val e = v.selection.max
        return TextFieldValue(v.text.substring(0, s) + insert + v.text.substring(e), TextRange(s + insert.length))
    }
    val selected = doc.value.text.substring(doc.value.selection.min, doc.value.selection.max)
    fun newDoc() { if (!doc.dirty || doc.save()) doc.reset() }
    fun open() { if (!doc.dirty || doc.save()) doc.openFile() }
    fun timeDate() = edit { replaceSelection(it, DateFormat.getTimeInstance(DateFormat.SHORT).format(Date()) + " " + DateFormat.getDateInstance(DateFormat.SHORT).format(Date())) }

    val menus = listOf(
        "Arquivo" to listOf(
            MenuEntry.Item("Novo\tCtrl+N") { newDoc() },
            MenuEntry.Item("Abrir...\tCtrl+A") { open() },
            MenuEntry.Item("Salvar\tCtrl+B") { doc.save() },
            MenuEntry.Item("Salvar como...") { doc.save(saveAs = true) },
            MenuEntry.Separator,
            MenuEntry.Item("Sair") { wm.close(win) },
        ),
        "Editar" to listOf(
            MenuEntry.Item("Recortar\tCtrl+X", enabled = selected.isNotEmpty()) { clipboard.setText(AnnotatedString(selected)); edit { replaceSelection(it, "") } },
            MenuEntry.Item("Copiar\tCtrl+C", enabled = selected.isNotEmpty()) { clipboard.setText(AnnotatedString(selected)) },
            MenuEntry.Item("Colar\tCtrl+V") { clipboard.getText()?.text?.let { t -> edit { replaceSelection(it, t) } } },
            MenuEntry.Item("Excluir\tDel", enabled = selected.isNotEmpty()) { edit { replaceSelection(it, "") } },
            MenuEntry.Separator,
            MenuEntry.Item("Selecionar Tudo\tCtrl+T") { edit { it.copy(selection = TextRange(0, it.text.length)) } },
            MenuEntry.Item("Hora/Data\tF5") { timeDate() },
        ),
        "Formatar" to listOf(
            MenuEntry.Item("Quebra Automática de Linha", checked = doc.wordWrap) { doc.wordWrap = !doc.wordWrap },
        ),
    )

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().onPreviewKeyEvent { e ->
                if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when {
                    e.key == Key.F5 -> { timeDate(); true }
                    // Shortcuts of the Portuguese Notepad: Ctrl+N, Ctrl+A (Abrir), Ctrl+B (Salvar), Ctrl+T (Tudo).
                    e.isCtrlPressed && e.key == Key.N -> { newDoc(); true }
                    e.isCtrlPressed && e.key == Key.A -> { open(); true }
                    e.isCtrlPressed && e.key == Key.B -> { doc.save(saveAs = e.isShiftPressed); true }
                    e.isCtrlPressed && e.key == Key.T -> { edit { it.copy(selection = TextRange(0, it.text.length)) }; true }
                    else -> false
                }
            },
        ) {
            MenuBar(menus)
            Editor(doc, focus)
        }
        if (doc.askToSave) {
            MessageBox(
                text = "Deseja salvar as alterações em ${doc.file?.name ?: "Sem título"}?",
                buttons = listOf(
                    "Salvar" to { doc.askToSave = false; if (doc.save()) wm.forceClose(win) },
                    "Não Salvar" to { doc.askToSave = false; wm.forceClose(win) },
                    "Cancelar" to { doc.askToSave = false },
                ),
            )
        }
        doc.error?.let { msg -> MessageBox(msg, listOf("OK" to { doc.error = null })) }
    }
}

@Composable
private fun Editor(doc: NotepadDocument, focus: FocusRequester) {
    val vertical = rememberScrollState()
    val horizontal = rememberScrollState()
    BoxWithConstraints(Modifier.fillMaxSize().background(Color.White)) {
        val viewport = maxWidth
        val field: @Composable (Modifier) -> Unit = { m ->
            BasicTextField(
                doc.value,
                onValueChange = { doc.value = it },
                textStyle = EditorText,
                cursorBrush = SolidColor(Color.Black),
                modifier = m.focusRequester(focus).padding(2.dp),
            )
        }
        if (doc.wordWrap) {
            Box(Modifier.fillMaxSize().verticalScroll(vertical)) { field(Modifier.fillMaxWidth()) }
        } else {
            Box(Modifier.fillMaxSize().verticalScroll(vertical).horizontalScroll(horizontal)) { field(Modifier.widthIn(min = viewport)) }
        }
    }
}

/** Lucida Console 10 pt, Notepad's default; the system monospace stands in where it is missing. */
private val EditorText = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 13.sp, color = Color.Black)

/** The Win32 menu bar. */
@Composable
private fun MenuBar(menus: List<Pair<String, List<MenuEntry>>>) {
    var open by remember { mutableStateOf<String?>(null) }
    val density = LocalDensity.current.density
    Row(Modifier.fillMaxWidth().height(20.dp).background(Color.White), verticalAlignment = Alignment.CenterVertically) {
        for ((title, entries) in menus) {
            val interaction = remember { MutableInteractionSource() }
            val hovered by interaction.collectIsHoveredAsState()
            LaunchedEffect(hovered) { if (hovered && open != null) open = title }
            Box {
                BasicText(
                    title,
                    style = RtType.Tray.copy(color = Color.Black),
                    modifier = Modifier
                        .hoverable(interaction)
                        .background(if (open == title) MenuOpen else if (hovered) MenuHover else Color.Transparent)
                        .clickable(interaction, indication = null) { open = if (open == title) null else title }
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                )
                if (open == title) Win32Menu(entries, IntOffset(0, (20 * density).toInt())) { if (open == title) open = null }
            }
        }
    }
}

private val MenuHover = Color(0xFFE5F3FB)
private val MenuOpen = Color(0xFFCCE8FF)

/** A Win32 message box inside the window: the question, then the buttons on a grey strip. */
@Composable
fun MessageBox(text: String, buttons: List<Pair<String, () -> Unit>>) {
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.15f)).clickable(MutableInteractionSource(), null) {}, contentAlignment = Alignment.Center) {
        Column(Modifier.width(360.dp).border(1.dp, Color(0xFF979797)).background(Color.White)) {
            BasicText(text, style = RtType.Body.copy(color = Color(0xFF003399)), modifier = Modifier.padding(horizontal = 16.dp, vertical = 20.dp))
            Row(
                Modifier.fillMaxWidth().background(Color(0xFFF0F0F0)).padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            ) {
                buttons.forEach { (label, action) -> Win32Button(label, action) }
            }
        }
    }
}

@Composable
fun Win32Button(label: String, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Box(
        Modifier
            .widthIn(min = 75.dp)
            .height(23.dp)
            .hoverable(interaction)
            .background(if (hovered) Color(0xFFE5F1FB) else Color(0xFFE1E1E1))
            .border(1.dp, if (hovered) Color(0xFF0078D7) else Color(0xFFADADAD))
            .clickable(interaction, indication = null, onClick = onClick)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(label, style = RtType.Tray.copy(color = Color.Black))
    }
}
