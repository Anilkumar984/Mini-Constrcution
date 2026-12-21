package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

const val DEFAULT_FONT_SCALE = 0.92f
const val MIN_FONT_SCALE = 0.78f
const val MAX_FONT_SCALE = 1.28f

const val DEFAULT_ICON_SCALE = 1.0f
const val MIN_ICON_SCALE = 0.75f
const val MAX_ICON_SCALE = 1.35f

private fun bundledFamily(resId: Int): FontFamily = FontFamily(
    Font(resId, FontWeight.Normal),
    Font(resId, FontWeight.Medium),
    Font(resId, FontWeight.SemiBold),
    Font(resId, FontWeight.Bold)
)

val PlusJakartaFontFamily: FontFamily = bundledFamily(R.font.plus_jakarta_sans)
val InterFontFamily: FontFamily = bundledFamily(R.font.inter)
val OutfitFontFamily: FontFamily = bundledFamily(R.font.outfit)

enum class AppFontFamily(val label: String, val tag: String) {
    PLUS_JAKARTA("Plus Jakarta Sans", "Modern"),
    INTER("Inter", "Crisp"),
    OUTFIT("Outfit", "Geometric"),
    SYSTEM("System Default", "Device");

    fun toFontFamily(): FontFamily = when (this) {
        PLUS_JAKARTA -> PlusJakartaFontFamily
        INTER -> InterFontFamily
        OUTFIT -> OutfitFontFamily
        SYSTEM -> FontFamily.Default
    }

    companion object {
        fun from(raw: String?): AppFontFamily =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PLUS_JAKARTA
    }
}

// Compatibility aliases used across screens
val DisplayFontFamily: FontFamily = PlusJakartaFontFamily
val BodyFontFamily: FontFamily = PlusJakartaFontFamily
val MonoFontFamily: FontFamily = FontFamily.Default

fun buildAppTypography(
    fontFamily: AppFontFamily = AppFontFamily.PLUS_JAKARTA,
    fontScale: Float = DEFAULT_FONT_SCALE
): Typography {
    val fam = fontFamily.toFontFamily()
    val s = fontScale.coerceIn(MIN_FONT_SCALE, MAX_FONT_SCALE)
    fun sz(base: Float) = (base * s).sp
    return Typography(
        displaySmall = TextStyle(
            fontFamily = fam,
            fontWeight = FontWeight.Bold,
            fontSize = sz(30f),
            lineHeight = sz(36f),
            letterSpacing = (-0.5).sp,
            fontFeatureSettings = "tnum"
        ),
        headlineLarge = TextStyle(
            fontFamily = fam,
            fontWeight = FontWeight.Bold,
            fontSize = sz(25f),
            lineHeight = sz(31f),
            letterSpacing = (-0.3).sp,
            fontFeatureSettings = "tnum"
        ),
        headlineMedium = TextStyle(
            fontFamily = fam,
            fontWeight = FontWeight.SemiBold,
            fontSize = sz(20f),
            lineHeight = sz(26f),
            letterSpacing = (-0.2).sp
        ),
        titleLarge = TextStyle(
            fontFamily = fam,
            fontWeight = FontWeight.SemiBold,
            fontSize = sz(17f),
            lineHeight = sz(23f)
        ),
        titleMedium = TextStyle(
            fontFamily = fam,
            fontWeight = FontWeight.SemiBold,
            fontSize = sz(14.5f),
            lineHeight = sz(20f)
        ),
        titleSmall = TextStyle(
            fontFamily = fam,
            fontWeight = FontWeight.SemiBold,
            fontSize = sz(13f),
            lineHeight = sz(18f)
        ),
        bodyLarge = TextStyle(
            fontFamily = fam,
            fontWeight = FontWeight.Normal,
            fontSize = sz(14f),
            lineHeight = sz(20f)
        ),
        bodyMedium = TextStyle(
            fontFamily = fam,
            fontWeight = FontWeight.Normal,
            fontSize = sz(12.5f),
            lineHeight = sz(18f)
        ),
        bodySmall = TextStyle(
            fontFamily = fam,
            fontWeight = FontWeight.Normal,
            fontSize = sz(11.5f),
            lineHeight = sz(16f)
        ),
        labelLarge = TextStyle(
            fontFamily = fam,
            fontWeight = FontWeight.SemiBold,
            fontSize = sz(13f),
            lineHeight = sz(18f)
        ),
        labelMedium = TextStyle(
            fontFamily = fam,
            fontWeight = FontWeight.SemiBold,
            fontSize = sz(11.5f),
            lineHeight = sz(15f)
        ),
        labelSmall = TextStyle(
            fontFamily = fam,
            fontWeight = FontWeight.Medium,
            fontSize = sz(10.5f),
            lineHeight = sz(14f)
        )
    )
}

val AppTypography: Typography = buildAppTypography()
