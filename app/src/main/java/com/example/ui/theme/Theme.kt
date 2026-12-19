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

enum class AppThemePalette(
    val label: String,
    val swatch: Color,
    val heroStart: Color,
    val heroAccent: Color
) {
    GOOGLE("Google Blue", Color(0xFF1A73E8), Color(0xFF174EA6), Color(0xFF1A73E8)),
    OCEAN("Royal Blue", Color(0xFF0B57D0), Color(0xFF0842A0), Color(0xFF0B57D0)),
    EMERALD("Green", Color(0xFF188038), Color(0xFF0F5C2A), Color(0xFF188038)),
    SUNSET("Coral", Color(0xFFD94A1F), Color(0xFF9A2F10), Color(0xFFD94A1F));

    companion object {
        fun from(raw: String?): AppThemePalette =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: GOOGLE
    }
}

private val GoogleLight = lightColorScheme(
    primary = GoogleBlue,
    onPrimary = Color.White,
    primaryContainer = GoogleBlueContainerLight,
    onPrimaryContainer = GoogleBlueDeep,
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
    background = GoogleBgLight,
    onBackground = SlateDark,
    surface = GoogleSurfaceLight,
    onSurface = SlateDark,
    surfaceVariant = GoogleVariantLight,
    onSurfaceVariant = SlateMid,
    outline = GoogleOutlineLight,
    outlineVariant = GoogleOutlineVariantLight
)

private val GoogleDark = darkColorScheme(
    primary = GoogleBlueDark,
    onPrimary = Color(0xFF041E49),
    primaryContainer = GoogleBlueContainerDark,
    onPrimaryContainer = GoogleBlueOnContainerDark,
    secondary = SlateSecondaryDark,
    onSecondary = SlateDark,
    secondaryContainer = SlateContainerDark,
    onSecondaryContainer = OnSlateContainerDark,
    tertiary = EmeraldDark,
    onTertiary = Color(0xFF04391A),
    tertiaryContainer = EmeraldContainerDark,
    onTertiaryContainer = OnEmeraldContainerDark,
    error = HazardDark,
    onError = Color(0xFF490005),
    errorContainer = HazardContainerDark,
    onErrorContainer = Color(0xFFFAD2CF),
    background = AsphaltBg,
    onBackground = Color(0xFFE8EAED),
    surface = AsphaltSurface,
    onSurface = Color(0xFFE8EAED),
    surfaceVariant = AsphaltVariant,
    onSurfaceVariant = Color(0xFF9AA0A6),
    outline = AsphaltOutline,
    outlineVariant = Color(0xFF303134)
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
    onTertiary = Color(0xFF04391A),
    tertiaryContainer = EmeraldContainerDark,
    onTertiaryContainer = OnEmeraldContainerDark,
    error = HazardDark,
    onError = Color(0xFF490005),
    errorContainer = HazardContainerDark,
    onErrorContainer = Color(0xFFFAD2CF),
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
    secondaryContainer = Color(0xFFE7F3EA),
    onSecondaryContainer = Color(0xFF0D5223),
    tertiary = GoogleBlue,
    onTertiary = Color.White,
    tertiaryContainer = GoogleBlueContainerLight,
    onTertiaryContainer = GoogleBlueDeep,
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
    tertiary = GoogleBlueDark,
    onTertiary = Color(0xFF041E49),
    tertiaryContainer = GoogleBlueContainerDark,
    onTertiaryContainer = GoogleBlueOnContainerDark,
    error = HazardDark,
    onError = Color(0xFF490005),
    errorContainer = HazardContainerDark,
    onErrorContainer = Color(0xFFFAD2CF),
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
    secondaryContainer = Color(0xFFF4ECE8),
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
    onSurfaceVariant = Color(0xFF5F504B),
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
    onTertiary = Color(0xFF04391A),
    tertiaryContainer = EmeraldContainerDark,
    onTertiaryContainer = OnEmeraldContainerDark,
    error = HazardDark,
    onError = Color(0xFF490005),
    errorContainer = HazardContainerDark,
    onErrorContainer = Color(0xFFFAD2CF),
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
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun MiniConstructionTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    palette: AppThemePalette = AppThemePalette.GOOGLE,
    content: @Composable () -> Unit
) {
    val scheme = when (palette) {
        AppThemePalette.GOOGLE -> if (darkTheme) GoogleDark else GoogleLight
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
