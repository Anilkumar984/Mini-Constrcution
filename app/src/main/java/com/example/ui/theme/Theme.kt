package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val LocalIconScale = compositionLocalOf { DEFAULT_ICON_SCALE }
val LocalIconStyle = compositionLocalOf { AppIconStyle.APPLE }
val LocalEmojiStyle = compositionLocalOf { AppEmojiStyle.APPLE }
val LocalAppPalette = compositionLocalOf { AppThemePalette.INDIGO_VIOLET }

enum class AppIconStyle(val label: String, val tag: String) {
    APPLE("Apple Style", "Glossy squircle"),
    GOOGLE("Google Style", "Material tonal"),
    GLOW("Midnight Glow", "Neon ring"),
    CLASSIC("Classic", "Full color");

    companion object {
        fun from(raw: String?): AppIconStyle =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: APPLE
    }
}

enum class AppEmojiStyle(val label: String, val tag: String) {
    APPLE("Apple Glossy", "Soft shine"),
    GOOGLE("Google Noto", "Flat tonal"),
    MINIMAL("Minimal", "Clean outline");

    companion object {
        fun from(raw: String?): AppEmojiStyle =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: APPLE
    }
}

enum class AppThemePalette(
    val label: String,
    val swatch: Color,
    val heroStart: Color,
    val heroAccent: Color,
    val isDualGradient: Boolean = false
) {
    GOOGLE("Google Blue", Color(0xFF1A73E8), Color(0xFF174EA6), Color(0xFF1A73E8), false),
    INDIGO_VIOLET("Indigo Violet", IndigoVioletStart, IndigoVioletStart, IndigoVioletEnd, true),
    OCEAN_CYAN("Ocean Cyan", OceanCyanStart, OceanCyanStart, OceanCyanEnd, true),
    EMERALD_MINT("Emerald Mint", EmeraldMintStart, EmeraldMintStart, EmeraldMintEnd, true),
    SUNSET_ROSE("Sunset Rose", SunsetRoseStart, SunsetRoseStart, SunsetRoseEnd, true),
    OCEAN("Royal Blue", Color(0xFF0B57D0), Color(0xFF0842A0), Color(0xFF0B57D0), false),
    EMERALD("Green", Color(0xFF188038), Color(0xFF0F5C2A), Color(0xFF188038), false),
    SUNSET("Coral", Color(0xFFD94A1F), Color(0xFF9A2F10), Color(0xFFD94A1F), false);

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

private val IndigoVioletLight = lightColorScheme(
    primary = IndigoVioletStart,
    onPrimary = Color.White,
    primaryContainer = IndigoVioletContainerLight,
    onPrimaryContainer = OnIndigoVioletContainerLight,
    secondary = Color(0xFF4F46E5),
    onSecondary = Color.White,
    secondaryContainer = IndigoVioletVariantLight,
    onSecondaryContainer = Color(0xFF1E1B4B),
    tertiary = Color(0xFF10B981),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD1FAE5),
    onTertiaryContainer = Color(0xFF065F46),
    error = HazardRed,
    onError = Color.White,
    errorContainer = HazardContainerLight,
    onErrorContainer = OnHazardContainerLight,
    background = IndigoVioletBgLight,
    onBackground = Color(0xFF13152A),
    surface = Color.White,
    onSurface = Color(0xFF13152A),
    surfaceVariant = IndigoVioletVariantLight,
    onSurfaceVariant = Color(0xFF565B7A),
    outline = IndigoVioletOutlineLight,
    outlineVariant = Color(0xFFE1E4FA)
)

private val IndigoVioletDark = darkColorScheme(
    primary = IndigoVioletPrimaryDark,
    onPrimary = Color(0xFF0F0B3A),
    primaryContainer = IndigoVioletContainerDark,
    onPrimaryContainer = OnIndigoVioletContainerDark,
    secondary = Color(0xFFC4B5FD),
    onSecondary = Color(0xFF1E1B4B),
    secondaryContainer = IndigoVioletVariantDark,
    onSecondaryContainer = Color(0xFFE2E8F0),
    tertiary = Color(0xFF34D399),
    onTertiary = Color(0xFF022C22),
    tertiaryContainer = Color(0xFF064E3B),
    onTertiaryContainer = Color(0xFFD1FAE5),
    error = HazardDark,
    onError = Color(0xFF490005),
    errorContainer = HazardContainerDark,
    onErrorContainer = Color(0xFFFAD2CF),
    background = IndigoVioletBgDark,
    onBackground = Color(0xFFF1F5FF),
    surface = IndigoVioletSurfaceDark,
    onSurface = Color(0xFFF1F5FF),
    surfaceVariant = IndigoVioletVariantDark,
    onSurfaceVariant = Color(0xFF94A0C7),
    outline = IndigoVioletOutlineDark,
    outlineVariant = Color(0xFF1E2647)
)

private val OceanCyanLight = lightColorScheme(
    primary = OceanCyanStart,
    onPrimary = Color.White,
    primaryContainer = OceanCyanContainerLight,
    onPrimaryContainer = OnOceanCyanContainerLight,
    secondary = OceanCyanEnd,
    onSecondary = Color.White,
    secondaryContainer = OceanCyanVariantLight,
    onSecondaryContainer = Color(0xFF0C2A4A),
    tertiary = Color(0xFF10B981),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD1FAE5),
    onTertiaryContainer = Color(0xFF065F46),
    error = HazardRed,
    onError = Color.White,
    errorContainer = HazardContainerLight,
    onErrorContainer = OnHazardContainerLight,
    background = OceanCyanBgLight,
    onBackground = Color(0xFF0D1E30),
    surface = Color.White,
    onSurface = Color(0xFF0D1E30),
    surfaceVariant = OceanCyanVariantLight,
    onSurfaceVariant = Color(0xFF4C647E),
    outline = OceanCyanOutlineLight,
    outlineVariant = Color(0xFFD6E8F9)
)

private val OceanCyanDark = darkColorScheme(
    primary = OceanCyanPrimaryDark,
    onPrimary = Color(0xFF032138),
    primaryContainer = OceanCyanContainerDark,
    onPrimaryContainer = OnOceanCyanContainerDark,
    secondary = Color(0xFF93C5FD),
    onSecondary = Color(0xFF0B2545),
    secondaryContainer = OceanCyanVariantDark,
    onSecondaryContainer = Color(0xFFE0F2FE),
    tertiary = Color(0xFF34D399),
    onTertiary = Color(0xFF022C22),
    tertiaryContainer = Color(0xFF064E3B),
    onTertiaryContainer = Color(0xFFD1FAE5),
    error = HazardDark,
    onError = Color(0xFF490005),
    errorContainer = HazardContainerDark,
    onErrorContainer = Color(0xFFFAD2CF),
    background = OceanCyanBgDark,
    onBackground = Color(0xFFECF6FF),
    surface = OceanCyanSurfaceDark,
    onSurface = Color(0xFFECF6FF),
    surfaceVariant = OceanCyanVariantDark,
    onSurfaceVariant = Color(0xFF8FAAC7),
    outline = OceanCyanOutlineDark,
    outlineVariant = Color(0xFF1B2E4A)
)

private val EmeraldMintLight = lightColorScheme(
    primary = EmeraldMintStart,
    onPrimary = Color.White,
    primaryContainer = EmeraldMintContainerLight,
    onPrimaryContainer = OnEmeraldMintContainerLight,
    secondary = EmeraldMintEnd,
    onSecondary = Color.White,
    secondaryContainer = EmeraldMintVariantLight,
    onSecondaryContainer = Color(0xFF064E3B),
    tertiary = Color(0xFF2563EB),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFDBEAFE),
    onTertiaryContainer = Color(0xFF1E3A8A),
    error = HazardRed,
    onError = Color.White,
    errorContainer = HazardContainerLight,
    onErrorContainer = OnHazardContainerLight,
    background = EmeraldMintBgLight,
    onBackground = Color(0xFF0B241D),
    surface = Color.White,
    onSurface = Color(0xFF0B241D),
    surfaceVariant = EmeraldMintVariantLight,
    onSurfaceVariant = Color(0xFF45665B),
    outline = EmeraldMintOutlineLight,
    outlineVariant = Color(0xFFD0EBE1)
)

private val EmeraldMintDark = darkColorScheme(
    primary = EmeraldMintPrimaryDark,
    onPrimary = Color(0xFF022C22),
    primaryContainer = EmeraldMintContainerDark,
    onPrimaryContainer = OnEmeraldMintContainerDark,
    secondary = Color(0xFF5EEAD4),
    onSecondary = Color(0xFF042F2E),
    secondaryContainer = EmeraldMintVariantDark,
    onSecondaryContainer = Color(0xFFD1FAE5),
    tertiary = Color(0xFF60A5FA),
    onTertiary = Color(0xFF082F49),
    tertiaryContainer = Color(0xFF1E3A5F),
    onTertiaryContainer = Color(0xFFDBEAFE),
    error = HazardDark,
    onError = Color(0xFF490005),
    errorContainer = HazardContainerDark,
    onErrorContainer = Color(0xFFFAD2CF),
    background = EmeraldMintBgDark,
    onBackground = Color(0xFFECFDF5),
    surface = EmeraldMintSurfaceDark,
    onSurface = Color(0xFFECFDF5),
    surfaceVariant = EmeraldMintVariantDark,
    onSurfaceVariant = Color(0xFF8FB8AB),
    outline = EmeraldMintOutlineDark,
    outlineVariant = Color(0xFF1A3830)
)

private val SunsetRoseLight = lightColorScheme(
    primary = SunsetRoseEnd,
    onPrimary = Color.White,
    primaryContainer = SunsetRoseContainerLight,
    onPrimaryContainer = OnSunsetRoseContainerLight,
    secondary = SunsetRoseStart,
    onSecondary = Color.White,
    secondaryContainer = SunsetRoseVariantLight,
    onSecondaryContainer = Color(0xFF6C1A35),
    tertiary = Color(0xFF10B981),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD1FAE5),
    onTertiaryContainer = Color(0xFF065F46),
    error = HazardRed,
    onError = Color.White,
    errorContainer = HazardContainerLight,
    onErrorContainer = OnHazardContainerLight,
    background = SunsetRoseBgLight,
    onBackground = Color(0xFF2B1320),
    surface = Color.White,
    onSurface = Color(0xFF2B1320),
    surfaceVariant = SunsetRoseVariantLight,
    onSurfaceVariant = Color(0xFF704E5D),
    outline = SunsetRoseOutlineLight,
    outlineVariant = Color(0xFFF6D9E3)
)

private val SunsetRoseDark = darkColorScheme(
    primary = SunsetRosePrimaryDark,
    onPrimary = Color(0xFF3E0A26),
    primaryContainer = SunsetRoseContainerDark,
    onPrimaryContainer = OnSunsetRoseContainerDark,
    secondary = Color(0xFFFB923C),
    onSecondary = Color(0xFF3B1500),
    secondaryContainer = SunsetRoseVariantDark,
    onSecondaryContainer = Color(0xFFFCE7F3),
    tertiary = Color(0xFF34D399),
    onTertiary = Color(0xFF022C22),
    tertiaryContainer = Color(0xFF064E3B),
    onTertiaryContainer = Color(0xFFD1FAE5),
    error = HazardDark,
    onError = Color(0xFF490005),
    errorContainer = HazardContainerDark,
    onErrorContainer = Color(0xFFFAD2CF),
    background = SunsetRoseBgDark,
    onBackground = Color(0xFFFFF1F6),
    surface = SunsetRoseSurfaceDark,
    onSurface = Color(0xFFFFF1F6),
    surfaceVariant = SunsetRoseVariantDark,
    onSurfaceVariant = Color(0xFFC29AB0),
    outline = SunsetRoseOutlineDark,
    outlineVariant = Color(0xFF3D213A)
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
    fontFamily: AppFontFamily = AppFontFamily.PLUS_JAKARTA,
    fontScale: Float = DEFAULT_FONT_SCALE,
    iconScale: Float = DEFAULT_ICON_SCALE,
    iconStyle: AppIconStyle = AppIconStyle.APPLE,
    emojiStyle: AppEmojiStyle = AppEmojiStyle.APPLE,
    content: @Composable () -> Unit
) {
    val scheme = when (palette) {
        AppThemePalette.GOOGLE -> if (darkTheme) GoogleDark else GoogleLight
        AppThemePalette.INDIGO_VIOLET -> if (darkTheme) IndigoVioletDark else IndigoVioletLight
        AppThemePalette.OCEAN_CYAN -> if (darkTheme) OceanCyanDark else OceanCyanLight
        AppThemePalette.EMERALD_MINT -> if (darkTheme) EmeraldMintDark else EmeraldMintLight
        AppThemePalette.SUNSET_ROSE -> if (darkTheme) SunsetRoseDark else SunsetRoseLight
        AppThemePalette.OCEAN -> if (darkTheme) OceanDark else OceanLight
        AppThemePalette.EMERALD -> if (darkTheme) EmeraldDarkScheme else EmeraldLight
        AppThemePalette.SUNSET -> if (darkTheme) SunsetDark else SunsetLight
    }
    val typography = buildAppTypography(fontFamily = fontFamily, fontScale = fontScale)
    CompositionLocalProvider(
        LocalIconScale provides iconScale.coerceIn(MIN_ICON_SCALE, MAX_ICON_SCALE),
        LocalIconStyle provides iconStyle,
        LocalEmojiStyle provides emojiStyle,
        LocalAppPalette provides palette
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = typography,
            shapes = AppShapes,
            content = content
        )
    }
}
