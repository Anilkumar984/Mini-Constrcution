package com.example.feature.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.MainUiState
import com.example.core.common.AlarmPreferences
import com.example.core.common.AlarmTone
import com.example.ui.components.PaymentQrDialog
import com.example.ui.components.PaymentQrImageBox
import com.example.ui.components.encodeImageUriToQrDataUrl
import com.example.ui.theme.MonoFontFamily
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentQrScreen(
    state: MainUiState,
    onBack: () -> Unit,
    onSaveQr: (qrUrl: String?, upiId: String, label: String) -> Unit,
    onTestAlarm: () -> Unit,
    onStopAlarm: () -> Unit = {},
    onUpdateAlarmPrefs: ((AlarmPreferences) -> AlarmPreferences) -> Unit = {},
    onPreviewAlarmTone: (AlarmTone) -> Unit = {}
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val canManage = state.myRole.canManageTeam // OWNER or ADMIN

    var draftQrUrl by remember(state.settings?.paymentQrUrl) {
        mutableStateOf(state.settings?.paymentQrUrl)
    }
    var draftUpiId by remember(state.settings?.paymentUpiId) {
        mutableStateOf(state.settings?.paymentUpiId.orEmpty())
    }
    var draftLabel by remember(state.settings?.paymentQrLabel, state.activeGroup?.name) {
        mutableStateOf(
            state.settings?.paymentQrLabel.orEmpty()
                .ifBlank { state.activeGroup?.name.orEmpty() }
        )
    }
    var processingImage by remember { mutableStateOf(false) }
    var showFullScreenPreview by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            processingImage = true
            runCatching { encodeImageUriToQrDataUrl(context, uri) }
                .onSuccess { encoded ->
                    draftQrUrl = encoded
                    Toast.makeText(context, "QR image loaded! Tap Save to share everywhere.", Toast.LENGTH_SHORT).show()
                }
                .onFailure { err ->
                    Toast.makeText(context, err.message ?: "Failed to load QR image.", Toast.LENGTH_SHORT).show()
                }
            processingImage = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Payment QR & Alarm") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("payment_qr_back_button")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Live QR Preview Card
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Outlined.QrCode2, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = if (canManage) "Shared Team Payment QR" else "Scan & Pay QR",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "Shown in Settings and whenever UPI is selected in Advance Payment, Close & Settle, Record Payment, or Pending Pay bills.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        PaymentQrImageBox(
                            qrUrl = draftQrUrl,
                            modifier = Modifier.fillMaxWidth(0.78f)
                        )
                        Button(
                            onClick = { showFullScreenPreview = true },
                            enabled = !draftQrUrl.isNullOrBlank(),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_view_fullscreen_qr_button")
                        ) {
                            Icon(Icons.Outlined.Fullscreen, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("View Full-Screen QR")
                        }
                        if (draftUpiId.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cm?.setPrimaryClip(ClipData.newPlainText("UPI ID", draftUpiId.trim()))
                                    Toast.makeText(context, "Copied UPI ID: ${draftUpiId.trim()}", Toast.LENGTH_SHORT).show()
                                }
                            ) {
                                Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(draftUpiId.trim(), style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily))
                            }
                        }
                    }
                }
            }

            // Admin / Owner Upload & Edit Card
            if (canManage) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = MaterialTheme.shapes.large,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("Admin Setup", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            OutlinedButton(
                                onClick = {
                                    photoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                enabled = !processingImage && !state.isBusy,
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("upload_payment_qr_button")
                            ) {
                                if (processingImage) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Outlined.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(if (draftQrUrl.isNullOrBlank()) "Upload QR Code Image" else "Replace QR Code Image")
                            }
                            OutlinedTextField(
                                value = draftLabel,
                                onValueChange = { draftLabel = it },
                                label = { Text("Payee / Shop Name (shown under QR)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("payment_qr_label_input")
                            )
                            OutlinedTextField(
                                value = draftUpiId,
                                onValueChange = { draftUpiId = it },
                                label = { Text("UPI ID (optional, for 1-tap copy)") },
                                placeholder = { Text("e.g. yourshop@ybl") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("payment_upi_id_input")
                            )
                            Button(
                                onClick = { onSaveQr(draftQrUrl, draftUpiId, draftLabel) },
                                enabled = !state.isBusy && !processingImage,
                                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_payment_qr_button")
                            ) {
                                if (state.isBusy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                } else {
                                    Text("Save & Share QR Everywhere")
                                }
                            }
                            if (!draftQrUrl.isNullOrBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        draftQrUrl = null
                                        onSaveQr(null, draftUpiId, draftLabel)
                                    },
                                    enabled = !state.isBusy,
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("remove_payment_qr_button")
                                ) {
                                    Icon(Icons.Outlined.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Remove QR Code")
                                }
                            }
                        }
                    }
                }
            }

            // Red Alert & Sound Customization Card
            item {
                AlarmSoundSettingsCard(
                    prefs = state.alarmPrefs,
                    isAlarmRinging = state.isAlarmRinging,
                    onUpdatePrefs = onUpdateAlarmPrefs,
                    onPreviewTone = onPreviewAlarmTone,
                    onTestAlarm = onTestAlarm,
                    onStopAlarm = onStopAlarm
                )
            }
        }
    }

    if (showFullScreenPreview) {
        val previewSettings = (state.settings ?: com.example.core.domain.BusinessSettings(
            id = "preview",
            groupId = state.activeGroup?.id.orEmpty(),
            businessName = state.activeGroup?.name.orEmpty()
        )).copy(
            paymentQrUrl = draftQrUrl,
            paymentUpiId = draftUpiId.trim(),
            paymentQrLabel = draftLabel.trim()
        )
        PaymentQrDialog(
            settings = previewSettings,
            groupName = state.activeGroup?.name.orEmpty(),
            title = "Scan & Pay (UPI QR)",
            canManageQr = false,
            onDismiss = { showFullScreenPreview = false }
        )
    }
}
