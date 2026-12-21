package com.example.feature.settings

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
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.common.AlarmPreferences
import com.example.core.common.AlarmRepeat
import com.example.core.common.AlarmTone
import kotlin.math.roundToInt

@Composable
fun AlarmSoundSettingsCard(
    prefs: AlarmPreferences,
    isAlarmRinging: Boolean,
    onUpdatePrefs: ((AlarmPreferences) -> AlarmPreferences) -> Unit,
    onPreviewTone: (AlarmTone) -> Unit,
    onTestAlarm: () -> Unit,
    onStopAlarm: () -> Unit
) {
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Outlined.NotificationsActive,
                    contentDescription = null,
                    tint = Color(0xFFD93025)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Time-Up Red Alert & Sound",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Customize tone, max volume boost, vibration & flashing red alert.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Tone Selector with instant tap-to-preview
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Outlined.GraphicEq, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                Text("Alarm Sound / Tone", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AlarmTone.entries.forEach { tone ->
                    val selected = prefs.tone == tone
                    Surface(
                        onClick = { onPreviewTone(tone) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) Color(0xFFD93025) else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("alarm_tone_${tone.id.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tone.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    color = if (selected) Color(0xFFB3261E) else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = tone.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (selected) {
                                    Surface(
                                        color = Color(0xFFD93025),
                                        shape = RoundedCornerShape(999.dp)
                                    ) {
                                        Text(
                                            "ACTIVE",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Icon(
                                    Icons.Outlined.PlayArrow,
                                    contentDescription = "Preview ${tone.label}",
                                    tint = if (selected) Color(0xFFD93025) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider()

            // Volume Control + Max Volume Presets
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Outlined.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                    Text("Alarm Volume", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }
                Surface(
                    color = if (prefs.volumePercent >= 95 || prefs.maxVolumeBoost) Color(0xFFD93025)
                    else MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = if (prefs.volumePercent == 100) "100% MAX" else "${prefs.volumePercent}%",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (prefs.volumePercent >= 95 || prefs.maxVolumeBoost) Color.White
                        else MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Slider(
                value = prefs.volumePercent.toFloat(),
                onValueChange = { raw ->
                    val stepped = (raw / 5f).roundToInt() * 5
                    onUpdatePrefs { it.copy(volumePercent = stepped.coerceIn(10, 100)) }
                },
                valueRange = 10f..100f,
                modifier = Modifier.fillMaxWidth().testTag("alarm_volume_slider")
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(50 to "50%", 75 to "75%", 100 to "MAX 100%").forEach { (pct, label) ->
                    FilterChip(
                        selected = prefs.volumePercent == pct,
                        onClick = { onUpdatePrefs { it.copy(volumePercent = pct) } },
                        label = { Text(label, fontWeight = FontWeight.Bold) },
                        modifier = Modifier.weight(1f).testTag("alarm_vol_$pct")
                    )
                }
            }

            // Toggles
            AlarmToggleRow(
                title = "Max Volume Boost",
                subtitle = "Raises device alarm volume to 100% during alerts & restores it after.",
                checked = prefs.maxVolumeBoost,
                testTag = "alarm_max_boost_switch",
                onCheckedChange = { enabled ->
                    onUpdatePrefs { it.copy(maxVolumeBoost = enabled, volumePercent = if (enabled) 100 else it.volumePercent) }
                }
            )
            AlarmToggleRow(
                title = "Increasing Volume Ramp",
                subtitle = "OFF = full loudness from the very first beep.",
                checked = prefs.escalatingVolume,
                testTag = "alarm_escalating_switch",
                onCheckedChange = { enabled -> onUpdatePrefs { it.copy(escalatingVolume = enabled) } }
            )
            AlarmToggleRow(
                title = "Red Flashing Alert",
                subtitle = "Pulses bright red alert banner when any toy hits time-up.",
                checked = prefs.redAlertFlash,
                testTag = "alarm_red_flash_switch",
                onCheckedChange = { enabled -> onUpdatePrefs { it.copy(redAlertFlash = enabled) } }
            )
            AlarmToggleRow(
                title = "Vibration Alert",
                subtitle = "Matches the selected alarm tone with vibration bursts.",
                checked = prefs.vibrate,
                testTag = "alarm_vibrate_switch",
                onCheckedChange = { enabled -> onUpdatePrefs { it.copy(vibrate = enabled) } }
            )

            // Repeat Cycles Picker
            Text("Repeat Duration", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AlarmRepeat.entries.forEach { rep ->
                    FilterChip(
                        selected = prefs.repeatCycles == rep.cycles,
                        onClick = { onUpdatePrefs { it.copy(repeatCycles = rep.cycles) } },
                        label = { Text(rep.label, fontWeight = FontWeight.Bold) },
                        modifier = Modifier.testTag("alarm_repeat_${rep.cycles}")
                    )
                }
            }

            // Test / Stop CTA
            if (isAlarmRinging) {
                Button(
                    onClick = onStopAlarm,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD93025), contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("settings_stop_alarm_button")
                ) {
                    Icon(Icons.Outlined.NotificationsOff, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Stop Alarm", fontWeight = FontWeight.ExtraBold)
                }
            } else {
                OutlinedButton(
                    onClick = onTestAlarm,
                    border = BorderStroke(1.5.dp, Color(0xFFD93025)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFB3261E)),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("test_time_up_alarm_button")
                ) {
                    Icon(Icons.Outlined.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Test Red Alert & Sound", fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun AlarmToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
