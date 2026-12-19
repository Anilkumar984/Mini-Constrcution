package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class AppThemePalette(val label: String, val swatch: Color, val heroAccent: Color) {
    AMBER("Amber", Color(0xFFFFB703), Color(0xFF2D3A47)),
    OCEAN("Ocean", Color(0xFF1E88E5), Color(0xFF132D46)),
    EMERALD("Emerald", Color(0xFF159E6E), Color(0xFF14352A)),
    SUNSET("Sunset", Color(0xFFEA580C), Color(0xFF3C2017));

    companion object {
        fun from(raw: String?): AppThemePalette =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: AMBER
    }
}

private val AmberLight = lightColorScheme(
    primary = AmberPrimaryLight,
    onPrimary = Color.White,
    primaryContainer = AmberContainerLight,
    onPrimaryContainer = OnAmberContainerLight,
    secondary = SlateDark,
    onSecondary = Color.White,
    secondaryContainer = SlateContainerLight,
    onSecondaryContainer = OnSlateContainerLight,
    tertiary = EmeraldSafe,
    onTertiary = Color.White,
    tertiaryContainer = EmeraldContainerLight,
    onTertiaryContainer = OnEmeraldContainerLight,
    error = HazardRed,
    onError = Color.White,
    errorContainer = HazardContainerLight,
    onErrorContainer = OnHazardContainerLight,
    background = WarmSandBg,
    onBackground = SlateDark,
    surface = WarmSandSurface,
    onSurface = SlateDark,
    surfaceVariant = WarmSandVariant,
    onSurfaceVariant = SlateMid,
    outline = WarmSandOutline,
    outlineVariant = Color(0xFFEAE3D7)
)

private val AmberDark = darkColorScheme(
    primary = AmberPrimaryDark,
    onPrimary = OnAmberPrimaryDark,
    primaryContainer = AmberContainerDark,
    onPrimaryContainer = OnAmberContainerDark,
    secondary = SlateSecondaryDark,
    onSecondary = SlateDark,
    secondaryContainer = SlateContainerDark,
    onSecondaryContainer = OnSlateContainerDark,
    tertiary = EmeraldDark,
    onTertiary = Color(0xFF002113),
    tertiaryContainer = EmeraldContainerDark,
    onTertiaryContainer = OnEmeraldContainerDark,
    error = HazardDark,
    onError = Color(0xFF490005),
    errorContainer = HazardContainerDark,
    onErrorContainer = Color(0xFFFFDAD6),
    background = AsphaltBg,
    onBackground = Color(0xFFECEFF1),
    surface = AsphaltSurface,
    onSurface = Color(0xFFECEFF1),
    surfaceVariant = AsphaltVariant,
    onSurfaceVariant = Color(0xFFB0BEC5),
    outline = AsphaltOutline,
    outlineVariant = Color(0xFF28303A)
)

private val OceanLight = lightColorScheme(
    primary = OceanPrimaryLight,
    onPrimary = Color.White,
    primaryContainer = OceanContainerLight,
    onPrimaryContainer = OnOceanContainerLight,
    secondary = Color(0xFF1F3A52),
    onSecondary = Color.White,
    secondaryContainer = SlateContainerLight,
    onSecondaryContainer = OnSlateContainerLight,
    tertiary = EmeraldSafe,
    onTertiary = Color.White,
    tertiaryContainer = EmeraldContainerLight,
    onTertiaryContainer = OnEmeraldContainerLight,
    error = HazardRed,
    onError = Color.White,
    errorContainer = HazardContainerLight,
    onErrorContainer = OnHazardContainerLight,
    background = OceanBgLight,
    onBackground = SlateDark,
    surface = Color.White,
    onSurface = SlateDark,
    surfaceVariant = OceanVariantLight,
    onSurfaceVariant = SlateMid,
    outline = OceanOutlineLight,
    outlineVariant = Color(0xFFDCE6F0)
)

private val OceanDark = darkColorScheme(
    primary = OceanPrimaryDark,
    onPrimary = OnOceanPrimaryDark,
    primaryContainer = OceanContainerDark,
    onPrimaryContainer = OnOceanContainerDark,
    secondary = SlateSecondaryDark,
    onSecondary = SlateDark,
    secondaryContainer = Color(0xFF1E2E3F),
    onSecondaryContainer = OnSlateContainerDark,
    tertiary = EmeraldDark,
    onTertiary = Color(0xFF002113),
    tertiaryContainer = EmeraldContainerDark,
    onTertiaryContainer = OnEmeraldContainerDark,
    error = HazardDark,
    onError = Color(0xFF490005),
    errorContainer = HazardContainerDark,
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF0F151C),
    onBackground = Color(0xFFECF3FA),
    surface = Color(0xFF161F29),
    onSurface = Color(0xFFECF3FA),
    surfaceVariant = Color(0xFF202B38),
    onSurfaceVariant = Color(0xFFB0C1D4),
    outline = Color(0xFF334354),
    outlineVariant = Color(0xFF253240)
)

private val EmeraldLight = lightColorScheme(
    primary = ForestPrimaryLight,
    onPrimary = Color.White,
    primaryContainer = ForestContainerLight,
    onPrimaryContainer = OnForestContainerLight,
    secondary = Color(0xFF1F3B31),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDFEDE7),
    onSecondaryContainer = Color(0xFF142E24),
    tertiary = Color(0xFFB36B00),
    onTertiary = Color.White,
    tertiaryContainer = AmberContainerLight,
    onTertiaryContainer = OnAmberContainerLight,
    error = HazardRed,
    onError = Color.White,
    errorContainer = HazardContainerLight,
    onErrorContainer = OnHazardContainerLight,
    background = ForestBgLight,
    onBackground = SlateDark,
    surface = Color.White,
    onSurface = SlateDark,
    surfaceVariant = ForestVariantLight,
    onSurfaceVariant = SlateMid,
    outline = ForestOutlineLight,
    outlineVariant = Color(0xFFD6E6DF)
)

private val EmeraldDarkScheme = darkColorScheme(
    primary = ForestPrimaryDark,
    onPrimary = OnForestPrimaryDark,
    primaryContainer = ForestContainerDark,
    onPrimaryContainer = OnForestContainerDark,
    secondary = Color(0xFF9AC9B6),
    onSecondary = Color(0xFF0E2B20),
    secondaryContainer = Color(0xFF1E362C),
    onSecondaryContainer = Color(0xFFD0EDE0),
    tertiary = AmberPrimaryDark,
    onTertiary = OnAmberPrimaryDark,
    tertiaryContainer = AmberContainerDark,
    onTertiaryContainer = OnAmberContainerDark,
    error = HazardDark,
    onError = Color(0xFF490005),
    errorContainer = HazardContainerDark,
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF0F1714),
    onBackground = Color(0xFFEAF5F0),
    surface = Color(0xFF16211D),
    onSurface = Color(0xFFEAF5F0),
    surfaceVariant = Color(0xFF202F2A),
    onSurfaceVariant = Color(0xFFAEC8BE),
    outline = Color(0xFF334941),
    outlineVariant = Color(0xFF253730)
)

private val SunsetLight = lightColorScheme(
    primary = SunsetPrimaryLight,
    onPrimary = Color.White,
    primaryContainer = SunsetContainerLight,
    onPrimaryContainer = OnSunsetContainerLight,
    secondary = Color(0xFF3B2822),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEFE4DF),
    onSecondaryContainer = Color(0xFF2D1B16),
    tertiary = EmeraldSafe,
    onTertiary = Color.White,
    tertiaryContainer = EmeraldContainerLight,
    onTertiaryContainer = OnEmeraldContainerLight,
    error = HazardRed,
    onError = Color.White,
    errorContainer = HazardContainerLight,
    onErrorContainer = OnHazardContainerLight,
    background = SunsetBgLight,
    onBackground = SlateDark,
    surface = Color.White,
    onSurface = SlateDark,
    surfaceVariant = SunsetVariantLight,
    onSurfaceVariant = Color(0xFF534039),
    outline = SunsetOutlineLight,
    outlineVariant = Color(0xFFECDBD3)
)

private val SunsetDark = darkColorScheme(
    primary = SunsetPrimaryDark,
    onPrimary = OnSunsetPrimaryDark,
    primaryContainer = SunsetContainerDark,
    onPrimaryContainer = OnSunsetContainerDark,
    secondary = Color(0xFFD8B8AC),
    onSecondary = Color(0xFF341E16),
    secondaryContainer = Color(0xFF3C2922),
    onSecondaryContainer = Color(0xFFF3DDD4),
    tertiary = EmeraldDark,
    onTertiary = Color(0xFF002113),
    tertiaryContainer = EmeraldContainerDark,
    onTertiaryContainer = OnEmeraldContainerDark,
    error = HazardDark,
    onError = Color(0xFF490005),
    errorContainer = HazardContainerDark,
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF181210),
    onBackground = Color(0xFFF7ECE7),
    surface = Color(0xFF211A17),
    onSurface = Color(0xFFF7ECE7),
    surfaceVariant = Color(0xFF2E2420),
    onSurfaceVariant = Color(0xFFCBB5AC),
    outline = Color(0xFF4A3A33),
    outlineVariant = Color(0xFF362A25)
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MiniConstructionTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    palette: AppThemePalette = AppThemePalette.AMBER,
    content: @Composable () -> Unit
) {
    val scheme = when (palette) {
        AppThemePalette.AMBER -> if (darkTheme) AmberDark else AmberLight
        AppThemePalette.OCEAN -> if (darkTheme) OceanDark else OceanLight
        AppThemePalette.EMERALD -> if (darkTheme) EmeraldDarkScheme else EmeraldLight
        AppThemePalette.SUNSET -> if (darkTheme) SunsetDark else SunsetLight
    }
    MaterialTheme(
        colorScheme = scheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
