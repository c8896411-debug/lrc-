package com.example.model

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight

data class LrcWord(
    val text: String,
    val startMs: Long,
    val endMs: Long
)

data class LrcLine(
    val startMs: Long,
    val endMs: Long,
    val text: String,
    val words: List<LrcWord> = emptyList()
)

enum class LyricAnimationType(val label: String, val description: String) {
    KARAOKE_FILL("Karaoke", "Remplissage progressif mot par mot"),
    TYPEWRITER("Machine à écrire", "Apparition lettre par lettre"),
    SMOOTH_FADE("Fondu doux", "Transition fluide avec flou"),
    GLOW_PULSE("Pulsation néon", "Lueur rythmée avec la basse"),
    BOUNCE("Rebond", "Animation dynamique de rebond"),
    MINIMAL_HIGHLIGHT("Surlignage", "Changement de couleur épuré")
}

enum class LyricPosition(val label: String) {
    TOP("Haut"),
    ABOVE_CASSETTE("Au-dessus"),
    CENTER("Centre"),
    BELOW_CASSETTE("En dessous")
}

enum class BuiltInFont(val label: String, val fontFamily: FontFamily, val fontStyle: FontStyle = FontStyle.Normal, val fontWeight: FontWeight = FontWeight.Normal) {
    SCRIPT_CURSIVE("Cursive", FontFamily.Cursive, FontStyle.Italic, FontWeight.Bold),
    SERIF_ELEGANT("Serif", FontFamily.Serif, FontStyle.Normal, FontWeight.Medium),
    SANS_MODERN("Sans", FontFamily.SansSerif, FontStyle.Normal, FontWeight.Normal),
    MONOSPACE_RETRO("Pixel / Mono", FontFamily.Monospace, FontStyle.Normal, FontWeight.Bold),
    DISPLAY_BOLD("Impact", FontFamily.SansSerif, FontStyle.Normal, FontWeight.ExtraBold),
    ELEGANT_ITALIC("Élégant", FontFamily.Serif, FontStyle.Italic, FontWeight.SemiBold),
    CUSTOM("Personnalisée", FontFamily.Default, FontStyle.Normal, FontWeight.Normal)
}

data class CustomFontItem(
    val id: String,
    val name: String,
    val filePath: String
)

data class LyricStyle(
    val fontChoice: BuiltInFont = BuiltInFont.SCRIPT_CURSIVE,
    val customFontName: String? = null,
    val customFontPath: String? = null,
    val fontSizeSp: Float = 24f,
    val primaryTextColor: Color = Color.White,
    val highlightColor: Color = Color(0xFFFF7A59), // Warm coral/amber
    val secondaryTextColor: Color = Color(0x99FFFFFF),
    val glowColor: Color = Color(0xFFFF5722),
    val animationType: LyricAnimationType = LyricAnimationType.KARAOKE_FILL,
    val position: LyricPosition = LyricPosition.ABOVE_CASSETTE,
    val showTimestamp: Boolean = true,
    val showNextLinePreview: Boolean = true,
    val textShadowRadius: Float = 12f,
    val italicAccent: Boolean = true
)
