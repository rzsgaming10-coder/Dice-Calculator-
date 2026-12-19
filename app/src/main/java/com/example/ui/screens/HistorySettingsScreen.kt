package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.ConfidenceLevel
import com.example.model.MotionSourceSetting
import com.example.model.MovementEvent
import com.example.model.TrackingSource
import com.example.ui.CubeSenseUiState
import com.example.ui.theme.DiePairA
import com.example.ui.theme.DiePairB
import com.example.ui.theme.DiePairC
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MintLock
import com.example.ui.theme.MutedSteel
import com.example.ui.theme.PulseCoral
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceElevated
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun HistorySettingsScreen(
    state: CubeSenseUiState,
    onSelectMotionSource: (MotionSourceSetting) -> Unit,
    onSensitivityChange: (Float) -> Unit,
    onCoverThresholdChange: (Float) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onClearLogs: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val timeFormat = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Log & Calibration",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Session movement history, frequency chart, and sensor tuning",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSteel,
                    )
                }
                if (state.movementLog.isNotEmpty() || state.loggedRolls.isNotEmpty()) {
                    TextButton(
                        onClick = onClearLogs,
                        modifier = Modifier.testTag("clear_logs_button"),
                    ) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = PulseCoral,
                            modifier = Modifier.size(18.dp),
                        )
                        Text("Clear", color = PulseCoral, modifier = Modifier.padding(start = 4.dp))
                    }
                }
            }
        }

        // 1. Roll Stats & Face Frequency Histogram
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = SlateSurface,
                border = androidx.compose.foundation.BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "LOGGED SCORE DISTRIBUTION",
                        style = MaterialTheme.typography.labelMedium,
                        color = MutedSteel,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        StatBadge("ROLLS", "${state.loggedRolls.size}", ElectricCyan)
                        StatBadge("AVG", if (state.loggedRolls.isEmpty()) "—" else "%.2f".format(state.averageRoll), MintLock)
                        StatBadge("HIGH", if (state.loggedRolls.isEmpty()) "—" else "${state.highestRoll}", SignalAmber)
                    }
                    FrequencyHistogram(counts = state.rollCounts)
                }
            }
        }

        // 2. Sensor & Occlusion Calibration Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = SlateSurface,
                border = androidx.compose.foundation.BorderStroke(1.dp, HairlineBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.Sensors, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                        Text(
                            text = "MOTION & COVER CALIBRATION",
                            style = MaterialTheme.typography.labelMedium,
                            color = MutedSteel,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MotionSourceSetting.entries.forEach { source ->
                            val selected = state.prefs.motionSource == source
                            Surface(
                                onClick = { onSelectMotionSource(source) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) ElectricCyan.copy(alpha = 0.16f) else SlateSurfaceElevated,
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (selected) ElectricCyan else HairlineBorder,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("motion_source_${source.name.lowercase()}"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = source.shortLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) ElectricCyan else MutedSteel,
                                    )
                                }
                            }
                        }
                    }

                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Motion Sensitivity", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                            Text("${(state.prefs.sensitivity * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                        }
                        Slider(
                            value = state.prefs.sensitivity,
                            onValueChange = onSensitivityChange,
                            valueRange = 0.1f..1.0f,
                            colors = SliderDefaults.colors(thumbColor = ElectricCyan, activeTrackColor = ElectricCyan),
                        )
                    }

                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Box-Cover Darkness Limit", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                "LUMA < ${(state.prefs.coverThreshold * 255).roundToInt()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SignalAmber,
                            )
                        }
                        Slider(
                            value = state.prefs.coverThreshold,
                            onValueChange = onCoverThresholdChange,
                            valueRange = 0.08f..0.55f,
                            colors = SliderDefaults.colors(thumbColor = SignalAmber, activeTrackColor = SignalAmber),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Haptic Flip Tick", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text("Vibrate subtly on every tracked move", style = MaterialTheme.typography.bodySmall, color = MutedSteel)
                        }
                        Switch(
                            checked = state.prefs.hapticsEnabled,
                            onCheckedChange = onHapticsChange,
                        )
                    }
                }
            }
        }

        // 3. Movement Log Header
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.History, contentDescription = null, tint = MintLock, modifier = Modifier.size(18.dp))
                Text(
                    text = "TRACKED MOVEMENT EVENTS (${state.movementLog.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = MutedSteel,
                )
            }
        }

        if (state.movementLog.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SlateSurface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Rounded.Inventory2, contentDescription = null, tint = MutedSteel, modifier = Modifier.size(28.dp))
                        Text("No movements logged yet", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text(
                            "Use the directional deck, tilt your phone, or wave a box in front of the live camera to record transitions.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSteel,
                        )
                    }
                }
            }
        } else {
            items(state.movementLog, key = { it.id }) { event ->
                MovementLogRow(event = event, timeFormat = timeFormat)
            }
        }

        // 4. Honest Physics Explainer Card
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SlateSurfaceElevated,
                border = androidx.compose.foundation.BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "How Covered-Box Tracking Works",
                        style = MaterialTheme.typography.titleMedium,
                        color = ElectricCyan,
                    )
                    Text(
                        text = "CubeSense combines exact 3D cube rotation math (opposite faces always sum to 7) with real-time CameraX luminance occlusion detection, optical flow vectors, and phone accelerometer/gyroscope telemetry. Known 90° tips stay 100% locked even under a box. If the box is rattled chaotically, hidden bounces cannot be seen through solid walls—CubeSense flags uncertainty honestly until recalibrated.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSteel,
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun StatBadge(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MutedSteel)
        Text(value, style = MaterialTheme.typography.headlineSmall, color = color)
    }
}

@Composable
private fun FrequencyHistogram(counts: Map<Int, Int>) {
    val maxCount = (counts.values.maxOrNull() ?: 1).coerceAtLeast(1)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp),
        ) {
            val barSlot = size.width / 6f
            val barWidth = barSlot * 0.56f
            val maxBarHeight = size.height - 8.dp.toPx()

            for (face in 1..6) {
                val c = counts[face] ?: 0
                val fraction = c.toFloat() / maxCount.toFloat()
                val h = (fraction * maxBarHeight).coerceAtLeast(4.dp.toPx())
                val x = (face - 1) * barSlot + (barSlot - barWidth) / 2f
                val y = size.height - h
                val color = when (face) {
                    1, 6 -> DiePairA
                    2, 5 -> DiePairB
                    else -> DiePairC
                }
                drawRoundRect(
                    color = color.copy(alpha = if (c == 0) 0.22f else 0.85f),
                    topLeft = Offset(x, y),
                    size = Size(barWidth, h),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            for (face in 1..6) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "${counts[face] ?: 0}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        "#$face",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSteel,
                    )
                }
            }
        }
    }
}

@Composable
private fun MovementLogRow(
    event: MovementEvent,
    timeFormat: SimpleDateFormat,
) {
    val badgeColor = when (event.source) {
        TrackingSource.CAMERA -> ElectricCyan
        TrackingSource.IMU -> MintLock
        TrackingSource.CALIBRATION -> SignalAmber
        TrackingSource.MANUAL -> MutedSteel
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(SlateSurface, RoundedCornerShape(14.dp))
            .border(1.dp, HairlineBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "${event.move.symbol} ${event.move.shortLabel}",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (event.confidence == ConfidenceLevel.UNCERTAIN) SignalAmber else MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = event.source.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = badgeColor,
                    modifier = Modifier
                        .background(badgeColor.copy(alpha = 0.14f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                )
                if (event.boxCovered) {
                    Text(
                        text = "BOX",
                        style = MaterialTheme.typography.labelSmall,
                        color = SignalAmber,
                        modifier = Modifier
                            .background(SignalAmber.copy(alpha = 0.14f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 5.dp, vertical = 2.dp),
                    )
                }
            }
            Text(
                text = timeFormat.format(Date(event.timestampMs)),
                style = MaterialTheme.typography.labelSmall,
                color = MutedSteel,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = if (event.confidence == ConfidenceLevel.EXACT) {
                    "${event.before.top} → ${event.after.top}"
                } else {
                    "${event.before.top} → ?"
                },
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = if (event.confidence == ConfidenceLevel.EXACT) ElectricCyan else SignalAmber,
            )
            Text(
                text = event.after.summaryCode(),
                style = MaterialTheme.typography.labelSmall,
                color = MutedSteel,
            )
        }
    }
}
