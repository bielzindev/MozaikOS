package com.wpreborn.core.theme

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.wpreborn.metro.R

/** Open Sans (SIL OFL), the typeface of Mozaik. It has no SemiLight cut, so Light stands in for it. */
actual val SegoeFamily: FontFamily = FontFamily(
    Font(R.font.opensans_light, FontWeight.Light),
    Font(R.font.opensans_light, FontWeight.ExtraLight),
    Font(R.font.opensans_regular, FontWeight.Normal),
    Font(R.font.opensans_semibold, FontWeight.SemiBold),
    Font(R.font.opensans_bold, FontWeight.Bold),
)
