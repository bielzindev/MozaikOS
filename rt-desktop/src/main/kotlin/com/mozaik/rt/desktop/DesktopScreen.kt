package com.mozaik.rt.desktop

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mozaik.rt.platform.WindowsShell
import com.mozaik.rt.shell.RtColors
import com.mozaik.rt.shell.RtMetrics
import com.mozaik.rt.shell.RtType
import com.wpreborn.core.ui.wpClickable
import java.io.File
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.delay

/**
 * The desktop (first version): the user's wallpaper and the taskbar with the Start button, File
 * Explorer and the clock. Windows, icons and the file explorer of our own come in later phases.
 */
@Composable
fun DesktopScreen(wallpaper: ImageBitmap?, onStart: () -> Unit) {
    Box(Modifier.fillMaxSize().background(remember { WindowsShell.desktopColor() } ?: RtColors.DesktopBackground)) {
        if (wallpaper != null) {
            Image(wallpaper, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
        Taskbar(Modifier.align(Alignment.BottomStart), onStart)
    }
}

@Composable
private fun Taskbar(modifier: Modifier, onStart: () -> Unit) {
    Row(
        modifier.fillMaxWidth().height(RtMetrics.TaskbarHeight).background(RtColors.Taskbar),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TaskbarButton(width = 48.dp, onClick = onStart) { StartGlyph(Modifier.align(Alignment.Center).size(18.dp)) }
        val explorer = remember { File(System.getenv("WINDIR") ?: "C:\\Windows", "explorer.exe") }
        val icon = remember { WindowsShell.icon(explorer, 32)?.toComposeImageBitmap() }
        if (WindowsShell.isWindows) {
            TaskbarButton(width = 60.dp, onClick = { runCatching { ProcessBuilder(explorer.path).start() } }) {
                if (icon != null) Image(icon, null, Modifier.align(Alignment.Center).size(24.dp))
            }
        }
        Spacer(Modifier.weight(1f))
        Clock(Modifier.padding(horizontal = 10.dp))
    }
}

@Composable
private fun TaskbarButton(width: androidx.compose.ui.unit.Dp, onClick: () -> Unit, content: @Composable BoxScope.() -> Unit) {
    val hover = remember { MutableInteractionSource() }
    val hovered by hover.collectIsHoveredAsState()
    Box(
        Modifier
            .width(width)
            .fillMaxHeight()
            .hoverable(hover)
            .background(if (hovered) Color.White.copy(alpha = 0.15f) else Color.Transparent)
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
