package com.example.model

import android.net.Uri
import androidx.compose.ui.graphics.Color

data class CassetteTheme(
    val id: String,
    val name: String,
    val ambientGlowColor: Color,
    val labelBgColor: Color,
    val bodyTint: Color,
    val textColor: Color,
    val accentRedColor: Color,
    val tapeColor: Color
)

object CassetteThemes {
    val VINTAGE_AMBER = CassetteTheme(
        id = "vintage_amber",
        name = "Ambre Rétro",
        ambientGlowColor = Color(0xFFFF6F00),
        labelBgColor = Color(0xFFE8E0D2),
        bodyTint = Color(0x33101015),
        textColor = Color(0xFF1E1E1E),
        accentRedColor = Color(0xFFE53935),
        tapeColor = Color(0xFF2A1C16)
    )

    val CYBERPUNK_NEON = CassetteTheme(
        id = "cyberpunk_neon",
        name = "Néon Synthwave",
        ambientGlowColor = Color(0xFF00E5FF),
        labelBgColor = Color(0xFF1B2430),
        bodyTint = Color(0x3300E5FF),
        textColor = Color(0xFFECEFF1),
        accentRedColor = Color(0xFFFF007F),
        tapeColor = Color(0xFF120E24)
    )

    val MIDNIGHT_GOLD = CassetteTheme(
        id = "midnight_gold",
        name = "Or Minuit",
        ambientGlowColor = Color(0xFFFFD54F),
        labelBgColor = Color(0xFF2B2523),
        bodyTint = Color(0x33FFD54F),
        textColor = Color(0xFFFFE082),
        accentRedColor = Color(0xFFFF7043),
        tapeColor = Color(0xFF1A1410)
    )

    val EMERALD_DARK = CassetteTheme(
        id = "emerald_dark",
        name = "Émeraude Profond",
        ambientGlowColor = Color(0xFF00E676),
        labelBgColor = Color(0xFF1C2826),
        bodyTint = Color(0x3300E676),
        textColor = Color(0xFFE0F2F1),
        accentRedColor = Color(0xFFFF5252),
        tapeColor = Color(0xFF0E1A18)
    )

    val ALL = listOf(VINTAGE_AMBER, CYBERPUNK_NEON, MIDNIGHT_GOLD, EMERALD_DARK)
}

data class SongMetadata(
    val title: String = "Blinding Lights",
    val artist: String = "The Weeknd",
    val side: String = "A",
    val tapeType: String = "TYPE I\nNORMAL POSITION",
    val modelLabel: String = "CHF60",
    val noiseReduction: String = "NOISE REDUCTION  ☐ IN  ☐ OUT",
    val durationMs: Long = 201000L, // 3:21
    val audioUri: Uri? = null,
    val isCustomAudio: Boolean = false
)

data class BackgroundConfig(
    val customImageUri: Uri? = null,
    val opacity: Float = 0.70f, // Visibility / Opacity percentage (0.0 to 1.0)
    val blurRadius: Float = 16f,
    val darknessDim: Float = 0.55f,
    val ambientGlowIntensity: Float = 0.85f,
    val showVisualizerWave: Boolean = true
)
