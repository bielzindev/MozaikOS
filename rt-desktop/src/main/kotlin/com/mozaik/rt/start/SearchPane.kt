package com.mozaik.rt.start

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.paddingFromBaseline
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mozaik.rt.platform.AppCatalog
import com.mozaik.rt.platform.FileIndex
import com.mozaik.rt.platform.InstalledApp
import com.mozaik.rt.platform.WindowsShell
import com.mozaik.rt.platform.fold
import com.mozaik.rt.shell.RtColors
import com.mozaik.rt.shell.RtMetrics
import com.mozaik.rt.shell.RtType
import com.mozaik.rt.shell.Strings
import com.wpreborn.core.PlatformBackHandler
import com.wpreborn.core.icons.WpIcons
import com.wpreborn.core.motion.WpEasing
import com.wpreborn.core.ui.WpIcon
import com.wpreborn.core.ui.wpClickable
import java.io.File

/**
 * The Search pane of Windows 8.1 ("Em todos os lugares"): opens from the right with the WinJS
 * showPanel motion (550 ms, cubic-bezier(0.1, 0.9, 0.2, 1)) when the user types on Start or clicks
 * the search button. It finds programs and the files of the user's libraries.
 */
@Composable
fun SearchPane(state: StartHubState, onLaunch: (InstalledApp) -> Unit, modifier: Modifier, height: Dp) {
    val shown by animateFloatAsState(if (state.searchOpen) 1f else 0f, tween(PANEL_MS, easing = WpEasing.Decelerate), label = "search")
    if (shown == 0f && !state.searchOpen) return
    LaunchedEffect(state.searchOpen) { if (state.searchOpen) FileIndex.refresh() }
    if (state.searchOpen) PlatformBackHandler { state.searchOpen = false }

    // A click outside the pane closes it.
    if (state.searchOpen) Box(Modifier.fillMaxSize().wpClickable(tilt = false) { state.searchOpen = false })

    Column(
        modifier
            .width(RtMetrics.PaneWidth)
            .height(height)
            .graphicsLayer { translationX = (1f - shown) * size.width }
            .background(RtColors.Pane)
            .padding(horizontal = 40.dp)
            .wpClickable(tilt = false) {},
    ) {
        BasicText(Strings.Search, style = RtType.StartTitle.copy(fontSize = RtType.UserName.fontSize), modifier = Modifier.paddingFromBaseline(top = 76.dp))
        BasicText(Strings.Everywhere, style = RtType.Body.copy(color = Color.White.copy(alpha = 0.8f)), modifier = Modifier.padding(top = 16.dp, bottom = 8.dp))

        val apps by AppCatalog.apps.collectAsState()
        val q = fold(state.query.trim())
        val appResults = if (q.isEmpty()) emptyList() else apps.filter { fold(it.name).contains(q) }.take(8)
        var fileResults by remember { mutableStateOf(emptyList<File>()) }
        LaunchedEffect(q) { fileResults = FileIndex.search(q, limit = 12) }

        SearchBox(state) {
            appResults.firstOrNull()?.let { onLaunch(it); state.searchOpen = false }
                ?: fileResults.firstOrNull()?.let { WindowsShell.open(it); state.searchOpen = false }
        }

        LazyColumn(Modifier.fillMaxWidth().padding(top = 20.dp)) {
            if (appResults.isNotEmpty()) {
                item { SectionTitle(Strings.Apps) }
                items(appResults, key = { "a:" + (it.appId ?: it.name) }) { app ->
                    Box(Modifier.padding(vertical = 4.dp)) {
                        AppItem(app, selected = false, onClick = { onLaunch(app); state.searchOpen = false }, onSecondary = {})
                    }
                }
            }
            if (fileResults.isNotEmpty()) {
                item { SectionTitle(Strings.Files) }
                items(fileResults, key = { "f:" + it.path }) { file ->
                    Column(
                        Modifier.fillMaxWidth().wpClickable { WindowsShell.open(file); state.searchOpen = false }.padding(vertical = 6.dp),
                    ) {
                        BasicText(file.name, style = RtType.Body.copy(color = Color.White), maxLines = 1)
                        BasicText(file.parent.orEmpty(), style = RtType.Tray.copy(color = Color.White.copy(alpha = 0.6f)), maxLines = 1)
                    }
                }
            }
            if (q.isNotEmpty() && appResults.isEmpty() && fileResults.isEmpty()) {
                item { BasicText(Strings.NoResults, style = RtType.Body.copy(color = Color.White.copy(alpha = 0.8f))) }
            }
        }
    }
}

private const val PANEL_MS = 550

@Composable
private fun SectionTitle(text: String) {
    BasicText(text, style = RtType.Body.copy(color = Color.White.copy(alpha = 0.6f)), modifier = Modifier.padding(top = 8.dp, bottom = 6.dp))
}

/** The white search box with the magnifier button; Enter opens the first result. */
@Composable
private fun SearchBox(state: StartHubState, onSubmit: () -> Unit) {
    val focus = remember { FocusRequester() }
    var value by remember { mutableStateOf(TextFieldValue(state.query, TextRange(state.query.length))) }
    LaunchedEffect(state.searchOpen) {
        if (state.searchOpen) {
            value = TextFieldValue(state.query, TextRange(state.query.length))
            runCatching { focus.requestFocus() }
        }
    }
    Row(Modifier.fillMaxWidth().height(32.dp).background(Color.White), verticalAlignment = Alignment.CenterVertically) {
        BasicTextField(
            value = value,
            onValueChange = {
                value = it
                state.query = it.text
            },
            singleLine = true,
            textStyle = RtType.Body.copy(color = Color.Black),
            cursorBrush = SolidColor(Color.Black),
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp)
                .focusRequester(focus)
                .onPreviewKeyEvent { if (it.key == Key.Enter && it.type == KeyEventType.KeyDown) { onSubmit(); true } else false },
        )
        Box(Modifier.size(32.dp).fillMaxHeight().wpClickable(tilt = false, onClick = onSubmit), contentAlignment = Alignment.Center) {
            WpIcon(WpIcons.Search, tint = Color.Black, size = 18.dp)
        }
    }
}
