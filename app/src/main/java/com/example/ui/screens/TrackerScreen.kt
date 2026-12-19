package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.RotateLeft
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ConfidenceLevel
import com.example.model.DieFacePosition
import com.example.model.MoveDirection
import com.example.model.OpticalTelemetry
import com.example.ui.CubeSenseUiState
import com.example.ui.components.Dice3DCanvas
import com.example.ui.components.LiveCameraFeed
import com.example.ui.components.OpticalMotionHudOverlay
import com.example.ui.theme.DiePairA
import com.example.ui.theme.DiePairB
import com.example.ui.theme.DiePairC
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MintLock
import com.example.ui.theme.MutedSteel
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.PulseCoral
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceElevated
import kotlin.math.roundToInt

@Composable
fun TrackerScreen(
    state: CubeSenseUiState,
    onRequestCameraPermission: () -> Unit,
    onSwitchCamera: () -> Unit,
    onToggleTorch: () -> Unit,
    onOpticalTelemetry: (OpticalTelemetry) -> Unit,
    onCameraMotionTrigger: (MoveDirection, Float) -> Unit,
    onLockOpenDie: () -> Unit,
    onReleaseMug: () -> Unit,
    onToggleMiniCube: () -> Unit,
    onMove: (MoveDirection) -> Unit,
    onUndo: () -> Unit,
    onReset: () -> Unit,
    onLogTop: () -> Unit,
    onOpenCalibration: () -> Unit,
    onToggleXray: () -> Unit,
    onToggleBoxShell: () -> Unit,
    onToggleAutoTrack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 1. Live Status Header Row
        item {
            TrackerHeaderRow(
                state = state,
                onSwitchCamera = onSwitchCamera,
                onToggleTorch = onToggleTorch,
            )
        }

        // 2. Hero Crystal-Clear Mobile Camera + Floating 3D Die Viewport
        item {
            ViewportStageCard(
                state = state,
                onRequestCameraPermission = onRequestCameraPermission,
                onOpticalTelemetry = onOpticalTelemetry,
                onCameraMotionTrigger = onCameraMotionTrigger,
                onLockOpenDie = onLockOpenDie,
                onReleaseMug = onReleaseMug,
                onToggleMiniCube = onToggleMiniCube,
            )
        }

        // 3. Honest Status / Mug Tracking Hint Banner
        item {
            ConfidenceBanner(
                confidence = state.confidence,
                mugDetected = state.optical.mugDetected,
                lensCovered = state.optical.lensCovered,
                baselineLocked = state.optical.baselineLocked,
                lastMove = state.lastMove,
            )
        }

        // 4. Live 6-Face Orientation Strip (all sides visible simultaneously)
        item {
            SixFaceStrip(
                state = state,
                onOpenCalibration = onOpenCalibration,
            )
        }

        // 5. Mode Toggle Chips
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                item {
                    HudToggleChip(
                        label = stringResource(R.string.action_mini_cube),
                        icon = Icons.Rounded.OpenInFull,
                        active = state.miniCubeMode,
                        activeColor = ElectricCyan,
                        onClick = onToggleMiniCube,
                        testTag = "toggle_mini_cube_button",
                    )
                }
                item {
                    HudToggleChip(
                        label = stringResource(R.string.action_xray_mode),
                        icon = Icons.Rounded.Visibility,
                        active = state.prefs.xrayEnabled,
                        activeColor = ElectricCyan,
                        onClick = onToggleXray,
                        testTag = "toggle_xray_button",
                    )
                }
                item {
                    HudToggleChip(
                        label = stringResource(R.string.action_box_overlay),
                        icon = Icons.Rounded.Inventory2,
                        active = state.prefs.boxShellEnabled,
                        activeColor = SignalAmber,
                        onClick = onToggleBoxShell,
                        testTag = "toggle_box_shell_button",
                    )
                }
                item {
                    HudToggleChip(
                        label = stringResource(R.string.action_auto_track),
                        icon = Icons.Rounded.Sensors,
                        active = state.prefs.autoTrackEnabled,
                        activeColor = MintLock,
                        onClick = onToggleAutoTrack,
                        testTag = "toggle_auto_track_button",
                    )
                }
                item {
                    HudToggleChip(
                        label = stringResource(R.string.action_set_faces),
                        icon = Icons.Rounded.Tune,
                        active = false,
                        activeColor = ElectricCyan,
                        onClick = onOpenCalibration,
                        testTag = "calibrate_faces_button",
                    )
                }
            }
        }

        // 6. Directional 90° Rotation Deck
        item {
            MovementControlDeck(
                state = state,
                onMove = onMove,
                onUndo = onUndo,
                onReset = onReset,
                onLogTop = onLogTop,
            )
        }

        item { Spacer(modifier = Modifier.height(6.dp)) }
    }
}

@Composable
private fun TrackerHeaderRow(
    state: CubeSenseUiState,
    onSwitchCamera: () -> Unit,
    onToggleTorch: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                StatusDotPill(
                    label = if (state.hasCameraPermission) {
                        stringResource(R.string.status_camera_live)
                    } else {
                        stringResource(R.string.status_camera_off)
                    },
                    color = if (state.hasCameraPermission) MintLock else ElectricCyan,
                )
                if (state.hasCameraPermission) {
                    val badgeLabel = when {
                        state.optical.lensCovered -> "LENS COVERED"
                        state.optical.mugDetected -> stringResource(R.string.status_box_covered)
                        state.optical.baselineLocked -> "DIE LOCKED"
                        else -> stringResource(R.string.status_open_view)
                    }
                    val badgeColor = when {
                        state.optical.lensCovered -> PulseCoral
                        state.optical.mugDetected -> SignalAmber
                        state.optical.baselineLocked -> MintLock
                        else -> MutedSteel
                    }
                    StatusDotPill(label = badgeLabel, color = badgeColor)
                }
            }
        }

        if (state.hasCameraPermission) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!state.useFrontCamera) {
                    IconButton(
                        onClick = onToggleTorch,
                        modifier = Modifier.testTag("toggle_torch_button"),
                    ) {
                        Icon(
                            imageVector = if (state.torchEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                            contentDescription = stringResource(R.string.action_toggle_torch),
                            tint = if (state.torchEnabled) SignalAmber else MutedSteel,
                        )
                    }
                }
                IconButton(
                    onClick = onSwitchCamera,
                    modifier = Modifier.testTag("switch_camera_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Cameraswitch,
                        contentDescription = stringResource(R.string.action_switch_camera),
                        tint = ElectricCyan,
                    )
                }
            }
        }
    }
}

@Composable
private fun ViewportStageCard(
    state: CubeSenseUiState,
    onRequestCameraPermission: () -> Unit,
    onOpticalTelemetry: (OpticalTelemetry) -> Unit,
    onCameraMotionTrigger: (MoveDirection, Float) -> Unit,
    onLockOpenDie: () -> Unit,
    onReleaseMug: () -> Unit,
    onToggleMiniCube: () -> Unit,
) {
    val borderColor by animateColorAsState(
        targetValue = when {
            state.confidence == ConfidenceLevel.UNCERTAIN -> SignalAmber.copy(alpha = 0.8f)
            state.optical.lensCovered -> PulseCoral.copy(alpha = 0.85f)
            state.optical.mugDetected -> SignalAmber.copy(alpha = 0.9f)
            state.optical.baselineLocked -> MintLock.copy(alpha = 0.7f)
            state.hasCameraPermission -> ElectricCyan.copy(alpha = 0.55f)
            else -> HairlineBorder
        },
        label = "viewport_border",
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.95f)
            .heightIn(max = 420.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(ObsidianCanvas)
            .border(1.5.dp, borderColor, RoundedCornerShape(22.dp)),
    ) {
        if (state.hasCameraPermission) {
            // Crystal-clear live mobile camera preview — no heavy dark overlay!
            LiveCameraFeed(
                useFrontCamera = state.useFrontCamera,
                torchEnabled = state.torchEnabled,
                sensitivity = state.prefs.sensitivity,
                coverThreshold = state.prefs.coverThreshold,
                baselineRequestNonce = state.baselineRequestNonce,
                clearBaselineNonce = state.clearBaselineNonce,
                onTelemetry = onOpticalTelemetry,
                onMotionTrigger = onCameraMotionTrigger,
                modifier = Modifier.fillMaxSize(),
            )
            // Only subtle top/bottom edge vignette so pill text remains sharp
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to ObsidianCanvas.copy(alpha = 0.42f),
                            0.20f to Color.Transparent,
                            0.78f to Color.Transparent,
                            1f to ObsidianCanvas.copy(alpha = 0.52f),
                        ),
                    ),
            )
            OpticalMotionHudOverlay(
                optical = state.optical,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Image(
                painter = painterResource(id = R.drawable.img_tracking_hero_1797683897437),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                alpha = 0.42f,
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                ObsidianCanvas.copy(alpha = 0.45f),
                                ObsidianCanvas.copy(alpha = 0.78f),
                            ),
                        ),
                    ),
            )
        }

        // 3D Die: floating mini HUD in corner when camera is live (keeps real view crystal clear!)
        // or full centered X-Ray cube when expanded / camera off
        val showFloatingMini = state.hasCameraPermission && state.miniCubeMode
        if (showFloatingMini) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 10.dp, bottom = 42.dp)
                    .size(116.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(ObsidianCanvas.copy(alpha = 0.62f))
                    .border(
                        1.dp,
                        if (state.optical.mugDetected) SignalAmber.copy(alpha = 0.65f)
                        else ElectricCyan.copy(alpha = 0.45f),
                        RoundedCornerShape(18.dp),
                    )
                    .clickable(onClick = onToggleMiniCube)
                    .testTag("floating_mini_cube"),
            ) {
                Dice3DCanvas(
                    orientation = state.orientation,
                    confidence = state.confidence,
                    lastMove = state.lastMove,
                    moveNonce = state.moveNonce,
                    xrayEnabled = state.prefs.xrayEnabled,
                    showBoxShell = state.prefs.boxShellEnabled,
                    boxCovered = state.optical.boxCovered,
                    motionEnergy = state.activeMotionEnergy,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        } else {
            Dice3DCanvas(
                orientation = state.orientation,
                confidence = state.confidence,
                lastMove = state.lastMove,
                moveNonce = state.moveNonce,
                xrayEnabled = state.prefs.xrayEnabled,
                showBoxShell = state.prefs.boxShellEnabled,
                boxCovered = state.optical.boxCovered,
                motionEnergy = state.activeMotionEnergy,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = if (state.hasCameraPermission) 40.dp else 52.dp)
                    .clickable(enabled = state.hasCameraPermission, onClick = onToggleMiniCube),
            )
        }

        // Top-left live confidence pill
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp)
                .background(ObsidianCanvas.copy(alpha = 0.72f), RoundedCornerShape(999.dp))
                .border(
                    1.dp,
                    if (state.confidence == ConfidenceLevel.EXACT) MintLock.copy(alpha = 0.65f)
                    else SignalAmber.copy(alpha = 0.75f),
                    RoundedCornerShape(999.dp),
                )
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = if (state.confidence == ConfidenceLevel.EXACT) Icons.Rounded.Lock
                else Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = if (state.confidence == ConfidenceLevel.EXACT) MintLock else SignalAmber,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = state.confidence.badge,
                style = MaterialTheme.typography.labelSmall,
                color = if (state.confidence == ConfidenceLevel.EXACT) MintLock else SignalAmber,
            )
        }

        // Top-right current top/bot readout pill
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp)
                .background(ObsidianCanvas.copy(alpha = 0.72f), RoundedCornerShape(12.dp))
                .border(1.dp, HairlineBorder, RoundedCornerShape(12.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.End,
        ) {
            Text(
                text = "TOP / BOT",
                style = MaterialTheme.typography.labelSmall,
                color = MutedSteel,
            )
            Text(
                text = if (state.confidence == ConfidenceLevel.EXACT) {
                    "${state.orientation.top} / ${state.orientation.bottom}"
                } else {
                    "? / 7-?"
                },
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = if (state.confidence == ConfidenceLevel.EXACT) ElectricCyan else SignalAmber,
            )
        }

        // Bottom-right quick mug-cover baseline button when camera is active
        if (state.hasCameraPermission) {
            val isLocked = state.optical.baselineLocked
            Surface(
                onClick = if (isLocked) onReleaseMug else onLockOpenDie,
                shape = RoundedCornerShape(999.dp),
                color = if (isLocked) SignalAmber else ElectricCyan,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 10.dp, bottom = 42.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("lock_mug_button"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = if (isLocked) Icons.Rounded.Close else Icons.Rounded.CenterFocusStrong,
                        contentDescription = null,
                        tint = ObsidianCanvas,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = if (isLocked) stringResource(R.string.action_clear_mug) else stringResource(R.string.action_lock_mug),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = ObsidianCanvas,
                    )
                }
            }

            TelemetryMeterStrip(
                luma = state.optical.meanLuminance,
                roiDiff = state.optical.roiChangeScore,
                motionEnergy = state.activeMotionEnergy,
                boxCovered = state.optical.boxCovered,
                vectorX = state.optical.vectorX,
                vectorY = state.optical.vectorY,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(ObsidianCanvas.copy(alpha = 0.80f))
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            )
        } else {
            Button(
                onClick = onRequestCameraPermission,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricCyan,
                    contentColor = ObsidianCanvas,
                ),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 14.dp)
                    .testTag("enable_camera_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Videocam,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.action_enable_camera),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
private fun TelemetryMeterStrip(
    luma: Float,
    roiDiff: Float,
    motionEnergy: Float,
    boxCovered: Boolean,
    vectorX: Float,
    vectorY: Float,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = "LUMA ${luma.roundToInt()}",
            style = MaterialTheme.typography.labelSmall,
            color = if (boxCovered) SignalAmber else MutedSteel,
        )
        Text(
            text = "ROI ${(roiDiff * 100).roundToInt()}%",
            style = MaterialTheme.typography.labelSmall,
            color = if (roiDiff > 0.45f) SignalAmber else MintLock,
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(SlateSurfaceElevated),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val barColor = when {
                    motionEnergy > 0.65f -> PulseCoral
                    boxCovered -> SignalAmber
                    else -> ElectricCyan
                }
                drawRect(
                    color = barColor,
                    topLeft = Offset.Zero,
                    size = Size(size.width * motionEnergy.coerceIn(0f, 1f), size.height),
                )
            }
        }
        Text(
            text = "Δ ${"%.1f".format(vectorX)},${"%.1f".format(vectorY)}",
            style = MaterialTheme.typography.labelSmall,
            color = ElectricCyan,
        )
    }
}

@Composable
private fun ConfidenceBanner(
    confidence: ConfidenceLevel,
    mugDetected: Boolean,
    lensCovered: Boolean,
    baselineLocked: Boolean,
    lastMove: MoveDirection?,
) {
    val bgColor = when {
        confidence == ConfidenceLevel.UNCERTAIN -> SignalAmber.copy(alpha = 0.12f)
        lensCovered -> PulseCoral.copy(alpha = 0.12f)
        mugDetected -> SignalAmber.copy(alpha = 0.10f)
        baselineLocked -> MintLock.copy(alpha = 0.10f)
        else -> SlateSurface
    }
    val borderColor = when {
        confidence == ConfidenceLevel.UNCERTAIN -> SignalAmber.copy(alpha = 0.45f)
        lensCovered -> PulseCoral.copy(alpha = 0.45f)
        mugDetected -> SignalAmber.copy(alpha = 0.40f)
        baselineLocked -> MintLock.copy(alpha = 0.35f)
        else -> HairlineBorder
    }
    val iconColor = when {
        confidence == ConfidenceLevel.UNCERTAIN -> SignalAmber
        lensCovered -> PulseCoral
        mugDetected -> SignalAmber
        else -> MintLock
    }
    val text = when {
        confidence == ConfidenceLevel.UNCERTAIN -> stringResource(R.string.uncertain_hint)
        lensCovered -> "Phone lens is dark/covered — switching primary motion tracking to accelerometer & gyroscope."
        mugDetected -> "Mug cover detected over center zone! Live trail tracks mug movement direction across the table."
        baselineLocked -> "Open die baseline locked. Place a mug inside the center dashed box to trigger covered tracking."
        lastMove != null -> "Last move: ${lastMove.label}. Point at die & tap 'Lock Open Die' before covering with a mug."
        else -> "Point your phone camera at the die, tap 'Lock Open Die', then cover it with a mug to track motion live."
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(bgColor, RoundedCornerShape(14.dp))
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = if (confidence == ConfidenceLevel.UNCERTAIN || lensCovered) Icons.Rounded.WarningAmber else Icons.Rounded.Info,
            contentDescription = null,
            tint = iconColor,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SixFaceStrip(
    state: CubeSenseUiState,
    onOpenCalibration: () -> Unit,
) {
    val positions = listOf(
        DieFacePosition.TOP,
        DieFacePosition.BOTTOM,
        DieFacePosition.FRONT,
        DieFacePosition.BACK,
        DieFacePosition.LEFT,
        DieFacePosition.RIGHT,
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SlateSurface)
            .border(1.dp, HairlineBorder, RoundedCornerShape(16.dp))
            .clickable(onClick = onOpenCalibration)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        for (pos in positions) {
            val value = state.orientation.faceAt(pos)
            val pairColor = when (value) {
                1, 6 -> DiePairA
                2, 5 -> DiePairB
                else -> DiePairC
            }
            val isUncertain = state.confidence == ConfidenceLevel.UNCERTAIN
            val isPrimary = pos == DieFacePosition.TOP
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .background(
                        if (isPrimary) pairColor.copy(alpha = 0.14f) else Color.Transparent,
                        RoundedCornerShape(10.dp),
                    )
                    .padding(vertical = 4.dp),
            ) {
                Text(
                    text = pos.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isPrimary) pairColor else MutedSteel,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (isUncertain) "?" else "$value",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (isUncertain) SignalAmber else pairColor,
                )
            }
        }
    }
}

@Composable
private fun HudToggleChip(
    label: String,
    icon: ImageVector,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (active) activeColor.copy(alpha = 0.16f) else SlateSurface,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (active) activeColor.copy(alpha = 0.65f) else HairlineBorder,
        ),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) activeColor else MutedSteel,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (active) activeColor else MutedSteel,
            )
        }
    }
}

@Composable
private fun MovementControlDeck(
    state: CubeSenseUiState,
    onMove: (MoveDirection) -> Unit,
    onUndo: () -> Unit,
    onReset: () -> Unit,
    onLogTop: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(SlateSurface, RoundedCornerShape(20.dp))
            .border(1.dp, HairlineBorder, RoundedCornerShape(20.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "90° MOVEMENT CONTROLS",
                style = MaterialTheme.typography.labelMedium,
                color = MutedSteel,
            )
            Text(
                text = state.prefs.handedness.shortLabel,
                style = MaterialTheme.typography.labelSmall,
                color = ElectricCyan,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MoveDeckButton(
                label = "CCW",
                icon = Icons.AutoMirrored.Rounded.RotateLeft,
                accent = SignalAmber,
                onClick = { onMove(MoveDirection.SPIN_CCW) },
                testTag = "move_spin_ccw",
                modifier = Modifier.weight(1f),
            )
            MoveDeckButton(
                label = "UP",
                icon = Icons.Rounded.ArrowUpward,
                accent = ElectricCyan,
                onClick = { onMove(MoveDirection.FLIP_UP) },
                testTag = "move_flip_up",
                modifier = Modifier.weight(1f),
            )
            MoveDeckButton(
                label = "CW",
                icon = Icons.AutoMirrored.Rounded.RotateRight,
                accent = SignalAmber,
                onClick = { onMove(MoveDirection.SPIN_CW) },
                testTag = "move_spin_cw",
                modifier = Modifier.weight(1f),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MoveDeckButton(
                label = "LEFT",
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                accent = ElectricCyan,
                onClick = { onMove(MoveDirection.ROLL_LEFT) },
                testTag = "move_roll_left",
                modifier = Modifier.weight(1f),
            )
            MoveDeckButton(
                label = "DOWN",
                icon = Icons.Rounded.ArrowDownward,
                accent = ElectricCyan,
                onClick = { onMove(MoveDirection.FLIP_DOWN) },
                testTag = "move_flip_down",
                modifier = Modifier.weight(1f),
            )
            MoveDeckButton(
                label = "RIGHT",
                icon = Icons.AutoMirrored.Rounded.ArrowForward,
                accent = ElectricCyan,
                onClick = { onMove(MoveDirection.ROLL_RIGHT) },
                testTag = "move_roll_right",
                modifier = Modifier.weight(1f),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilledTonalButton(
                onClick = onUndo,
                enabled = state.undoStack.isNotEmpty(),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("action_undo_button"),
            ) {
                Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Undo", style = MaterialTheme.typography.labelSmall, maxLines = 1)
            }
            FilledTonalButton(
                onClick = { onMove(MoveDirection.SHAKE) },
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("action_shake_button"),
            ) {
                Icon(Icons.Rounded.Vibration, contentDescription = null, tint = PulseCoral, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Shake", style = MaterialTheme.typography.labelSmall, maxLines = 1)
            }
            Button(
                onClick = onLogTop,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MintLock,
                    contentColor = ObsidianCanvas,
                ),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                modifier = Modifier
                    .weight(1.2f)
                    .heightIn(min = 48.dp)
                    .testTag("action_log_top_button"),
            ) {
                Icon(Icons.Rounded.AddCircleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (state.confidence == ConfidenceLevel.EXACT) "Log ${state.orientation.top}" else "Log ?",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                )
            }
            IconButton(
                onClick = onReset,
                modifier = Modifier
                    .background(SlateSurfaceElevated, RoundedCornerShape(12.dp))
                    .border(1.dp, HairlineBorder, RoundedCornerShape(12.dp))
                    .testTag("action_reset_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = stringResource(R.string.action_reset),
                    tint = MutedSteel,
                )
            }
        }
    }
}

@Composable
private fun MoveDeckButton(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = SlateSurfaceElevated,
        border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
        modifier = modifier
            .heightIn(min = 54.dp)
            .testTag(testTag),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun StatusDotPill(
    label: String,
    color: Color,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .background(color.copy(alpha = 0.14f), RoundedCornerShape(999.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .background(color, CircleShape),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
        )
    }
}
