package com.wpreborn.core.theme

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.Font
import java.io.File

/**
 * Segoe UI as installed with Windows (Light, Semilight, Regular, Semibold, Bold). It is never
 * bundled: elsewhere, or when a cut is missing, the family falls back to the Open Sans (SIL OFL)
 * shipped in the resources.
 */
actual val SegoeFamily: FontFamily = segoeFromSystem() ?: FontFamily(
    Font("fonts/opensans_light.ttf", FontWeight.Light),
    Font("fonts/opensans_light.ttf", FontWeight.ExtraLight),
    Font("fonts/opensans_regular.ttf", FontWeight.Normal),
    Font("fonts/opensans_semibold.ttf", FontWeight.SemiBold),
    Font("fonts/opensans_bold.ttf", FontWeight.Bold),
)

private fun segoeFromSystem(): FontFamily? {
    val dir = File(System.getenv("WINDIR") ?: "C:\\Windows", "Fonts")
    val cuts = listOf(
        "segoeuil.ttf" to FontWeight.Light,
        "segoeuisl.ttf" to FontWeight.ExtraLight, // SemiLight, see [SemiLight]
        "segoeui.ttf" to FontWeight.Normal,
        "seguisb.ttf" to FontWeight.SemiBold,
        "segoeuib.ttf" to FontWeight.Bold,
    ).map { (name, weight) -> File(dir, name) to weight }
    if (cuts.any { !it.first.isFile }) return null
    return runCatching { FontFamily(cuts.map { (file, weight) -> Font(file, weight) }) }.getOrNull()
}
