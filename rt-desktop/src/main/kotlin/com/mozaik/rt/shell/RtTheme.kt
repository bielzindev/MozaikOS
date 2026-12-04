package com.mozaik.rt.shell

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wpreborn.core.theme.SegoeFamily

/**
 * Windows RT 8.1 measurements, taken from the Start screen screenshot of the Surface 2 user guide
 * (medium tile = 120 px reference): tiles on a 64 px grid (56 px small tile + 8 px gutter), 56 px
 * between groups, tiles starting 140 px from the top, the "Start" title on a 76 px baseline.
 * The 120 px left margin is the Windows 8 page silhouette.
 */
object RtMetrics {
    val Unit = 64.dp
    val Gutter = 8.dp
    val GroupGap = 56.dp
    val Left = 120.dp
    val TilesTop = 140.dp
    val TilesBottom = 80.dp
    val TitleBaseline = 76.dp
    val UserBaseline = 70.dp
    val UserPicture = 48.dp
    val UserPictureTop = 36.dp
    val Right = 40.dp
    val TaskbarHeight = 40.dp

    /** WinJS app bar: 88 px high, 100 px per command, 40 px round buttons. */
    val AppBarHeight = 88.dp
    val AppBarCommand = 100.dp

    /** Narrow charm pane (Search, Settings) of Windows 8.1. */
    val PaneWidth = 346.dp

    /** Apps view: rows of 40 px items in 260 px wide columns. */
    val AppItemHeight = 40.dp
    val AppItemGap = 8.dp
    val AppColumn = 260.dp
}

/** Colours of the shell. The default Start background is the purple of the guide's screenshot. */
object RtColors {
    val StartBackground = Color(0xFF2D2244)
    /** Desktop without wallpaper or registry colour: the Windows 8 default solid blue-grey is unknown here, so a lighter shade of Start keeps the Desktop tile visible. */
    val DesktopBackground = Color(0xFF3E3260)
    val Taskbar = Color.Black.copy(alpha = 0.45f)
    val FlyoutBackground = Color.White
    val FlyoutText = Color.Black
    val FlyoutHover = Color(0xFFE5E5E5)

    /** WinJS ui-dark app bar background. */
    val AppBar = Color(0xFF222222)

    /** Charm panes: a darker shade of the Start background. */
    val Pane = Color(0xFF1F1830)
}

/** The Windows 8.1 type ramp used by the shell (Segoe UI; px at 100 % scaling). */
object RtType {
    /** "Start": Segoe UI Light, measured cap height 25.7 px. */
    val StartTitle = TextStyle(fontFamily = SegoeFamily, fontWeight = FontWeight.Light, fontSize = 36.sp, color = Color.White)

    /** The user name at the top right (20 pt Light). */
    val UserName = TextStyle(fontFamily = SegoeFamily, fontWeight = FontWeight.Light, fontSize = 26.sp, color = Color.White)

    /** Tile names (11 pt). */
    val TileLabel = TextStyle(fontFamily = SegoeFamily, fontWeight = FontWeight.Normal, fontSize = 14.sp, color = Color.White)

    /** Menu commands and body text (11 pt). */
    val Body = TextStyle(fontFamily = SegoeFamily, fontWeight = FontWeight.Normal, fontSize = 15.sp)

    /** Taskbar clock (9 pt). */
    val Tray = TextStyle(fontFamily = SegoeFamily, fontWeight = FontWeight.Normal, fontSize = 12.sp, color = Color.White)
}
