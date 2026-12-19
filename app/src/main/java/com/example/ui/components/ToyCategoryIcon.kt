package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R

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
    iconSize: Dp = 26.dp,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
) {
    Box(
        modifier = modifier
            .size(containerSize)
            .clip(RoundedCornerShape(12.dp))
            .background(containerColor),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = toyCategoryDrawableRes(category)),
            contentDescription = category,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(iconSize)
                .padding(1.dp)
        )
    }
}
