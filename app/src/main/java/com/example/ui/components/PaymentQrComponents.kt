package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BrightnessHigh
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.common.MoneyUtils
import com.example.core.domain.BusinessSettings
import com.example.ui.theme.MonoFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.net.URL
import kotlin.math.max

fun decodeQrDataUrl(dataUrl: String?): Bitmap? {
    if (dataUrl.isNullOrBlank()) return null
    if (!dataUrl.startsWith("data:image/")) return null
    return runCatching {
        val commaIdx = dataUrl.indexOf(',')
        if (commaIdx <= 0) return null
        val bytes = Base64.decode(dataUrl.substring(commaIdx + 1), Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }.getOrNull()
}

suspend fun encodeImageUriToQrDataUrl(context: Context, uri: Uri): String = withContext(Dispatchers.IO) {
    val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        ?: error("Unable to read selected image.")
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)

    val maxSide = 640
    var sampleSize = 1
    val largest = max(bounds.outWidth, bounds.outHeight)
    while (largest / sampleSize > maxSide * 2) sampleSize *= 2

    val decoded = BitmapFactory.decodeByteArray(
        rawBytes, 0, rawBytes.size,
        BitmapFactory.Options().apply { inSampleSize = sampleSize }
    ) ?: error("Selected file is not a valid image.")

    val scale = if (max(decoded.width, decoded.height) > maxSide) {
        maxSide.toFloat() / max(decoded.width, decoded.height).toFloat()
    } else 1f
    val resized = if (scale < 1f) {
        Bitmap.createScaledBitmap(
            decoded,
            (decoded.width * scale).toInt().coerceAtLeast(1),
            (decoded.height * scale).toInt().coerceAtLeast(1),
            true
        )
    } else decoded

    // Prefer lossless PNG when compact so QR squares stay razor-sharp; fall back to high-quality JPEG
    val pngOut = ByteArrayOutputStream()
    resized.compress(Bitmap.CompressFormat.PNG, 100, pngOut)
    val (bytes, mime) = if (pngOut.size() <= 220_000) {
        pngOut.toByteArray() to "image/png"
    } else {
        val jpgOut = ByteArrayOutputStream()
        resized.compress(Bitmap.CompressFormat.JPEG, 86, jpgOut)
        jpgOut.toByteArray() to "image/jpeg"
    }
    if (resized !== decoded) resized.recycle()
    decoded.recycle()
    "data:$mime;base64,${Base64.encodeToString(bytes, Base64.NO_WRAP)}"
}

@Composable
fun PaymentQrImageBox(
    qrUrl: String?,
    modifier: Modifier = Modifier
) {
    var bitmap by remember(qrUrl) { mutableStateOf(decodeQrDataUrl(qrUrl)) }

    LaunchedEffect(qrUrl) {
        if (!qrUrl.isNullOrBlank() && qrUrl.startsWith("http")) {
            bitmap = withContext(Dispatchers.IO) {
                runCatching {
                    URL(qrUrl).openStream().use { BitmapFactory.decodeStream(it) }
                }.getOrNull()
            }
        }
    }

    Surface(
        color = Color.White,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(2.dp, Color(0xFFE2E8F0)),
        shadowElevation = 6.dp,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .background(Color.White)
                .padding(14.dp),
            contentAlignment = Alignment.Center
        ) {
            val bmp = bitmap
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Payment QR Code",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(12.dp))
                )
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.QrCode2,
                        contentDescription = null,
                        tint = Color(0xFF94A3B8),
                        modifier = Modifier.size(68.dp)
                    )
                    Text(
                        text = "No Payment QR uploaded yet",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF334155),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Ask your Admin or Owner to upload the UPI QR in Settings → Payment QR & Alarm.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF64748B),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
fun PaymentQrDialog(
    settings: BusinessSettings?,
    groupName: String,
    amountDue: Double? = null,
    title: String = "Scan & Pay (UPI QR)",
    canManageQr: Boolean = false,
    onManageQr: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val qrUrl = settings?.paymentQrUrl
    val upiId = settings?.paymentUpiId.orEmpty().trim()
    val payeeLabel = settings?.paymentQrLabel.orEmpty().ifBlank {
        settings?.businessName.orEmpty().ifBlank { groupName }
    }
    val closeRed = Color(0xFFD93025)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            color = Color(0xFF0B1120),
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Bar with title + prominent red close icon
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.QrCode2,
                            contentDescription = null,
                            tint = Color(0xFF93C5FD),
                            modifier = Modifier.size(26.dp)
                        )
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .testTag("qr_fullscreen_close_icon")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(closeRed),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Close QR",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                // Centered Giant QR Content
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    if (amountDue != null && amountDue > 0.009) {
                        Surface(
                            color = Color(0xFF1E3A8A),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, Color(0xFF60A5FA).copy(alpha = 0.55f)),
                            modifier = Modifier
                                .widthIn(max = 420.dp)
                                .fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "AMOUNT TO PAY",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFBFDBFE),
                                    letterSpacing = 1.sp
                                )
                                Text(
                                    text = MoneyUtils.formatInr(amountDue),
                                    style = MaterialTheme.typography.displaySmall.copy(
                                        fontFamily = MonoFontFamily,
                                        fontSize = 36.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    color = Color.White
                                )
                            }
                        }
                        Spacer(Modifier.height(18.dp))
                    }

                    PaymentQrImageBox(
                        qrUrl = qrUrl,
                        modifier = Modifier
                            .widthIn(max = 420.dp)
                            .fillMaxWidth(0.95f)
                    )

                    Spacer(Modifier.height(16.dp))

                    Text(
                        text = payeeLabel,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )

                    if (upiId.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("UPI ID", upiId))
                                Toast.makeText(context, "Copied UPI ID: $upiId", Toast.LENGTH_SHORT).show()
                            },
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            modifier = Modifier.height(48.dp).testTag("copy_upi_id_button")
                        ) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(upiId, style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily))
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Outlined.BrightnessHigh,
                            contentDescription = null,
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Keep screen brightness high for easy scanning",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF94A3B8)
                        )
                    }

                    if (canManageQr && onManageQr != null) {
                        Spacer(Modifier.height(10.dp))
                        if (qrUrl.isNullOrBlank()) {
                            Button(
                                onClick = {
                                    onDismiss()
                                    onManageQr()
                                },
                                modifier = Modifier
                                    .widthIn(max = 420.dp)
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("qr_dialog_setup_button")
                            ) {
                                Icon(Icons.Outlined.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Upload Payment QR Now")
                            }
                        } else {
                            TextButton(
                                onClick = {
                                    onDismiss()
                                    onManageQr()
                                },
                                colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFF93C5FD))
                            ) {
                                Text("Change QR in Settings")
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Bold Full-Width RED Close Button
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = closeRed,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .widthIn(max = 420.dp)
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("qr_dialog_done_button")
                ) {
                    Icon(Icons.Outlined.Close, contentDescription = null, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Close",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
