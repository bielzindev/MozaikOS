package com.mozaik.rt.start

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.paddingFromBaseline
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerButton
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mozaik.rt.platform.AppCatalog
import com.mozaik.rt.platform.InstalledApp
import com.mozaik.rt.shell.RtMetrics
import com.mozaik.rt.shell.RtType
import com.mozaik.rt.shell.Strings
import com.wpreborn.core.motion.slideInStaggered
import com.wpreborn.core.theme.Wp
import com.wpreborn.core.ui.wpClickable

private sealed interface AppsEntry {
    data class Header(val letter: String) : AppsEntry
    data class Item(val app: InstalledApp) : AppsEntry
}

/**
 * The Apps view of Windows 8.1, sorted by name: letter headers and programs in columns that
 * scroll sideways. Click opens a program; right-click selects it for the app bar (pin / unpin).
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun AppsView(state: StartHubState, layout: StartLayout, onLaunch: (InstalledApp) -> Unit) {
    val apps by AppCatalog.apps.collectAsState()
    BoxWithConstraints(Modifier.fillMaxSize()) {
        BasicText(
            Strings.Apps,
            style = RtType.StartTitle,
            modifier = Modifier.padding(start = RtMetrics.Left).paddingFromBaseline(top = RtMetrics.TitleBaseline),
        )
        if (apps.isEmpty()) {
            BasicText(Strings.NoApps, style = RtType.Body.copy(color = Color.White), modifier = Modifier.padding(start = RtMetrics.Left, top = RtMetrics.TilesTop))
            return@BoxWithConstraints
        }
        val pitch = RtMetrics.AppItemHeight + RtMetrics.AppItemGap
        val perColumn = ((maxHeight - RtMetrics.TilesTop - RtMetrics.TilesBottom) / pitch).toInt().coerceAtLeast(3)
        val entries = buildList {
            var letter: String? = null
            for (app in apps) {
                val l = indexLetter(app.name)
                if (l != letter) {
                    letter = l
                    add(AppsEntry.Header(l))
                }
                add(AppsEntry.Item(app))
            }
        }
        val columns = columnsOf(entries, perColumn)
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
            horizontalArrangement = Arrangement.spacedBy(RtMetrics.AppItemGap * 2),
        ) {
            columns.forEachIndexed { index, column ->
                Column(Modifier.width(RtMetrics.AppColumn).slideInStaggered(index), verticalArrangement = Arrangement.spacedBy(RtMetrics.AppItemGap)) {
                    for (entry in column) {
                        when (entry) {
                            is AppsEntry.Header -> BasicText(
                                entry.letter,
                                style = RtType.UserName.copy(fontSize = 24.sp, fontWeight = FontWeight.Light),
                                modifier = Modifier.height(RtMetrics.AppItemHeight).padding(start = 4.dp),
                            )
                            is AppsEntry.Item -> AppItem(
                                entry.app,
                                selected = state.selectedApp == entry.app,
                                onClick = {
                                    if (state.selectedApp != null) state.selectedApp = if (state.selectedApp == entry.app) null else entry.app else onLaunch(entry.app)
                                },
                                onSecondary = { state.selectedApp = if (state.selectedApp == entry.app) null else entry.app },
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Fills columns top to bottom; a letter never ends a column without its first program. */
private fun columnsOf(entries: List<AppsEntry>, perColumn: Int): List<List<AppsEntry>> {
    val columns = ArrayList<List<AppsEntry>>()
    var current = ArrayList<AppsEntry>()
    for (entry in entries) {
        if (current.size == perColumn || (entry is AppsEntry.Header && current.size == perColumn - 1)) {
            columns += current
            current = ArrayList()
        }
        current += entry
    }
    if (current.isNotEmpty()) columns += current
    return columns
}

/** Letters group by their first letter (accents folded); digits and symbols under "#". */
private fun indexLetter(name: String): String {
    val c = com.mozaik.rt.platform.fold(name.take(1)).firstOrNull() ?: return "#"
    return if (c in 'a'..'z') c.uppercase() else "#"
}

/** A program in the Apps view: its icon on a small tile of its colour, and its name. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun AppItem(app: InstalledApp, selected: Boolean, onClick: () -> Unit, onSecondary: () -> Unit) {
    val look by produceState<AppCatalog.Look?>(null, app) { value = AppCatalog.look(app) }
    Row(
        Modifier
            .fillMaxWidth()
            .height(RtMetrics.AppItemHeight)
            .onPointerEvent(PointerEventType.Press) { e -> if (e.button == PointerButton.Secondary) onSecondary() }
            .wpClickable(onClick = onClick)
            .then(if (selected) Modifier.border(2.dp, Wp.accent) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(RtMetrics.AppItemHeight).background(look?.color ?: Wp.accent), contentAlignment = Alignment.Center) {
            val icon = look?.icon
            val glyph = look?.glyph
            if (glyph != null) {
                com.wpreborn.core.ui.WpIcon(glyph, tint = Color.White, size = 22.dp)
            } else if (icon != null) {
                Image(icon, null, Modifier.size(24.dp))
            } else {
                BasicText(app.name.take(1).uppercase(), style = RtType.Body.copy(color = Color.White))
            }
        }
        Spacer(Modifier.width(10.dp))
        BasicText(app.name, style = RtType.Body.copy(color = Color.White), maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}
