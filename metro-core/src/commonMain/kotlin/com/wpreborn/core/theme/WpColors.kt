package com.wpreborn.core.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/**
 * The 20 accent colors shipped with Windows Phone 8 / 8.1, with their original hex values.
 */
enum class AccentColor(val color: Color) {
    Lime(Color(0xFFA4C400)),
    Green(Color(0xFF60A917)),
    Emerald(Color(0xFF008A00)),
    Teal(Color(0xFF00ABA9)),
    Cyan(Color(0xFF1BA1E2)),
    Cobalt(Color(0xFF0050EF)),
    Indigo(Color(0xFF6A00FF)),
    Violet(Color(0xFFAA00FF)),
    Pink(Color(0xFFF472D0)),
    Magenta(Color(0xFFD80073)),
    Crimson(Color(0xFFA20025)),
    Red(Color(0xFFE51400)),
    Orange(Color(0xFFFA6800)),
    Amber(Color(0xFFF0A30A)),
    Yellow(Color(0xFFE3C800)),
    Brown(Color(0xFF825A2C)),
    Olive(Color(0xFF6D8764)),
    Steel(Color(0xFF647687)),
    Mauve(Color(0xFF76608A)),
    Taupe(Color(0xFF87794E));

    companion object {
        fun fromName(name: String?): AccentColor = entries.firstOrNull { it.name == name } ?: Cobalt
    }
}

/**
 * Theme brushes, named after the PhoneXxxBrush resources of the Windows Phone SDK.
 */
data class WpPalette(
    val isDark: Boolean,
    val background: Color,
    val foreground: Color,
    /** PhoneSubtleBrush: secondary text. */
    val subtle: Color,
    /** PhoneChromeBrush: application bar, context menus, message boxes. */
    val chrome: Color,
    /** PhoneDisabledBrush. */
    val disabled: Color,
    /** Inactive pivot headers. */
    val inactive: Color,
    /** PhoneTextBoxBrush (unfocused text box). */
    val textBox: Color,
    /** PhoneTextBoxEditBackgroundBrush (focused text box). */
    val textBoxFocused: Color,
    /** Hairline separators. */
    val divider: Color,
    /** Background of keypad keys and similar raised controls. */
    val raised: Color,
) {
    companion object {
        val Dark = WpPalette(
            isDark = true,
            background = Color.Black,
            foreground = Color.White,
            subtle = Color(0x99FFFFFF),
            chrome = Color(0xFF1F1F1F),
            disabled = Color(0x66FFFFFF),
            inactive = Color(0x59FFFFFF),
            textBox = Color(0xBFFFFFFF),
            textBoxFocused = Color.White,
            divider = Color(0x33FFFFFF),
            raised = Color(0xFF262626),
        )
        val Light = WpPalette(
            isDark = false,
            background = Color.White,
            foreground = Color.Black,
            subtle = Color(0x66000000),
            chrome = Color(0xFFDDDDDD),
            disabled = Color(0x4D000000),
            inactive = Color(0x4D000000),
            textBox = Color(0x26000000),
            textBoxFocused = Color.White,
            divider = Color(0x26000000),
            raised = Color(0xFFE5E5E5),
        )
    }
}

/** A darker shade of a color, used e.g. for sent SMS bubbles. */
fun Color.darker(fraction: Float = 0.3f): Color = lerp(this, Color.Black, fraction)

fun Color.lighter(fraction: Float = 0.3f): Color = lerp(this, Color.White, fraction)
