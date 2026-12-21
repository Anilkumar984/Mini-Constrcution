package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColor
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MoreTime
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.common.TimezoneUtils
import com.example.core.domain.BillingEngine
import com.example.core.domain.SessionStatus
import com.example.ui.MainUiState
import com.example.ui.theme.MonoFontFamily

/**
 * Prominent pulsing Red Alert banner shown whenever one or more toys hit Time-Up
 * (or during a Settings alarm test). Offers 1-tap Stop Alarm, Pause, Stop & Settle, and Extend.
 */
@Composable
fun TimeUpAlarmBanner(
    state: MainUiState,
    onStopAlarm: (String?) -> Unit,
    onExtend: (String, Int) -> Unit,
    onPause: (String) -> Unit,
    onOpenAndStop: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val ringingSessions = state.sessions.filter {
        it.id in state.ringingSessionIds && it.status == SessionStatus.ACTIVE
    }
    val visible = ringingSessions.isNotEmpty() || state.isTestAlarmPlaying
    val flashEnabled = state.alarmPrefs.redAlertFlash

    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(),
        exit = shrinkVertically(),
        modifier = modifier
    ) {
        val pulse = rememberInfiniteTransition(label = "red_alert_pulse")
        val animatedBg by pulse.animateColor(
            initialValue = Color(0xFF4A0E0E),
            targetValue = Color(0xFFC5221F),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 520, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "alert_bg"
        )
        val animatedBorder by pulse.animateColor(
            initialValue = Color(0xFFF28B82),
            targetValue = Color(0xFFFFE5E3),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 520, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "alert_border"
        )
        val bellScale by pulse.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.18f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 360, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "bell_scale"
        )

        val alertRed = Color(0xFFB3261E)
        val alertBg = if (flashEnabled) animatedBg else Color(0xFF8C1D18)
        val borderColor = if (flashEnabled) animatedBorder else Color(0xFFF28B82)
        val iconScale = if (flashEnabled) bellScale else 1f
        val primarySession = ringingSessions.firstOrNull()

        Surface(
            color = alertBg,
            contentColor = Color.White,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(2.dp, borderColor),
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .testTag("time_up_alarm_banner")
        ) {
            if (primarySession == null) {
                val volLabel = if (state.alarmPrefs.maxVolumeBoost) "MAX BOOST" else "${state.alarmPrefs.volumePercent}%"
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.Outlined.NotificationsActive,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(26.dp).scale(iconScale)
                        )
                        Column {
                            Text(
                                text = "RED ALERT • SOUND TEST",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFFFFE5E3)
                            )
                            Text(
                                text = "${state.alarmPrefs.tone.label} • $volLabel",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Button(
                        onClick = { onStopAlarm(null) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = alertRed
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("stop_test_alarm_banner_button")
                    ) {
                        Icon(Icons.Outlined.NotificationsOff, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Stop Alarm", fontWeight = FontWeight.ExtraBold)
                    }
                }
            } else {
                val elapsed = BillingEngine.elapsedSeconds(primarySession, state.nowInstant)
                val plannedSec = (primarySession.plannedMinutes ?: 0) * 60L
                val overSec = (elapsed - plannedSec).coerceAtLeast(0L)
                val extraCount = (ringingSessions.size - 1).coerceAtLeast(0)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Outlined.NotificationsActive,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(26.dp).scale(iconScale)
                            )
                            Column {
                                Surface(
                                    color = Color.White,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = if (extraCount > 0) "TOY TIME UP! (+$extraCount more)" else "TOY TIME UP!",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = alertRed,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "${primarySession.snapToyName} • ${primarySession.customerName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Surface(
                            color = Color(0xFF4A0E0E),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, Color(0xFFFFE5E3))
                        ) {
                            Text(
                                text = "+${TimezoneUtils.formatElapsed(overSec)}",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onStopAlarm(if (extraCount > 0) null else primarySession.id) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = alertRed
                            ),
                            modifier = Modifier
                                .weight(1.15f)
                                .height(48.dp)
                                .testTag("banner_stop_alarm_button")
                        ) {
                            Icon(Icons.Outlined.NotificationsOff, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (extraCount > 0) "Stop All" else "Stop Alarm", maxLines = 1, fontWeight = FontWeight.ExtraBold)
                        }
                        if (state.myRole.canOperateSessions) {
                            OutlinedButton(
                                onClick = { onPause(primarySession.id) },
                                border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.85f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                modifier = Modifier
                                    .weight(0.9f)
                                    .height(48.dp)
                                    .testTag("banner_pause_session_button")
                            ) {
                                Icon(Icons.Outlined.Pause, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Pause", maxLines = 1, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = {
                                    onStopAlarm(primarySession.id)
                                    onOpenAndStop(primarySession.id)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF4A0E0E),
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .weight(0.95f)
                                    .height(48.dp)
                                    .testTag("banner_stop_session_button")
                            ) {
                                Icon(Icons.Outlined.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Stop", maxLines = 1, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }

                    if (state.myRole.canOperateSessions) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Outlined.MoreTime,
                                contentDescription = null,
                                tint = Color(0xFFFFE5E3),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Extend:",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFFFFE5E3),
                                fontWeight = FontWeight.Bold
                            )
                            listOf(5, 10, 15, 30).forEach { mins ->
                                OutlinedButton(
                                    onClick = { onExtend(primarySession.id, mins) },
                                    border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.8f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("banner_extend_${mins}_button")
                                ) {
                                    Text("+${mins}m", fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
