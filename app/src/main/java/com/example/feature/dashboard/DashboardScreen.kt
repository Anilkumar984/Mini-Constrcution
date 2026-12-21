package com.example.feature.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.MoneyOff
import androidx.compose.material.icons.outlined.PendingActions
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.common.MoneyUtils
import com.example.core.common.TimezoneUtils
import com.example.core.domain.BillingEngine
import com.example.core.domain.RentalSession
import com.example.core.domain.Toy
import com.example.core.domain.ToyStatus
import com.example.ui.MainUiState
import com.example.ui.components.ConnectionBadge
import com.example.ui.components.KpiTile
import com.example.ui.components.PaymentQrDialog
import com.example.ui.components.SectionHeader
import com.example.ui.components.ToyCategoryIconBadge
import com.example.ui.components.ToyStatusChip
import com.example.ui.theme.MonoFontFamily

@Composable
fun DashboardScreen(
    state: MainUiState,
    onRefresh: () -> Unit,
    onStartSession: (Toy?) -> Unit,
    onOpenSession: (String) -> Unit,
    onOpenToys: () -> Unit,
    onRetryDrafts: () -> Unit,
    onExtendSession: (String, Int) -> Unit = { _, _ -> },
    onOpenPaymentQrSettings: () -> Unit = {}
) {
    val dash = state.dashboard
    var showQrDialog by remember { mutableStateOf(false) }
    val activeSessionsByToy = state.sessions
        .filter { it.status.isLive }
        .associateBy { it.toyId }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.activeGroup?.name ?: stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${state.myRole.name} • IST",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        ConnectionBadge(state.connectionStatus)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { showQrDialog = true },
                        modifier = Modifier.testTag("dashboard_quick_qr_button")
                    ) {
                        Icon(
                            Icons.Outlined.QrCode2,
                            contentDescription = "Show Payment QR",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier.testTag("dashboard_refresh_button")
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = stringResource(R.string.cd_refresh))
                    }
                }
            }
        }

        // Offline Drafts Banner
        if (state.drafts.isNotEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.CloudUpload, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = "${state.drafts.size} unsent draft(s) waiting to sync",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        if (state.isOnline) {
                            TextButton(onClick = onRetryDrafts) { Text("Sync") }
                        }
                    }
                }
            }
        }

        // Hero Collection Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(state.themePalette.heroStart, state.themePalette.heroAccent)
                        )
                    )
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column {
                            Text(
                                text = "TODAY'S NET COLLECTION",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.85f),
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = MoneyUtils.formatInr(dash.netCollection),
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontFamily = MonoFontFamily,
                                    fontSize = 34.sp
                                ),
                                color = Color.White
                            )
                        }
                        Surface(
                            color = Color.White.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "${dash.activeSessions}",
                                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily),
                                    color = Color.White
                                )
                                Text(
                                    text = "LIVE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.88f)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HeroMiniMetric("Collected", MoneyUtils.formatInr(dash.todayCollected), Modifier.weight(1f))
                        HeroMiniMetric("Expenses", MoneyUtils.formatInr(dash.todayExpenses), Modifier.weight(1f))
                        HeroMiniMetric("Pending", MoneyUtils.formatInr(dash.pendingPayments), Modifier.weight(1f))
                    }

                    if (state.myRole.canOperateSessions) {
                        Button(
                            onClick = { onStartSession(null) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = state.themePalette.heroStart
                            ),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("dashboard_start_session_button")
                        ) {
                            Icon(Icons.Outlined.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Start Session", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // Central Short Timer Board for ALL Toys
        if (state.toys.isNotEmpty()) {
            item {
                CentralTimerBoard(
                    toys = state.toys,
                    activeSessionsByToy = activeSessionsByToy,
                    state = state,
                    onToyTap = { toy, liveSession ->
                        when {
                            liveSession != null -> onOpenSession(liveSession.id)
                            toy.status == ToyStatus.AVAILABLE && state.myRole.canOperateSessions -> onStartSession(toy)
                            else -> onOpenToys()
                        }
                    },
                    onExtendSession = onExtendSession
                )
            }
        }

        // KPI Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiTile(
                        title = "Available",
                        value = "${dash.availableToys}",
                        icon = Icons.Outlined.CheckCircle,
                        accent = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.weight(1f)
                    )
                    KpiTile(
                        title = "Occupied",
                        value = "${dash.occupiedToys}",
                        icon = Icons.Outlined.Timer,
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    KpiTile(
                        title = "Service",
                        value = "${dash.maintenanceToys}",
                        icon = Icons.Outlined.Build,
                        accent = MaterialTheme.colorScheme.error,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiTile(
                        title = "Done Today",
                        value = "${dash.completedSessionsToday}",
                        icon = Icons.Outlined.DirectionsCar,
                        accent = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f)
                    )
                    KpiTile(
                        title = "Refunds",
                        value = MoneyUtils.formatInr(dash.todayRefunds),
                        icon = Icons.Outlined.MoneyOff,
                        accent = MaterialTheme.colorScheme.error,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Toy Fleet Live Status
        item {
            SectionHeader(
                title = "Live Fleet Status",
                subtitle = "${state.toys.size} toys in this group",
                trailing = {
                    TextButton(onClick = onOpenToys) { Text("Manage") }
                }
            )
        }

        if (state.toys.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Outlined.DirectionsCar,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(36.dp)
                        )
                        Text("No toys added yet", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Add your RC excavators, dumpers, and cranes in the Toys tab to start renting.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (state.myRole.canManageToys) {
                            Button(onClick = onOpenToys) { Text("Go to Toys") }
                        }
                    }
                }
            }
        } else {
            items(state.toys, key = { it.id }) { toy ->
                val liveSession = activeSessionsByToy[toy.id]
                ToyLiveStatusCard(
                    toy = toy,
                    liveSession = liveSession,
                    state = state,
                    onClick = {
                        when {
                            liveSession != null -> onOpenSession(liveSession.id)
                            toy.status == ToyStatus.AVAILABLE && state.myRole.canOperateSessions -> onStartSession(toy)
                            else -> onOpenToys()
                        }
                    }
                )
            }
        }
    }

    if (showQrDialog) {
        PaymentQrDialog(
            settings = state.settings,
            groupName = state.activeGroup?.name.orEmpty(),
            title = "Scan & Pay (UPI QR)",
            canManageQr = state.myRole.canManageTeam,
            onManageQr = {
                showQrDialog = false
                onOpenPaymentQrSettings()
            },
            onDismiss = { showQrDialog = false }
        )
    }
}

@Composable
private fun HeroMiniMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = Color.White.copy(alpha = 0.08f),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.72f)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ToyLiveStatusCard(
    toy: Toy,
    liveSession: RentalSession?,
    state: MainUiState,
    onClick: () -> Unit
) {
    val liveBilling = liveSession?.let {
        BillingEngine.calculateForSession(it, state.nowInstant)
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("toy_status_card_${toy.toyCode}"),
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(
            width = if (liveSession != null) 1.5.dp else 1.dp,
            color = if (liveSession != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ToyCategoryIconBadge(
                        category = toy.category,
                        containerSize = 44.dp,
                        iconSize = 30.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${toy.name} (${toy.toyCode})",
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${toy.category} • ${MoneyUtils.formatInr(toy.rentalRate)} / ${toy.pricingMethod.label}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                ToyStatusChip(toy.status)
            }

            if (liveSession != null && liveBilling != null) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = liveSession.customerName,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Started by ${liveSession.resolvedOperatorName(state.members)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = TimezoneUtils.formatElapsed(liveBilling.elapsedSeconds),
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = if (liveSession.status.name == "PAUSED") "PAUSED" else "ELAPSED",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = MoneyUtils.formatInr(liveBilling.total),
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "EST. BILL",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
