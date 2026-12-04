package com.mozaik.rt.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.mozaik.rt.shell.RtType

/** An entry of a desktop context menu. */
sealed interface MenuEntry {
    data class Item(
        val label: String,
        val checked: Boolean = false,
        val bold: Boolean = false,
        val enabled: Boolean = true,
        val onClick: () -> Unit,
    ) : MenuEntry

    data class Sub(val label: String, val entries: List<MenuEntry>) : MenuEntry

    data object Separator : MenuEntry
}

/**
 * The Win32 context menu of the Windows 8 desktop: light grey, a thin border, a gutter on the left
 * for check marks, submenus opening to the right under the mouse.
 */
@Composable
fun Win32Menu(entries: List<MenuEntry>, at: IntOffset, onDismiss: () -> Unit) {
    Popup(offset = at, onDismissRequest = onDismiss, properties = PopupProperties(focusable = true)) {
        MenuPanel(entries, onDismiss)
    }
}

@Composable
private fun MenuPanel(entries: List<MenuEntry>, onDismiss: () -> Unit) {
    var openSub by remember { mutableStateOf<MenuEntry.Sub?>(null) }
    Column(
        Modifier
            .widthIn(min = 200.dp)
            .width(androidx.compose.foundation.layout.IntrinsicSize.Max)
            .background(MenuBackground)
            .border(1.dp, MenuBorder)
            .padding(2.dp),
    ) {
        for (entry in entries) {
            when (entry) {
                MenuEntry.Separator -> Box(Modifier.fillMaxWidth().padding(start = Gutter, top = 3.dp, bottom = 3.dp).height(1.dp).background(MenuBorder.copy(alpha = 0.6f)))
                is MenuEntry.Item -> Row_(entry.label, entry.checked, entry.bold, entry.enabled, arrow = false, onHover = { openSub = null }) {
                    onDismiss()
                    entry.onClick()
                }
                is MenuEntry.Sub -> Box {
                    Row_(entry.label, checked = false, bold = false, enabled = true, arrow = true, onHover = { openSub = entry }) { openSub = entry }
                    if (openSub == entry) {
                        Popup(alignment = Alignment.TopEnd, offset = IntOffset(0, -3), onDismissRequest = { openSub = null }) {
                            Box(Modifier.padding(start = 200.dp)) { MenuPanel(entry.entries, onDismiss) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Row_(
    label: String,
    checked: Boolean,
    bold: Boolean,
    enabled: Boolean,
    arrow: Boolean,
    onHover: () -> Unit,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    androidx.compose.runtime.LaunchedEffect(hovered) { if (hovered) onHover() }
    Row(
        Modifier
            .fillMaxWidth()
            .height(22.dp)
            .hoverable(interaction)
            .background(if (hovered && enabled) MenuHover else Color.Transparent)
            .border(1.dp, if (hovered && enabled) MenuHoverBorder else Color.Transparent)
            .clickable(interaction, indication = null, enabled = enabled, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(Gutter), contentAlignment = Alignment.Center) {
            if (checked) BasicText("●", style = RtType.Tray.copy(color = Color.Black, fontSize = RtType.Tray.fontSize * 0.7f))
        }
        val text = label.substringBefore('\t')
        val shortcut = label.substringAfter('\t', "")
        val style = RtType.Tray.copy(color = if (enabled) Color.Black else Color(0xFF6D6D6D), fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal)
        BasicText(text, style = style, maxLines = 1)
        Spacer(Modifier.weight(1f).widthIn(min = 24.dp))
        if (shortcut.isNotEmpty()) BasicText(shortcut, style = style, maxLines = 1, modifier = Modifier.padding(end = 20.dp))
        if (arrow) BasicText("›", style = RtType.Body.copy(color = Color.Black), modifier = Modifier.padding(end = 8.dp))
    }
}

private val Gutter = 28.dp
private val MenuBackground = Color(0xFFF0F0F0)
private val MenuBorder = Color(0xFF979797)
private val MenuHover = Color(0xFFD5E8F9)
private val MenuHoverBorder = Color(0xFF91C9F7)
