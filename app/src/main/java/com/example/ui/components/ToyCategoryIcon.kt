package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.AppEmojiStyle
import com.example.ui.theme.AppIconStyle
import com.example.ui.theme.LocalAppPalette
import com.example.ui.theme.LocalEmojiStyle
import com.example.ui.theme.LocalIconScale
import com.example.ui.theme.LocalIconStyle

fun toyCategoryDrawableRes(category: String): Int {
    val norm = category.lowercase().trim()
    return when {
        norm.contains("excavat") -> R.drawable.ic_excavator
        norm.contains("dump") || norm.contains("tipper") -> R.drawable.ic_dumper
        norm.contains("crane") -> R.drawable.ic_crane
        norm.contains("bull") || norm.contains("dozer") -> R.drawable.ic_bulldozer
        norm.contains("load") || norm.contains("jcb") -> R.drawable.ic_excavator
        norm.contains("truck") -> R.drawable.ic_dumper
        else -> R.drawable.ic_excavator
    }
}

@Composable
fun ToyCategoryIconBadge(
    category: String,
    modifier: Modifier = Modifier,
    containerSize: Dp = 40.dp,
    iconSize: Dp = 30.dp,
    containerColor: Color = MaterialTheme.colorScheme.surface
) {
    val iconScale = LocalIconScale.current
    val iconStyle = LocalIconStyle.current
    val palette = LocalAppPalette.current
    val scaledContainer = (containerSize.value * iconScale).dp
    val scaledIcon = (iconSize.value * iconScale).dp

    val shape = when (iconStyle) {
        AppIconStyle.APPLE -> RoundedCornerShape((13f * iconScale).coerceIn(9f, 20f).dp)
        AppIconStyle.GOOGLE -> CircleShape
        AppIconStyle.GLOW -> RoundedCornerShape((12f * iconScale).coerceIn(8f, 18f).dp)
        AppIconStyle.CLASSIC -> RoundedCornerShape((10f * iconScale).coerceIn(7f, 16f).dp)
    }

    val bgBrush = when (iconStyle) {
        AppIconStyle.APPLE -> Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.96f),
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
            )
        )
        AppIconStyle.GOOGLE -> Brush.linearGradient(
            colors = listOf(
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f),
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
            )
        )
        AppIconStyle.GLOW -> Brush.linearGradient(
            colors = listOf(
                palette.heroStart.copy(alpha = 0.24f),
                palette.heroAccent.copy(alpha = 0.16f)
            )
        )
        AppIconStyle.CLASSIC -> Brush.verticalGradient(
            colors = listOf(
                containerColor.copy(alpha = 0.96f),
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f)
            )
        )
    }

    val borderBrush = when (iconStyle) {
        AppIconStyle.GLOW -> Brush.linearGradient(
            colors = listOf(palette.heroStart, palette.heroAccent)
        )
        AppIconStyle.APPLE -> Brush.verticalGradient(
            colors = listOf(Color.White.copy(alpha = 0.75f), MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
        )
        AppIconStyle.GOOGLE -> Brush.linearGradient(
            colors = listOf(
                MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
            )
        )
        AppIconStyle.CLASSIC -> Brush.linearGradient(
            colors = listOf(
                MaterialTheme.colorScheme.outlineVariant,
                MaterialTheme.colorScheme.outlineVariant
            )
        )
    }

    val shadowElevation = when (iconStyle) {
        AppIconStyle.APPLE -> 3.dp
        AppIconStyle.GLOW -> 6.dp
        else -> 0.dp
    }

    val borderWidth = if (iconStyle == AppIconStyle.GLOW) 1.5.dp else 1.dp

    Box(
        modifier = modifier
            .then(
                if (shadowElevation > 0.dp) {
                    Modifier.shadow(
                        elevation = shadowElevation,
                        shape = shape,
                        ambientColor = if (iconStyle == AppIconStyle.GLOW) palette.heroAccent else Color.Black,
                        spotColor = if (iconStyle == AppIconStyle.GLOW) palette.heroStart else Color.Black
                    )
                } else Modifier
            )
            .size(scaledContainer)
            .clip(shape)
            .background(bgBrush)
            .border(width = borderWidth, brush = borderBrush, shape = shape),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = toyCategoryDrawableRes(category)),
            contentDescription = category,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(scaledIcon)
                .padding(1.dp)
        )
    }
}

@Composable
fun EmojiAccentBadge(
    emoji: String,
    modifier: Modifier = Modifier,
    size: Dp = 32.dp
) {
    val iconScale = LocalIconScale.current
    val emojiStyle = LocalEmojiStyle.current
    val palette = LocalAppPalette.current
    val boxDp = (size.value * iconScale).dp
    val fontSp = (size.value * 0.56f * iconScale).sp

    val shape = when (emojiStyle) {
        AppEmojiStyle.APPLE -> RoundedCornerShape((10f * iconScale).dp)
        AppEmojiStyle.GOOGLE -> CircleShape
        AppEmojiStyle.MINIMAL -> RoundedCornerShape((8f * iconScale).dp)
    }

    val bg = when (emojiStyle) {
        AppEmojiStyle.APPLE -> Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.24f), MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
        )
        AppEmojiStyle.GOOGLE -> Brush.linearGradient(
            listOf(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f), MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f))
        )
        AppEmojiStyle.MINIMAL -> Brush.linearGradient(
            listOf(palette.heroStart.copy(alpha = 0.14f), palette.heroAccent.copy(alpha = 0.10f))
        )
    }

    val borderColor = when (emojiStyle) {
        AppEmojiStyle.APPLE -> Color.White.copy(alpha = 0.35f)
        AppEmojiStyle.GOOGLE -> Color.Transparent
        AppEmojiStyle.MINIMAL -> palette.heroStart.copy(alpha = 0.45f)
    }

    Box(
        modifier = modifier
            .size(boxDp)
            .clip(shape)
            .background(bg)
            .border(1.dp, borderColor, shape),
        contentAlignment = Alignment.Center
    ) {
        Text(text = emoji, fontSize = fontSp)
    }
}
