package com.mozaik.rt.desktop

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mozaik.rt.shell.RtType
import com.wpreborn.core.ui.WpIcon
import java.awt.Cursor

/**
 * The Windows 8 window frame: a flat frame in the window colour (the active window coloured, the
 * others light grey), the title centred, the minimize / maximize / close buttons at the top right
 * (close turns red under the mouse). Drag the title to move, double-click it to maximize, drag
 * the edges to resize.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun WindowFrame(win: DesktopWindow, wm: WindowManager, frameColor: Color, areaW: Float, areaH: Float) {
    val density = LocalDensity.current.density
    val active = wm.active == win
    val frame = if (active) frameColor else InactiveFrame
    val text = if (frame.luminance() > 0.45f) Color.Black else Color.White
    val border = if (win.maximized) 0.dp else Border

    // Windows appear with a short fade (167 ms, the WinJS fadeIn).
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) { appear.animateTo(1f, tween(167, easing = LinearEasing)) }

    val x = if (win.maximized) 0f else win.x
    val y = if (win.maximized) 0f else win.y
    val w = if (win.maximized) areaW else win.w
    val h = if (win.maximized) areaH else win.h
    Box(
        Modifier
            .offset(x.dp, y.dp)
            .size(w.dp, h.dp)
            .graphicsLayer { alpha = appear.value }
            .onPointerEvent(PointerEventType.Press, PointerEventPass.Initial) { wm.focus(win) }
            .background(frame)
            .border(1.dp, if (active) frame.copy(alpha = 1f).darken() else Color(0xFFAAAAAA)),
    ) {
        Column(Modifier.fillMaxSize().padding(start = border, end = border, bottom = border)) {
            // Title bar.
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(TitleHeight)
                    .pointerInput(win) {
                        detectTapGestures(onDoubleTap = { wm.toggleMaximize(win) })
                    }
                    .pointerInput(win) {
                        detectDragGestures(onDragStart = { wm.focus(win) }) { change, drag ->
                            change.consume()
                            if (win.maximized) {
                                // Dragging a maximized window restores it under the mouse.
                                win.maximized = false
                                win.x = (change.position.x / density - win.w / 2).coerceAtLeast(0f)
                                win.y = 0f
                            }
                            win.x = (win.x + drag.x / density).coerceIn(-win.w + 100f, areaW - 100f)
                            win.y = (win.y + drag.y / density).coerceIn(0f, areaH - TitleHeight.value)
                        }
                    },
            ) {
                WpIcon(win.icon, Modifier.align(Alignment.CenterStart).padding(start = 4.dp), tint = text, size = 16.dp)
                BasicText(
                    win.title,
                    style = RtType.Tray.copy(color = text, textAlign = TextAlign.Center, fontSize = RtType.Body.fontSize),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.align(Alignment.Center).padding(horizontal = 120.dp),
                )
                Row(Modifier.align(Alignment.TopEnd)) {
                    CaptionButton(MinMaxWidth, text, hoverColor = Color.White.copy(alpha = 0.3f), onClick = { wm.minimize(win) }) { c ->
                        drawLine(c, Offset(size.width * 0.35f, size.height * 0.68f), Offset(size.width * 0.65f, size.height * 0.68f), 2f)
                    }
                    CaptionButton(MinMaxWidth, text, hoverColor = Color.White.copy(alpha = 0.3f), onClick = { wm.toggleMaximize(win) }) { c ->
                        val s = size.height * 0.45f
                        val left = (size.width - s) / 2
                        val top = (size.height - s) / 2
                        if (win.maximized) {
                            drawRect(c, Offset(left + 3f, top - 3f), Size(s - 3f, s - 3f), style = Stroke(1f))
                            drawRect(c, Offset(left, top), Size(s - 3f, s - 3f), style = Stroke(1f))
                        } else {
                            drawRect(c, Offset(left, top), Size(s, s), style = Stroke(1f))
                            drawLine(c, Offset(left, top + 1f), Offset(left + s, top + 1f), 2f)
                        }
                    }
                    CaptionButton(CloseWidth, text, hoverColor = CloseHover, hoverGlyph = Color.White, onClick = { wm.close(win) }) { c ->
                        val s = size.height * 0.36f
                        val cx = size.width / 2
                        val cy = size.height / 2
                        drawLine(c, Offset(cx - s / 2, cy - s / 2), Offset(cx + s / 2, cy + s / 2), 1.6f)
                        drawLine(c, Offset(cx - s / 2, cy + s / 2), Offset(cx + s / 2, cy - s / 2), 1.6f)
                    }
                }
            }
            // Client area.
            Box(Modifier.fillMaxSize().background(Color.White)) { win.content(win) }
        }
        if (!win.maximized) ResizeHandles(win, density, areaW, areaH)
    }
}

/** Edges and corners that resize the window (8 px, the Windows 8 frame width). */
@Composable
private fun BoxScope.ResizeHandles(win: DesktopWindow, density: Float, areaW: Float, areaH: Float) {
    fun Modifier.resize(cursor: Int, dx: Int, dy: Int) = this
        .pointerHoverIcon(PointerIcon(Cursor(cursor)))
        .pointerInput(win) {
            detectDragGestures { change, drag ->
                change.consume()
                val ddx = drag.x / density
                val ddy = drag.y / density
                if (dx > 0) win.w = (win.w + ddx).coerceIn(MinW, areaW - win.x)
                if (dx < 0) {
                    val nw = (win.w - ddx).coerceAtLeast(MinW)
                    win.x += win.w - nw
                    win.w = nw
                }
                if (dy > 0) win.h = (win.h + ddy).coerceIn(MinH, areaH - win.y)
                if (dy < 0) {
                    val nh = (win.h - ddy).coerceAtLeast(MinH)
                    win.y = (win.y + win.h - nh).coerceAtLeast(0f)
                    win.h = nh
                }
            }
        }
    val e = Border
    Box(Modifier.align(Alignment.CenterEnd).width(e).fillMaxHeight().resize(Cursor.E_RESIZE_CURSOR, 1, 0))
    Box(Modifier.align(Alignment.CenterStart).width(e).fillMaxHeight().resize(Cursor.W_RESIZE_CURSOR, -1, 0))
    Box(Modifier.align(Alignment.BottomCenter).height(e).fillMaxWidth().resize(Cursor.S_RESIZE_CURSOR, 0, 1))
    Box(Modifier.align(Alignment.TopCenter).height(4.dp).fillMaxWidth().padding(end = CloseWidth + MinMaxWidth * 2).resize(Cursor.N_RESIZE_CURSOR, 0, -1))
    Box(Modifier.align(Alignment.BottomEnd).size(e * 2).resize(Cursor.SE_RESIZE_CURSOR, 1, 1))
    Box(Modifier.align(Alignment.BottomStart).size(e * 2).resize(Cursor.SW_RESIZE_CURSOR, -1, 1))
}

@Composable
private fun CaptionButton(
    width: Dp,
    glyph: Color,
    hoverColor: Color,
    hoverGlyph: Color = glyph,
    onClick: () -> Unit,
    draw: androidx.compose.ui.graphics.drawscope.DrawScope.(Color) -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val pressed by interaction.collectIsPressedAsState()
    Canvas(
        Modifier
            .size(width, CaptionHeight)
            .hoverable(interaction)
            .clickable(interaction, indication = null, onClick = onClick)
            .background(if (pressed) hoverColor.darken() else if (hovered) hoverColor else Color.Transparent),
    ) { draw(if (hovered || pressed) hoverGlyph else glyph) }
}

private fun Color.darken(f: Float = 0.25f) = Color(red * (1 - f), green * (1 - f), blue * (1 - f), alpha)

/** Windows 8 frame metrics at 100 %: 8 px frame, 30 px title bar, 21 px caption buttons. */
private val Border = 8.dp
private val TitleHeight = 30.dp
private val CaptionHeight = 21.dp
private val MinMaxWidth = 27.dp
private val CloseWidth = 47.dp
private const val MinW = 220f
private const val MinH = 140f

private val InactiveFrame = Color(0xFFEBEBEB)

/** The close button under the mouse. */
private val CloseHover = Color(0xFFE04343)
