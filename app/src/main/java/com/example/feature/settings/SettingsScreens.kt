package com.example.feature.settings

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.common.TimezoneUtils
import com.example.core.domain.BusinessGroup
import com.example.core.domain.BusinessSettings
import com.example.core.domain.PricingMethod
import com.example.core.domain.RoundingModeType
import com.example.ui.MainUiState
import com.example.ui.components.EmojiAccentBadge
import com.example.ui.components.ToyCategoryIconBadge
import com.example.ui.theme.AppEmojiStyle
import com.example.ui.theme.AppFontFamily
import com.example.ui.theme.AppIconStyle
import com.example.ui.theme.AppThemePalette
import com.example.ui.theme.LocalAppPalette
import com.example.ui.theme.LocalIconScale
import com.example.ui.theme.LocalIconStyle
import com.example.ui.theme.MAX_FONT_SCALE
import com.example.ui.theme.MAX_ICON_SCALE
import com.example.ui.theme.MIN_FONT_SCALE
import com.example.ui.theme.MIN_ICON_SCALE
import com.example.ui.theme.MonoFontFamily
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    state: MainUiState,
    onOpenExpenses: () -> Unit,
    onOpenTeam: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenBusinessSettings: () -> Unit,
    onOpenAuditLogs: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenPaymentQr: () -> Unit = {},
    onSelectGroup: (BusinessGroup) -> Unit,
    onSetPwaUrl: (String) -> Unit = {},
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    var pwaUrlDraft by remember(state.pwaUrl) { mutableStateOf(state.pwaUrl) }
    val validPwaUrl = state.pwaUrl.trim().takeIf { it.startsWith("https://") || it.startsWith("http://") }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Settings", style = MaterialTheme.typography.headlineMedium)
            Text(
                text = "${state.authSession?.email.orEmpty()} • ${state.myRole.name}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (state.groups.size > 1) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Switch Business Group", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        state.groups.forEach { g ->
                            FilterChip(
                                selected = g.id == state.activeGroup?.id,
                                onClick = { onSelectGroup(g) },
                                label = { Text("${g.name} (${g.myRole.name})") }
                            )
                        }
                    }
                }
            }
        }

        item {
            SettingsTile("Expenses Ledger", "Track batteries, repairs, stall costs & receipts", Icons.Outlined.ReceiptLong, onOpenExpenses)
        }
        item {
            SettingsTile("Team & Invitations", "Roles: OWNER, ADMIN, OPERATOR, VIEWER", Icons.Outlined.Group, onOpenTeam)
        }
        item {
            SettingsTile("Backup & Export", "CSV, 7-sheet Excel (.xlsx), WorkManager schedule", Icons.Outlined.Backup, onOpenBackup)
        }
        if (state.myRole.canEditSettings) {
            item {
                SettingsTile("Business & Billing Rules", "Timezone (Asia/Kolkata), default increments", Icons.Outlined.Tune, onOpenBusinessSettings)
            }
        }
        item {
            SettingsTile("Audit History", "Immutable financial & operational trail", Icons.Outlined.History, onOpenAuditLogs)
        }
        item {
            SettingsTile(
                "Payment QR & Time-Up Alarm",
                if (!state.settings?.paymentQrUrl.isNullOrBlank()) "QR active • ${state.settings?.paymentUpiId?.ifBlank { "Tap to view or change" } ?: "Tap to view"}"
                else "Upload UPI QR code & test 2.8s alarm",
                Icons.Outlined.QrCode2,
                onOpenPaymentQr
            )
        }
        item {
            SettingsTile(
                "Appearance & Themes",
                "${state.themePalette.label} • ${state.iconStyle.label} • ${state.fontFamily.label}",
                Icons.Outlined.Palette,
                onOpenAppearance
            )
        }

        // Companion PWA & Multi-Device Access Guide Card
        item {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Outlined.Share,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "iPhone / Web PWA & Same Database",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }

                    Text(
                        text = "Android uses this installed APK, while iPhone / iPad / laptops can run the full-parity Web PWA from the project's web_pwa folder (exact same screens, themes, and Supabase database).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )

                    OutlinedTextField(
                        value = pwaUrlDraft,
                        onValueChange = { pwaUrlDraft = it },
                        label = { Text("Hosted PWA URL (Netlify / Pages)") },
                        placeholder = { Text("https://your-zone.netlify.app") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onSetPwaUrl(pwaUrlDraft) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Save Link")
                        }
                        if (validPwaUrl != null) {
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(validPwaUrl)))
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Open Web")
                            }
                            OutlinedButton(
                                onClick = {
                                    val share = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, "Mini Construction Zone Web App (PWA): $validPwaUrl")
                                    }
                                    context.startActivity(Intent.createChooser(share, "Share Web PWA Link"))
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Share")
                            }
                        }
                    }

                    Text(
                        text = "On iPhone Safari: Open your hosted PWA URL → Share → Add to Home Screen to launch it just like an app.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    )
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Icon(Icons.Outlined.Logout, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.action_sign_out))
            }
        }
    }
}

@Composable
private fun SettingsTile(title: String, subtitle: String, icon: ImageVector, onClick: () -> Unit) {
    val iconScale = LocalIconScale.current
    val iconStyle = LocalIconStyle.current
    val palette = LocalAppPalette.current
    val boxDp = (38f * iconScale).dp
    val icDp = (20f * iconScale).dp
    val iconShape = when (iconStyle) {
        AppIconStyle.APPLE -> RoundedCornerShape(12.dp)
        AppIconStyle.GOOGLE -> androidx.compose.foundation.shape.CircleShape
        AppIconStyle.GLOW -> RoundedCornerShape(11.dp)
        AppIconStyle.CLASSIC -> RoundedCornerShape(10.dp)
    }
    val boxBg = when (iconStyle) {
        AppIconStyle.GLOW -> Brush.linearGradient(
            listOf(palette.heroStart.copy(alpha = 0.24f), palette.heroAccent.copy(alpha = 0.16f))
        )
        AppIconStyle.APPLE -> Brush.verticalGradient(
            listOf(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.95f), MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
        )
        else -> Brush.linearGradient(
            listOf(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f), MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f))
        )
    }
    val boxBorder = when (iconStyle) {
        AppIconStyle.GLOW -> Brush.linearGradient(listOf(palette.heroStart, palette.heroAccent))
        AppIconStyle.APPLE -> Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.5f), MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)))
        else -> Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
    }
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(boxDp)
                    .clip(iconShape)
                    .background(boxBg)
                    .border(if (iconStyle == AppIconStyle.GLOW) 1.4.dp else 1.dp, boxBorder, iconShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = if (iconStyle == AppIconStyle.GLOW) palette.heroAccent else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(icDp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(
                Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size((20f * iconScale).dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BusinessSettingsScreen(
    settings: BusinessSettings?,
    onBack: () -> Unit,
    onSave: (BusinessSettings) -> Unit
) {
    BackHandler(onBack = onBack)
    val base = settings ?: BusinessSettings(id = "", groupId = "", businessName = "Mini Construction Zone")
    var name by remember(base) { mutableStateOf(base.businessName) }
    var method by remember(base) { mutableStateOf(base.defaultPricingMethod) }
    var rounding by remember(base) { mutableStateOf(base.defaultRoundingMode) }
    var grace by remember(base) { mutableStateOf(base.defaultGraceMinutes.toString()) }
    var minCharge by remember(base) { mutableStateOf(base.defaultMinimumCharge.toString()) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Business Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Business Name") },
                modifier = Modifier.fillMaxWidth()
            )
            Text("Timezone: ${base.timezone} (INR ₹)", style = MaterialTheme.typography.labelLarge)
            Text("Default Billing Method", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PricingMethod.entries.forEach { pm ->
                    FilterChip(selected = method == pm, onClick = { method = pm }, label = { Text(pm.label) })
                }
            }
            Text("Default Rounding Mode", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                RoundingModeType.entries.forEach { rm ->
                    FilterChip(selected = rounding == rm, onClick = { rounding = rm }, label = { Text(rm.label) })
                }
            }
            OutlinedTextField(
                value = grace,
                onValueChange = { grace = it },
                label = { Text("Default Grace Period (minutes)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = minCharge,
                onValueChange = { minCharge = it },
                label = { Text("Default Minimum Charge (₹)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    onSave(
                        base.copy(
                            businessName = name,
                            defaultPricingMethod = method,
                            defaultIncrementMinutes = method.defaultIncrementMinutes,
                            defaultRoundingMode = rounding,
                            defaultGraceMinutes = grace.toIntOrNull() ?: 0,
                            defaultMinimumCharge = minCharge.toDoubleOrNull() ?: 0.0
                        )
                    )
                    onBack()
                },
                enabled = base.groupId.isNotBlank() && name.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("Save Settings")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuditLogsScreen(state: MainUiState, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Audit History") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (state.auditLogs.isEmpty()) {
                item {
                    Text("No audit records yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                items(state.auditLogs, key = { it.id }) { a ->
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(a.action, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                Text(TimezoneUtils.formatDateTime(a.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("${a.actorName.ifBlank { "System" }} • ${a.entityType}", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}
