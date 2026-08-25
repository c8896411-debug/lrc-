package com.example.ui.components

import android.graphics.Typeface
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.*
import java.io.File

enum class CustomizationTab(val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    POLICE("POLICE", Icons.Default.FontDownload),
    ANIMATION("ANIMATION", Icons.Default.Star),
    COULEUR("COULEUR", Icons.Default.WaterDrop),
    POSITION("POSITION", Icons.Default.CropFree)
}

@Composable
fun CustomizationPanel(
    lyricStyle: LyricStyle,
    onUpdateLyricStyle: (LyricStyle) -> Unit,
    customFonts: List<CustomFontItem> = emptyList(),
    onSelectCustomFont: (CustomFontItem) -> Unit = {},
    onDeleteCustomFont: (String) -> Unit = {},
    cassetteTheme: CassetteTheme,
    onSelectCassetteTheme: (CassetteTheme) -> Unit,
    backgroundConfig: BackgroundConfig,
    onUpdateBackgroundConfig: (BackgroundConfig) -> Unit,
    onPickCustomFont: () -> Unit,
    onPickBackgroundImage: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf(CustomizationTab.POLICE) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 16.dp, bottomEnd = 16.dp))
            .background(Color(0xFF161022))
            .border(1.dp, Color(0x33A855F7), RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 16.dp, bottomEnd = 16.dp))
            .padding(vertical = 10.dp, horizontal = 12.dp)
    ) {
        // 1. Tab Selector Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CustomizationTab.values().forEach { tab ->
                val isSelected = (selectedTab == tab)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { selectedTab = tab }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = if (isSelected) Color(0xFFFF6B6B) else Color(0x88FFFFFF),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = tab.label,
                            color = if (isSelected) Color(0xFFFF6B6B) else Color(0x88FFFFFF),
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            letterSpacing = 0.5.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(3.dp))

                    // Active Tab Artistic Gradient Underline
                    Box(
                        modifier = Modifier
                            .width(36.dp)
                            .height(2.dp)
                            .background(
                                if (isSelected) Brush.horizontalGradient(listOf(Color(0xFFFF6B6B), Color(0xFFD946EF))) else Brush.linearGradient(listOf(Color.Transparent, Color.Transparent)),
                                RoundedCornerShape(1.dp)
                            )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 2. Tab Content Views
        when (selectedTab) {
            CustomizationTab.POLICE -> {
                FontSelectorContent(
                    currentFont = lyricStyle.fontChoice,
                    currentCustomPath = lyricStyle.customFontPath,
                    customFonts = customFonts,
                    onSelectFont = { chosen ->
                        onUpdateLyricStyle(lyricStyle.copy(fontChoice = chosen, customFontPath = null, customFontName = null))
                    },
                    onSelectCustomFont = onSelectCustomFont,
                    onDeleteCustomFont = onDeleteCustomFont,
                    onPickCustomFont = onPickCustomFont
                )
            }
            CustomizationTab.ANIMATION -> {
                AnimationSelectorContent(
                    currentAnimation = lyricStyle.animationType,
                    onSelectAnimation = { anim ->
                        onUpdateLyricStyle(lyricStyle.copy(animationType = anim))
                    }
                )
            }
            CustomizationTab.COULEUR -> {
                ColorSelectorContent(
                    currentStyle = lyricStyle,
                    onUpdateStyle = onUpdateLyricStyle,
                    currentTheme = cassetteTheme,
                    onSelectTheme = onSelectCassetteTheme,
                    backgroundConfig = backgroundConfig,
                    onUpdateBackground = onUpdateBackgroundConfig,
                    onPickBackgroundImage = onPickBackgroundImage
                )
            }
            CustomizationTab.POSITION -> {
                PositionSelectorContent(
                    currentStyle = lyricStyle,
                    onUpdateStyle = onUpdateLyricStyle
                )
            }
        }
    }
}

@Composable
private fun FontSelectorContent(
    currentFont: BuiltInFont,
    currentCustomPath: String?,
    customFonts: List<CustomFontItem>,
    onSelectFont: (BuiltInFont) -> Unit,
    onSelectCustomFont: (CustomFontItem) -> Unit,
    onDeleteCustomFont: (String) -> Unit,
    onPickCustomFont: () -> Unit
) {
    val scrollState = rememberScrollState()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(scrollState)
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Built-in fonts
        BuiltInFont.values().forEach { font ->
            if (font == BuiltInFont.CUSTOM) return@forEach

            val isSelected = (currentFont == font && currentCustomPath == null)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(58.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isSelected) Color(0x33D946EF) else Color(0x15FFFFFF))
                    .border(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) Color(0xFFD946EF) else Color(0x22FFFFFF),
                        shape = RoundedCornerShape(10.dp)
                    )
                    .clickable { onSelectFont(font) }
                    .padding(vertical = 6.dp)
            ) {
                Text(
                    text = "Aa",
                    color = if (isSelected) Color(0xFFFF9E40) else Color.White,
                    fontSize = 18.sp,
                    fontFamily = font.fontFamily,
                    fontStyle = font.fontStyle,
                    fontWeight = font.fontWeight
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = font.label,
                    color = if (isSelected) Color.White else Color(0x88FFFFFF),
                    fontSize = 9.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Saved Custom Fonts
        customFonts.forEach { item ->
            val isSelected = (currentFont == BuiltInFont.CUSTOM && currentCustomPath == item.filePath)
            val customFamily = remember(item.filePath) {
                try {
                    val file = File(item.filePath)
                    if (file.exists()) {
                        val tf = Typeface.createFromFile(file)
                        if (tf != null) FontFamily(tf) else FontFamily.Default
                    } else {
                        FontFamily.Default
                    }
                } catch (e: Exception) {
                    FontFamily.Default
                }
            }

            Box(
                modifier = Modifier
                    .width(76.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isSelected) Color(0x33D946EF) else Color(0x15FFFFFF))
                    .border(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) Color(0xFFFF6B6B) else Color(0x33A855F7),
                        shape = RoundedCornerShape(10.dp)
                    )
                    .clickable { onSelectCustomFont(item) }
                    .padding(horizontal = 6.dp, vertical = 6.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Aa",
                        color = if (isSelected) Color(0xFFFF9E40) else Color.White,
                        fontSize = 18.sp,
                        fontFamily = customFamily,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = item.name,
                        color = if (isSelected) Color.White else Color(0xAAFFFFFF),
                        fontSize = 9.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Small delete button for custom font
                IconButton(
                    onClick = { onDeleteCustomFont(item.id) },
                    modifier = Modifier
                        .size(16.dp)
                        .align(Alignment.TopEnd)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Supprimer la police",
                        tint = Color(0x88FFFFFF),
                        modifier = Modifier.size(10.dp)
                    )
                }
            }
        }

        // Custom Font Import Button (.TTF / .OTF)
        Box(
            modifier = Modifier
                .height(48.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0x1AFFFFFF))
                .border(
                    width = 1.dp,
                    color = Color(0x44A855F7),
                    shape = RoundedCornerShape(10.dp)
                )
                .clickable { onPickCustomFont() }
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Importer Police",
                    tint = Color(0xFFFF9E40),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "+ Police .ttf",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun AnimationSelectorContent(
    currentAnimation: LyricAnimationType,
    onSelectAnimation: (LyricAnimationType) -> Unit
) {
    val scrollState = rememberScrollState()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(scrollState)
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        LyricAnimationType.values().forEach { anim ->
            val isSelected = (currentAnimation == anim)
            FilterChip(
                selected = isSelected,
                onClick = { onSelectAnimation(anim) },
                label = {
                    Text(
                        text = anim.label,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Color(0xFFD946EF),
                    selectedLabelColor = Color.White,
                    containerColor = Color(0x1AFFFFFF),
                    labelColor = Color(0xCCFFFFFF)
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = isSelected,
                    borderColor = Color(0x33A855F7),
                    selectedBorderColor = Color(0xFFD946EF)
                )
            )
        }
    }
}

@Composable
private fun ColorSelectorContent(
    currentStyle: LyricStyle,
    onUpdateStyle: (LyricStyle) -> Unit,
    currentTheme: CassetteTheme,
    onSelectTheme: (CassetteTheme) -> Unit,
    backgroundConfig: BackgroundConfig,
    onUpdateBackground: (BackgroundConfig) -> Unit,
    onPickBackgroundImage: () -> Unit
) {
    val highlightColors = listOf(
        Color(0xFFFF6B6B), // Artistic Coral
        Color(0xFFFF9E40), // Sunset Amber
        Color(0xFFD946EF), // Neon Magenta
        Color(0xFFA855F7), // Electric Lavender
        Color(0xFF38BDF8), // Sky Cyan
        Color(0xFFFBBF24), // Gold
        Color.White
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Preset Themes
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Thème :", fontSize = 11.sp, color = Color(0xAAFFFFFF))
            CassetteThemes.ALL.forEach { theme ->
                val isSelected = (currentTheme.id == theme.id)
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(theme.ambientGlowColor)
                        .border(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) Color.White else Color.Transparent,
                            shape = CircleShape
                        )
                        .clickable { onSelectTheme(theme) }
                )
            }
        }

        // Lyric Highlight Color
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Couleur paroles :", fontSize = 11.sp, color = Color(0xAAFFFFFF))
            highlightColors.forEach { color ->
                val isSelected = (currentStyle.highlightColor == color)
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(color)
                        .border(
                            width = if (isSelected) 2.dp else 0.dp,
                            color = Color.White,
                            shape = CircleShape
                        )
                        .clickable {
                            onUpdateStyle(
                                currentStyle.copy(
                                    highlightColor = color,
                                    glowColor = color
                                )
                            )
                        }
                )
            }
        }

        // Custom Background Button & Opacity Controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0x14FFFFFF))
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onPickBackgroundImage,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0x33FFFFFF)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Image,
                        contentDescription = "Image de fond",
                        modifier = Modifier.size(14.dp),
                        tint = Color.White
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (backgroundConfig.customImageUri != null) "Changer l'image" else "+ Image de fond",
                        fontSize = 11.sp,
                        color = Color.White
                    )
                }

                if (backgroundConfig.customImageUri != null) {
                    TextButton(
                        onClick = { onUpdateBackground(backgroundConfig.copy(customImageUri = null)) }
                    ) {
                        Text("Supprimer", fontSize = 10.sp, color = Color(0xFFFF5252))
                    }
                }
            }

            // Opacity / Visibility percentage slider when image is present
            if (backgroundConfig.customImageUri != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Visibilité fond : ${(backgroundConfig.opacity * 100).toInt()}%",
                        fontSize = 10.sp,
                        color = Color(0xEEFFFFFF),
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Slider(
                        value = backgroundConfig.opacity,
                        onValueChange = { onUpdateBackground(backgroundConfig.copy(opacity = it)) },
                        valueRange = 0.05f..1.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = Color(0xFFFF9E40),
                            activeTrackColor = Color(0xFFFF9E40),
                            inactiveTrackColor = Color(0x33FFFFFF)
                        ),
                        modifier = Modifier.weight(1f).height(24.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PositionSelectorContent(
    currentStyle: LyricStyle,
    onUpdateStyle: (LyricStyle) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // Placement buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            LyricPosition.values().forEach { pos ->
                val isSelected = (currentStyle.position == pos)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) Color(0xFFD946EF) else Color(0x1AFFFFFF))
                        .border(
                            1.dp,
                            if (isSelected) Color(0xFFFF6B6B) else Color(0x22FFFFFF),
                            RoundedCornerShape(8.dp)
                        )
                        .clickable { onUpdateStyle(currentStyle.copy(position = pos)) }
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = pos.label,
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }

        // Font Size Slider
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Taille : ${currentStyle.fontSizeSp.toInt()}sp", fontSize = 10.sp, color = Color(0xAAFFFFFF))
            Spacer(modifier = Modifier.width(8.dp))
            Slider(
                value = currentStyle.fontSizeSp,
                onValueChange = { onUpdateStyle(currentStyle.copy(fontSizeSp = it)) },
                valueRange = 16f..36f,
                colors = SliderDefaults.colors(
                    thumbColor = Color(0xFFFF6B6B),
                    activeTrackColor = Color(0xFFD946EF),
                    inactiveTrackColor = Color(0x33FFFFFF)
                ),
                modifier = Modifier.weight(1f).height(20.dp)
            )
        }

        // Toggles for Timestamp & Next Line
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable {
                    onUpdateStyle(currentStyle.copy(showTimestamp = !currentStyle.showTimestamp))
                }
            ) {
                Checkbox(
                    checked = currentStyle.showTimestamp,
                    onCheckedChange = { onUpdateStyle(currentStyle.copy(showTimestamp = it)) },
                    colors = CheckboxDefaults.colors(checkedColor = Color(0xFFD946EF))
                )
                Text("Horodatage [00:12]", fontSize = 10.sp, color = Color.White)
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable {
                    onUpdateStyle(currentStyle.copy(showNextLinePreview = !currentStyle.showNextLinePreview))
                }
            ) {
                Checkbox(
                    checked = currentStyle.showNextLinePreview,
                    onCheckedChange = { onUpdateStyle(currentStyle.copy(showNextLinePreview = it)) },
                    colors = CheckboxDefaults.colors(checkedColor = Color(0xFFD946EF))
                )
                Text("Ligne suivante", fontSize = 10.sp, color = Color.White)
            }
        }
    }
}
