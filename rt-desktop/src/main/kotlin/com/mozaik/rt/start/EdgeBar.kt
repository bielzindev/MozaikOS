package com.mozaik.rt.start

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.mozaik.rt.shell.RtColors
import com.mozaik.rt.shell.RtMetrics
import com.mozaik.rt.shell.RtType
import com.wpreborn.core.motion.WpEasing
import com.wpreborn.core.ui.RoundButton
import com.wpreborn.core.ui.wpClickable

class BarCommand(val label: String, val icon: ImageVector, val onClick: () -> Unit)

/**
 * The app bar at the bottom edge (WinJS AppBar): commands on the left, more on the right. It slides
 * up with the WinJS showEdgeUI motion (367 ms, cubic-bezier(0.1, 0.9, 0.2, 1)).
 */
@Composable
fun EdgeBar(left: List<BarCommand>, right: List<BarCommand>, modifier: Modifier = Modifier) {
    val enter = remember { Animatable(0f) }
    LaunchedEffect(Unit) { enter.animateTo(1f, tween(EDGE_UI_MS, easing = WpEasing.Decelerate)) }
    Row(
        modifier
            .fillMaxWidth()
            .height(RtMetrics.AppBarHeight)
            .graphicsLayer { translationY = (1f - enter.value) * size.height }
            .background(RtColors.AppBar)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        left.forEach { CommandButton(it) }
        Spacer(Modifier.weight(1f))
        right.forEach { CommandButton(it) }
    }
}

private const val EDGE_UI_MS = 367

@Composable
fun CommandButton(command: BarCommand) {
    Column(
        Modifier.width(RtMetrics.AppBarCommand).wpClickable(tilt = false, onClick = command.onClick).padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        RoundButton(command.icon, size = 40.dp, color = Color.White, onClick = command.onClick)
        BasicText(
            command.label,
            style = RtType.Tray.copy(textAlign = TextAlign.Center),
            maxLines = 2,
            modifier = Modifier.padding(top = 2.dp, start = 4.dp, end = 4.dp),
        )
    }
}

/** A WinJS menu: a white flyout with one command per row. */
@Composable
fun FlyoutMenu(items: List<Pair<String, () -> Unit>>, offset: IntOffset, alignment: Alignment, onDismiss: () -> Unit) {
    Popup(alignment = alignment, offset = offset, onDismissRequest = onDismiss, properties = PopupProperties(focusable = true)) {
        Column(Modifier.width(220.dp).background(RtColors.FlyoutBackground).padding(vertical = 4.dp), verticalArrangement = Arrangement.Top) {
            items.forEach { (label, action) -> MenuCommand(label) { onDismiss(); action() } }
        }
    }
}

@Composable
fun MenuCommand(text: String, onClick: () -> Unit) {
    val hover = remember { MutableInteractionSource() }
    val hovered by hover.collectIsHoveredAsState()
    Box(
        Modifier
            .fillMaxWidth()
            .hoverable(hover)
            .background(if (hovered) RtColors.FlyoutHover else Color.Transparent)
            .wpClickable(tilt = false, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 10.dp),
    ) {
        BasicText(text, style = RtType.Body.copy(color = RtColors.FlyoutText))
    }
}
