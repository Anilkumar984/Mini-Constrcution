package com.example.feature.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.MainUiState
import com.example.ui.components.EmojiAccentBadge
import com.example.ui.components.ToyCategoryIconBadge
import com.example.ui.theme.AppEmojiStyle
import com.example.ui.theme.AppFontFamily
import com.example.ui.theme.AppIconStyle
import com.example.ui.theme.AppThemePalette
import com.example.ui.theme.MAX_FONT_SCALE
import com.example.ui.theme.MAX_ICON_SCALE
import com.example.ui.theme.MIN_FONT_SCALE
import com.example.ui.theme.MIN_ICON_SCALE
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppearanceSettingsScreen(
    state: MainUiState,
    onBack: () -> Unit,
    onSetTheme: (Boolean, Boolean) -> Unit,
    onSetThemePalette: (AppThemePalette) -> Unit,
    onSetFontFamily: (AppFontFamily) -> Unit,
    onSetFontScale: (Float) -> Unit,
    onSetIconScale: (Float) -> Unit,
    onSetIconStyle: (AppIconStyle) -> Unit,
    onSetEmojiStyle: (AppEmojiStyle) -> Unit,
    onResetAppearance: () -> Unit
) {
    BackHandler(onBack = onBack)
    val fontPct = (state.fontScale * 100f).roundToInt()
    val iconPct = (state.iconScale * 100f).roundToInt()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Appearance & Themes") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("appearance_back_button")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                },
                actions = {
                    TextButton(
                        onClick = onResetAppearance,
                        modifier = Modifier.testTag("reset_appearance_button")
                    ) {
                        Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Reset")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Live Preview Card at top so every tweak is visible immediately
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "LIVE PREVIEW",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ToyCategoryIconBadge(category = "Excavator", containerSize = 42.dp, iconSize = 31.dp)
                            ToyCategoryIconBadge(category = "Dumper", containerSize = 42.dp, iconSize = 31.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text("EXC-01 • Active Ride", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Sample timer & fleet card",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    "08:42",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    "₹150",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf("🚜", "🚚", "🏗️", "🚧", "⏱️", "💰").forEach { em ->
                                EmojiAccentBadge(emoji = em, size = 30.dp)
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${state.fontFamily.label} • ${state.iconStyle.label} • $fontPct% / $iconPct%",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(state.themePalette.heroStart, state.themePalette.heroAccent)
                                        )
                                    )
                                    .padding(horizontal = 14.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = "+ Start",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }

            // Mode & Dual-Color Gradient Themes
            item {
                SectionCard(title = "Theme & Mode") {
                    Text("Display Mode", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = state.followSystemTheme,
                            onClick = { onSetTheme(true, false) },
                            label = { Text("System") }
                        )
                        FilterChip(
                            selected = !state.followSystemTheme && !state.darkTheme,
                            onClick = { onSetTheme(false, false) },
                            label = { Text("Light") }
                        )
                        FilterChip(
                            selected = !state.followSystemTheme && state.darkTheme,
                            onClick = { onSetTheme(false, true) },
                            label = { Text("Dark") }
                        )
                    }
                    Text("Color Theme (✦ Dual Gradient)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppThemePalette.entries.forEach { palette ->
                            val selected = state.themePalette == palette
                            Surface(
                                onClick = { onSetThemePalette(palette) },
                                shape = MaterialTheme.shapes.medium,
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.linearGradient(listOf(palette.heroStart, palette.heroAccent))
                                            )
                                    )
                                    Text(
                                        text = if (palette.isDualGradient) "${palette.label} ✦" else palette.label,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // App Icon & Emoji Styles
            item {
                SectionCard(title = "Icons & Emojis") {
                    Text("App Icon Style", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppIconStyle.entries.forEach { st ->
                            FilterChip(
                                selected = state.iconStyle == st,
                                onClick = { onSetIconStyle(st) },
                                label = { Text(st.label) },
                                modifier = Modifier.testTag("icon_style_${st.name.lowercase()}")
                            )
                        }
                    }

                    Text("Emoji Style", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppEmojiStyle.entries.forEach { em ->
                            FilterChip(
                                selected = state.emojiStyle == em,
                                onClick = { onSetEmojiStyle(em) },
                                label = { Text(em.label) },
                                modifier = Modifier.testTag("emoji_style_${em.name.lowercase()}")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Icon Size", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = "$iconPct%",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = state.iconScale.coerceIn(MIN_ICON_SCALE, MAX_ICON_SCALE),
                        onValueChange = { onSetIconScale((it * 100f).roundToInt() / 100f) },
                        valueRange = MIN_ICON_SCALE..MAX_ICON_SCALE,
                        modifier = Modifier.testTag("icon_size_slider")
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Compact" to 0.82f, "Normal" to 1.00f, "Large" to 1.16f, "XL" to 1.30f).forEach { (label, scale) ->
                            FilterChip(
                                selected = abs(state.iconScale - scale) < 0.03f,
                                onClick = { onSetIconScale(scale) },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }

            // Font Family & Font Size
            item {
                SectionCard(title = "Typography & Font Size") {
                    Text("Font Style", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppFontFamily.entries.forEach { fam ->
                            FilterChip(
                                selected = state.fontFamily == fam,
                                onClick = { onSetFontFamily(fam) },
                                label = { Text(text = fam.label, fontFamily = fam.toFontFamily()) },
                                modifier = Modifier.testTag("font_family_${fam.name.lowercase()}")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Font Size", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = "$fontPct%",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = state.fontScale.coerceIn(MIN_FONT_SCALE, MAX_FONT_SCALE),
                        onValueChange = { onSetFontScale((it * 100f).roundToInt() / 100f) },
                        valueRange = MIN_FONT_SCALE..MAX_FONT_SCALE,
                        modifier = Modifier.testTag("font_size_slider")
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "XS" to 0.80f,
                            "Small" to 0.86f,
                            "Default" to 0.92f,
                            "Normal" to 1.00f,
                            "Large" to 1.12f,
                            "XL" to 1.24f
                        ).forEach { (label, scale) ->
                            FilterChip(
                                selected = abs(state.fontScale - scale) < 0.025f,
                                onClick = { onSetFontScale(scale) },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}
