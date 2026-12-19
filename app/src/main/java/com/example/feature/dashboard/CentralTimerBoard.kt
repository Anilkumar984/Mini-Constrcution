package com.example.feature.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MoreTime
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.common.MoneyUtils
import com.example.core.common.TimezoneUtils
import com.example.core.domain.BillingEngine
import com.example.core.domain.RentalSession
import com.example.core.domain.SessionStatus
import com.example.core.domain.Toy
import com.example.core.domain.ToyStatus
import com.example.ui.MainUiState
import com.example.ui.components.ToyCategoryIconBadge
import com.example.ui.theme.MonoFontFamily
import java.time.Instant

@Composable
fun CentralTimerBoard(
    toys: List<Toy>,
    activeSessionsByToy: Map<String, RentalSession>,
    state: MainUiState,
    onToyTap: (Toy, RentalSession?) -> Unit,
    onExtendSession: ((sessionId: String, extraMins: Int) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val runningCount = activeSessionsByToy.size
    val timeUpCount = activeSessionsByToy.values.count { session ->
        val planned = session.plannedMinutes ?: 0
        val elapsed = BillingEngine.elapsedSeconds(session, state.nowInstant)
        session.status == SessionStatus.ACTIVE && planned > 0 && elapsed >= planned * 60L
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("central_timer_board")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Timer,
                        contentDescription = null,
                        tint = if (timeUpCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Live Timer Board",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (timeUpCount > 0) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(50.dp)
                        ) {
                            Text(
                                text = "⏰ $timeUpCount TIME UP",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Surface(
                        color = if (runningCount > 0) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(50.dp)
                    ) {
                        Text(
                            text = "$runningCount / ${toys.size} Active",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (runningCount > 0) MaterialTheme.colorScheme.onPrimaryContainer
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val columns = if (maxWidth >= 520.dp) 3 else 2
                val rows = toys.chunked(columns)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rows.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { toy ->
                                val liveSession = activeSessionsByToy[toy.id]
                                ShortToyTimerTile(
                                    toy = toy,
                                    liveSession = liveSession,
                                    startedByName = liveSession?.resolvedOperatorName(state.members),
                                    now = state.nowInstant,
                                    onClick = { onToyTap(toy, liveSession) },
                                    onExtend = if (liveSession != null && onExtendSession != null) {
                                        { mins -> onExtendSession(liveSession.id, mins) }
                                    } else null,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(columns - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

fun getToyCategoryDrawable(category: String): Int {
    val norm = category.lowercase().trim()
    return when {
        norm.contains("excavat") -> R.drawable.ic_excavator
        norm.contains("dump") -> R.drawable.ic_dumper
        norm.contains("crane") -> R.drawable.ic_crane
        norm.contains("bull") || norm.contains("dozer") -> R.drawable.ic_bulldozer
        else -> R.drawable.ic_excavator
    }
}

@Composable
private fun ShortToyTimerTile(
    toy: Toy,
    liveSession: RentalSession?,
    startedByName: String?,
    now: Instant,
    onClick: () -> Unit,
    onExtend: ((Int) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val billing = liveSession?.let { BillingEngine.calculateForSession(it, now) }
    val isPaused = liveSession?.status == SessionStatus.PAUSED
    val isActive = liveSession != null && !isPaused

    val plannedMins = liveSession?.plannedMinutes
    val isTimeUp = liveSession != null && isActive &&
        plannedMins != null && plannedMins > 0 &&
        (billing?.elapsedSeconds ?: 0L) >= (plannedMins * 60L)

    val bg = when {
        isTimeUp -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f)
        isActive -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
        isPaused -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
        toy.status == ToyStatus.MAINTENANCE -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    }
    val border = when {
        isTimeUp -> MaterialTheme.colorScheme.error
        isActive -> MaterialTheme.colorScheme.primary
        isPaused -> MaterialTheme.colorScheme.secondary
        toy.status == ToyStatus.MAINTENANCE -> MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
        else -> MaterialTheme.colorScheme.outlineVariant
    }
    val dotColor = when {
        isTimeUp -> MaterialTheme.colorScheme.error
        isActive -> MaterialTheme.colorScheme.primary
        isPaused -> MaterialTheme.colorScheme.secondary
        toy.status == ToyStatus.MAINTENANCE -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.tertiary
    }
    val timerText = when {
        billing != null -> TimezoneUtils.formatElapsed(billing.elapsedSeconds)
        toy.status == ToyStatus.MAINTENANCE -> "SERV"
        else -> "READY"
    }
    val subText = when {
        billing != null && liveSession != null ->
            "${MoneyUtils.formatInr(billing.total)} • ${liveSession.customerName.substringBefore(' ')}"
        toy.status == ToyStatus.MAINTENANCE -> "In service"
        else -> "Tap • ${MoneyUtils.formatInr(toy.rentalRate)}"
    }

    Surface(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("short_timer_tile_${toy.toyCode}"),
        color = bg,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(if (isTimeUp || isActive) 1.5.dp else 1.dp, border)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    ToyCategoryIconBadge(
                        category = toy.category,
                        containerSize = 30.dp,
                        iconSize = 22.dp,
                        containerColor = if (isTimeUp) MaterialTheme.colorScheme.error.copy(alpha = 0.14f)
                        else MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = toy.toyCode.ifBlank { toy.name },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = toy.category,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.width(4.dp))
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }

            // Big Timer Display
            Text(
                text = timerText,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = MonoFontFamily,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = when {
                    isTimeUp -> MaterialTheme.colorScheme.error
                    isActive -> MaterialTheme.colorScheme.primary
                    toy.status == ToyStatus.MAINTENANCE -> MaterialTheme.colorScheme.error
                    isPaused -> MaterialTheme.colorScheme.onSecondaryContainer
                    else -> MaterialTheme.colorScheme.tertiary
                },
                maxLines = 1
            )

            // Planned progress or status badge
            if (isTimeUp) {
                Surface(
                    color = MaterialTheme.colorScheme.error,
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = "TIME'S UP! (${plannedMins}m)",
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
            } else if (plannedMins != null && plannedMins > 0) {
                val elapsedMins = (billing?.elapsedSeconds ?: 0L) / 60L
                Text(
                    text = "$elapsedMins of ${plannedMins}m planned",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    text = subText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!startedByName.isNullOrBlank()) {
                Text(
                    text = "By $startedByName",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // 1-Tap Quick Extend buttons on the board when session is active!
            if (isActive && onExtend != null) {
                Spacer(Modifier.height(2.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(5, 10, 15).forEach { extraMins ->
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onExtend(extraMins) },
                            color = if (isTimeUp) MaterialTheme.colorScheme.error.copy(alpha = 0.2f)
                            else MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(
                                0.5.dp,
                                if (isTimeUp) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Text(
                                text = "+${extraMins}m",
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                ),
                                color = if (isTimeUp) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}
