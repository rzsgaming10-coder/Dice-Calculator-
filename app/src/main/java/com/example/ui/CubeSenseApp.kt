package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.model.DiceOrientation
import com.example.model.TrackingSource
import com.example.sensor.DeviceMotionTracker
import com.example.ui.screens.HistorySettingsScreen
import com.example.ui.screens.NetCalculatorScreen
import com.example.ui.screens.TrackerScreen
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MintLock
import com.example.ui.theme.MutedSteel
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceElevated

private data class NavItem(
    val destination: AppDestination,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val navItems = listOf(
    NavItem(
        destination = AppDestination.TRACKER,
        labelRes = R.string.nav_tracker,
        selectedIcon = Icons.Rounded.ViewInAr,
        unselectedIcon = Icons.Outlined.ViewInAr,
        testTag = "nav_tracker",
    ),
    NavItem(
        destination = AppDestination.CALCULATOR,
        labelRes = R.string.nav_calculator,
        selectedIcon = Icons.Rounded.Calculate,
        unselectedIcon = Icons.Outlined.Calculate,
        testTag = "nav_calculator",
    ),
    NavItem(
        destination = AppDestination.LOG,
        labelRes = R.string.nav_history,
        selectedIcon = Icons.Rounded.History,
        unselectedIcon = Icons.Outlined.History,
        testTag = "nav_log",
    ),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CubeSenseApp(
    viewModel: CubeSenseViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val currentPrefs by rememberUpdatedState(state.prefs)

    // Back gesture from secondary tabs returns to Tracker
    BackHandler(enabled = state.currentTab != AppDestination.TRACKER) {
        viewModel.selectTab(AppDestination.TRACKER)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.setCameraPermission(granted)
    }

    // Check existing camera permission on launch and auto-request once so camera turns on immediately
    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA,
        ) == PackageManager.PERMISSION_GRANTED
        viewModel.setCameraPermission(granted)
        if (!granted) {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // Real device accelerometer + gyroscope tracker
    val motionTracker = remember {
        DeviceMotionTracker(
            context = context,
            sensitivityProvider = { currentPrefs.sensitivity },
            onTelemetry = { telemetry -> viewModel.updateImuTelemetry(telemetry) },
            onMotionTrigger = { dir, strength ->
                viewModel.applyMove(dir, TrackingSource.IMU, strength)
                if (currentPrefs.hapticsEnabled) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
            },
        )
    }

    DisposableEffect(motionTracker) {
        motionTracker.start()
        onDispose { motionTracker.stop() }
    }

    fun triggerMoveWithHaptic(
        direction: com.example.model.MoveDirection,
        source: TrackingSource,
        intensity: Float = 1f,
    ) {
        viewModel.applyMove(direction, source, intensity)
        if (state.prefs.hapticsEnabled) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianCanvas),
    ) {
        val isExpanded = maxWidth >= 700.dp

        Scaffold(
            containerColor = ObsidianCanvas,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!isExpanded) {
                    NavigationBar(
                        containerColor = SlateSurface,
                        tonalElevation = 0.dp,
                    ) {
                        navItems.forEach { item ->
                            val selected = state.currentTab == item.destination
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.destination) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes),
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(item.labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ElectricCyan,
                                    selectedTextColor = ElectricCyan,
                                    indicatorColor = ElectricCyan.copy(alpha = 0.16f),
                                    unselectedIconColor = MutedSteel,
                                    unselectedTextColor = MutedSteel,
                                ),
                                modifier = Modifier.testTag(item.testTag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (isExpanded) {
                    NavigationRail(
                        containerColor = SlateSurface,
                        modifier = Modifier.fillMaxHeight(),
                    ) {
                        Spacer(modifier = Modifier.height(16.dp))
                        navItems.forEach { item ->
                            val selected = state.currentTab == item.destination
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.destination) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes),
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(item.labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ElectricCyan,
                                    selectedTextColor = ElectricCyan,
                                    indicatorColor = ElectricCyan.copy(alpha = 0.16f),
                                    unselectedIconColor = MutedSteel,
                                    unselectedTextColor = MutedSteel,
                                ),
                                modifier = Modifier.testTag(item.testTag),
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    val contentModifier = Modifier
                        .fillMaxHeight()
                        .widthIn(max = 640.dp)
                        .fillMaxWidth()

                    when (state.currentTab) {
                        AppDestination.TRACKER -> TrackerScreen(
                            state = state,
                            onRequestCameraPermission = {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            },
                            onSwitchCamera = viewModel::toggleCameraFacing,
                            onToggleTorch = viewModel::toggleTorch,
                            onOpticalTelemetry = viewModel::updateOpticalTelemetry,
                            onCameraMotionTrigger = { dir, strength ->
                                triggerMoveWithHaptic(dir, TrackingSource.CAMERA, strength)
                            },
                            onLockOpenDie = viewModel::captureOpenDieBaseline,
                            onReleaseMug = viewModel::clearMugBaseline,
                            onToggleMiniCube = viewModel::toggleMiniCubeMode,
                            onMove = { dir -> triggerMoveWithHaptic(dir, TrackingSource.MANUAL) },
                            onUndo = viewModel::undoLastMove,
                            onReset = viewModel::resetOrientation,
                            onLogTop = {
                                viewModel.logCurrentTopRoll()
                                if (state.prefs.hapticsEnabled) {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                            },
                            onOpenCalibration = viewModel::openCalibrationSheet,
                            onToggleXray = { viewModel.setXrayEnabled(!state.prefs.xrayEnabled) },
                            onToggleBoxShell = { viewModel.setBoxShellEnabled(!state.prefs.boxShellEnabled) },
                            onToggleAutoTrack = { viewModel.setAutoTrackEnabled(!state.prefs.autoTrackEnabled) },
                            modifier = contentModifier,
                        )

                        AppDestination.CALCULATOR -> NetCalculatorScreen(
                            state = state,
                            onSelectHandedness = viewModel::setHandedness,
                            onSelectCalcTop = viewModel::updateCalcTop,
                            onSelectCalcFront = viewModel::updateCalcFront,
                            onApplySolved = { top, front ->
                                viewModel.setOrientationFromTopFront(top, front)
                                viewModel.selectTab(AppDestination.TRACKER)
                            },
                            onAdjustDiceCount = viewModel::adjustMultiDiceCount,
                            onAdjustTargetSum = viewModel::adjustTargetSum,
                            onAddScore = viewModel::addScoreToTotal,
                            onResetTotal = viewModel::resetRunningTotal,
                            modifier = contentModifier,
                        )

                        AppDestination.LOG -> HistorySettingsScreen(
                            state = state,
                            onSelectMotionSource = viewModel::setMotionSource,
                            onSensitivityChange = viewModel::setSensitivity,
                            onCoverThresholdChange = viewModel::setCoverThreshold,
                            onHapticsChange = viewModel::setHapticsEnabled,
                            onClearLogs = viewModel::clearLogs,
                            modifier = contentModifier,
                        )
                    }
                }
            }
        }

        // Calibration Bottom Sheet
        if (state.showCalibrationSheet) {
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = viewModel::dismissCalibrationSheet,
                sheetState = sheetState,
                containerColor = SlateSurface,
            ) {
                CalibrationSheetContent(
                    state = state,
                    onSelectTop = viewModel::updateCalcTop,
                    onSelectFront = viewModel::updateCalcFront,
                    onApply = {
                        viewModel.setOrientationFromTopFront(
                            top = state.calcTopSelection,
                            front = state.calcFrontSelection,
                        )
                    },
                    onDismiss = viewModel::dismissCalibrationSheet,
                )
            }
        }
    }
}

@Composable
private fun CalibrationSheetContent(
    state: CubeSenseUiState,
    onSelectTop: (Int) -> Unit,
    onSelectFront: (Int) -> Unit,
    onApply: () -> Unit,
    onDismiss: () -> Unit,
) {
    val solved = DiceOrientation.fromTopAndFront(
        top = state.calcTopSelection,
        front = state.calcFrontSelection,
        handedness = state.prefs.handedness,
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Calibrate Starting Faces",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = "Set the die's visible TOP and FRONT faces before covering it with a box. All 4 hidden sides lock automatically (${state.prefs.handedness.shortLabel}).",
            style = MaterialTheme.typography.bodySmall,
            color = MutedSteel,
        )

        Text("TOP FACE", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
        SheetFaceRow(
            selected = state.calcTopSelection,
            disabled = emptySet(),
            accent = ElectricCyan,
            onSelect = onSelectTop,
        )

        Text("FRONT FACE", style = MaterialTheme.typography.labelMedium, color = MintLock)
        SheetFaceRow(
            selected = state.calcFrontSelection,
            disabled = setOf(state.calcTopSelection, 7 - state.calcTopSelection),
            accent = MintLock,
            onSelect = onSelectFront,
        )

        if (solved != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SlateSurfaceElevated, RoundedCornerShape(14.dp))
                    .border(1.dp, HairlineBorder, RoundedCornerShape(14.dp))
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                Text("BOT ${solved.bottom}", style = MaterialTheme.typography.labelMedium, color = MutedSteel)
                Text("BACK ${solved.back}", style = MaterialTheme.typography.labelMedium, color = MutedSteel)
                Text("LEFT ${solved.left}", style = MaterialTheme.typography.labelMedium, color = MutedSteel)
                Text("RIGHT ${solved.right}", style = MaterialTheme.typography.labelMedium, color = MutedSteel)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = SlateSurfaceElevated,
                    contentColor = MutedSteel,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp),
            ) {
                Text("Cancel")
            }
            Button(
                onClick = onApply,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricCyan,
                    contentColor = ObsidianCanvas,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1.6f)
                    .heightIn(min = 48.dp)
                    .testTag("sheet_apply_calibration"),
            ) {
                Text("Lock 6 Faces", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun SheetFaceRow(
    selected: Int,
    disabled: Set<Int>,
    accent: androidx.compose.ui.graphics.Color,
    onSelect: (Int) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        for (face in 1..6) {
            val isDisabled = face in disabled
            val isSelected = face == selected
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        when {
                            isSelected -> accent.copy(alpha = 0.22f)
                            isDisabled -> ObsidianCanvas.copy(alpha = 0.45f)
                            else -> SlateSurfaceElevated
                        },
                    )
                    .border(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) accent else HairlineBorder,
                        shape = RoundedCornerShape(12.dp),
                    )
                    .clickable(enabled = !isDisabled) { onSelect(face) },
            ) {
                Text(
                    text = "$face",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = when {
                        isSelected -> accent
                        isDisabled -> MutedSteel.copy(alpha = 0.3f)
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                )
            }
        }
    }
}
