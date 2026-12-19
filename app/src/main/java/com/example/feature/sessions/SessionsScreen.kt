package com.example.feature.sessions

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.common.MoneyUtils
import com.example.core.common.TimezoneUtils
import com.example.core.domain.BillingEngine
import com.example.core.domain.SessionStatus
import com.example.ui.MainUiState
import com.example.ui.components.SectionHeader
import com.example.ui.components.SessionStatusChip
import com.example.ui.theme.MonoFontFamily

@Composable
fun SessionsScreen(
    state: MainUiState,
    onStartSession: () -> Unit,
    onOpenSession: (String) -> Unit,
    onPause: (String) -> Unit,
    onResume: (String) -> Unit
) {
    var tab by remember { mutableIntStateOf(0) } // 0=Live, 1=Pending Pay, 2=Completed
    val filtered = remember(state.sessions, tab) {
        when (tab) {
            0 -> state.sessions.filter { it.status.isLive }
            1 -> state.sessions.filter { it.status == SessionStatus.COMPLETED && it.balanceAmount > 0.009 }
            else -> state.sessions.filter { it.status == SessionStatus.COMPLETED || it.status == SessionStatus.CANCELLED }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Sessions",
                subtitle = "Server-synced timers & billing",
                trailing = {
                    if (state.myRole.canOperateSessions) {
                        Button(
                            onClick = onStartSession,
                            modifier = Modifier.testTag("sessions_new_button")
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Start")
                        }
                    }
                }
            )
        }

        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val liveCount = state.sessions.count { it.status.isLive }
                val pendingCount = state.sessions.count { it.status == SessionStatus.COMPLETED && it.balanceAmount > 0.009 }
                FilterChip(selected = tab == 0, onClick = { tab = 0 }, label = { Text("Live ($liveCount)") })
                FilterChip(selected = tab == 1, onClick = { tab = 1 }, label = { Text("Pending Pay ($pendingCount)") })
                FilterChip(selected = tab == 2, onClick = { tab = 2 }, label = { Text("All Completed") })
            }
        }

        if (filtered.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Outlined.Timer,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = when (tab) {
                                0 -> "No live sessions running"
                                1 -> "All bills are settled!"
                                else -> "No completed sessions yet"
                            },
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { session ->
                val calc = BillingEngine.calculateForSession(session, state.nowInstant)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenSession(session.id) }
                        .testTag("session_card_${session.id}"),
                    color = MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(
                        width = if (session.status.isLive) 1.5.dp else 1.dp,
                        color = if (session.status.isLive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(session.snapToyName, style = MaterialTheme.typography.titleLarge)
                                Text(
                                    text = "${session.customerName} • ${TimezoneUtils.formatTimeOnly(session.startedAt)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Started by ${session.resolvedOperatorName(state.members)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            SessionStatusChip(session.status)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Elapsed", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = TimezoneUtils.formatElapsed(calc.elapsedSeconds),
                                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(if (session.status.isLive) "Est. Bill" else "Total", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = MoneyUtils.formatInr(if (session.status.isLive) calc.total else MoneyUtils.bd(session.totalAmount)),
                                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Due", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                val due = if (session.status.isLive) calc.balance else MoneyUtils.bd(session.balanceAmount)
                                Text(
                                    text = MoneyUtils.formatInr(due),
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                                    color = if (due.toDouble() > 0.0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary
                                )
                            }
                        }

                        if (session.status.isLive && state.myRole.canOperateSessions) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (session.status == SessionStatus.ACTIVE) {
                                    OutlinedButton(
                                        onClick = { onPause(session.id) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Outlined.Pause, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Pause")
                                    }
                                } else {
                                    Button(
                                        onClick = { onResume(session.id) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Resume")
                                    }
                                }
                                Button(
                                    onClick = { onOpenSession(session.id) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Outlined.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Manage / Stop")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
