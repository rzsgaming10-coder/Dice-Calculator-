package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.PreferencesStore
import com.example.data.UserPreferences
import com.example.model.ConfidenceLevel
import com.example.model.DiceOrientation
import com.example.model.DieHandedness
import com.example.model.ImuTelemetry
import com.example.model.LoggedRoll
import com.example.model.MotionSourceSetting
import com.example.model.MoveDirection
import com.example.model.MovementEvent
import com.example.model.OpticalTelemetry
import com.example.model.TrackingSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppDestination {
    TRACKER,
    CALCULATOR,
    LOG,
}

data class CubeSenseUiState(
    val currentTab: AppDestination = AppDestination.TRACKER,
    val orientation: DiceOrientation = DiceOrientation.default(DieHandedness.RIGHT_HANDED),
    val confidence: ConfidenceLevel = ConfidenceLevel.EXACT,
    val lastMove: MoveDirection? = null,
    val moveNonce: Int = 0,
    val undoStack: List<Pair<DiceOrientation, ConfidenceLevel>> = emptyList(),
    val movementLog: List<MovementEvent> = emptyList(),
    val loggedRolls: List<LoggedRoll> = emptyList(),
    val optical: OpticalTelemetry = OpticalTelemetry(),
    val imu: ImuTelemetry = ImuTelemetry(),
    val prefs: UserPreferences = UserPreferences(),
    val hasCameraPermission: Boolean = false,
    val useFrontCamera: Boolean = false,
    val torchEnabled: Boolean = false,
    val showCalibrationSheet: Boolean = false,
    val calcTopSelection: Int = 1,
    val calcFrontSelection: Int = 2,
    val multiDiceCount: Int = 2,
    val targetSum: Int = 7,
    val runningTotal: Int = 0,
    val baselineRequestNonce: Int = 0,
    val clearBaselineNonce: Int = 0,
    val miniCubeMode: Boolean = true,
) {
    val activeMotionEnergy: Float
        get() = when (prefs.motionSource) {
            MotionSourceSetting.CAMERA_ONLY -> optical.motionEnergy
            MotionSourceSetting.SENSORS_ONLY -> imu.motionMagnitude
            MotionSourceSetting.BOTH -> maxOf(optical.motionEnergy, imu.motionMagnitude)
        }

    val rollCounts: Map<Int, Int>
        get() {
            val map = mutableMapOf(1 to 0, 2 to 0, 3 to 0, 4 to 0, 5 to 0, 6 to 0)
            for (r in loggedRolls) {
                map[r.face] = (map[r.face] ?: 0) + 1
            }
            return map
        }

    val averageRoll: Double
        get() = if (loggedRolls.isEmpty()) 0.0 else loggedRolls.map { it.face }.average()

    val highestRoll: Int
        get() = loggedRolls.maxOfOrNull { it.face } ?: 0
}

class CubeSenseViewModel(application: Application) : AndroidViewModel(application) {

    private val preferencesStore = PreferencesStore(application.applicationContext)
    private val _uiState = MutableStateFlow(CubeSenseUiState())
    val uiState: StateFlow<CubeSenseUiState> = _uiState.asStateFlow()

    private var nextEventId = 1L

    init {
        viewModelScope.launch {
            preferencesStore.preferences.collect { prefs ->
                _uiState.update { state ->
                    val handednessChanged = prefs.handedness != state.prefs.handedness
                    val newOrientation = if (handednessChanged) {
                        DiceOrientation.fromTopAndFront(
                            top = state.orientation.top,
                            front = if (state.orientation.front != state.orientation.top &&
                                state.orientation.front + state.orientation.top != 7
                            ) state.orientation.front else DiceOrientation.validAdjacentFaces(state.orientation.top).first(),
                            handedness = prefs.handedness,
                        ) ?: DiceOrientation.default(prefs.handedness)
                    } else {
                        state.orientation
                    }
                    state.copy(prefs = prefs, orientation = newOrientation)
                }
            }
        }
    }

    fun selectTab(tab: AppDestination) {
        _uiState.update { it.copy(currentTab = tab) }
    }

    fun setCameraPermission(granted: Boolean) {
        _uiState.update { it.copy(hasCameraPermission = granted) }
    }

    fun toggleCameraFacing() {
        _uiState.update { it.copy(useFrontCamera = !it.useFrontCamera, torchEnabled = false) }
    }

    fun toggleTorch() {
        _uiState.update { state ->
            if (state.useFrontCamera) state else state.copy(torchEnabled = !state.torchEnabled)
        }
    }

    fun updateOpticalTelemetry(telemetry: OpticalTelemetry) {
        _uiState.update { it.copy(optical = telemetry) }
    }

    fun updateImuTelemetry(telemetry: ImuTelemetry) {
        _uiState.update { it.copy(imu = telemetry) }
    }

    fun captureOpenDieBaseline() {
        _uiState.update { it.copy(baselineRequestNonce = it.baselineRequestNonce + 1) }
    }

    fun clearMugBaseline() {
        _uiState.update { it.copy(clearBaselineNonce = it.clearBaselineNonce + 1) }
    }

    fun toggleMiniCubeMode() {
        _uiState.update { it.copy(miniCubeMode = !it.miniCubeMode) }
    }

    fun openCalibrationSheet() {
        _uiState.update { state ->
            state.copy(
                showCalibrationSheet = true,
                calcTopSelection = state.orientation.top,
                calcFrontSelection = state.orientation.front,
            )
        }
    }

    fun dismissCalibrationSheet() {
        _uiState.update { it.copy(showCalibrationSheet = false) }
    }

    fun setOrientationFromTopFront(top: Int, front: Int) {
        val state = _uiState.value
        val solved = DiceOrientation.fromTopAndFront(top, front, state.prefs.handedness) ?: return
        val event = MovementEvent(
            id = nextEventId++,
            timestampMs = System.currentTimeMillis(),
            move = MoveDirection.SPIN_CW,
            source = TrackingSource.CALIBRATION,
            confidence = ConfidenceLevel.EXACT,
            before = state.orientation,
            after = solved,
            intensity = 0f,
            boxCovered = state.optical.boxCovered,
        )
        _uiState.update {
            it.copy(
                orientation = solved,
                confidence = ConfidenceLevel.EXACT,
                lastMove = null,
                moveNonce = it.moveNonce + 1,
                undoStack = (it.undoStack + (state.orientation to state.confidence)).takeLast(30),
                movementLog = (listOf(event) + it.movementLog).take(80),
                showCalibrationSheet = false,
                calcTopSelection = top,
                calcFrontSelection = front,
            )
        }
    }

    fun applyMove(
        direction: MoveDirection,
        source: TrackingSource = TrackingSource.MANUAL,
        intensity: Float = 1f,
    ) {
        val state = _uiState.value
        // Gate automatic motion events by Auto-Track toggle and active motion source
        if (source == TrackingSource.CAMERA &&
            (!state.prefs.autoTrackEnabled || state.prefs.motionSource == MotionSourceSetting.SENSORS_ONLY)
        ) return
        if (source == TrackingSource.IMU &&
            (!state.prefs.autoTrackEnabled || state.prefs.motionSource == MotionSourceSetting.CAMERA_ONLY)
        ) return

        val before = state.orientation
        val after = before.applyMove(direction)
        val newConfidence = if (direction == MoveDirection.SHAKE) {
            ConfidenceLevel.UNCERTAIN
        } else {
            state.confidence
        }

        val event = MovementEvent(
            id = nextEventId++,
            timestampMs = System.currentTimeMillis(),
            move = direction,
            source = source,
            confidence = newConfidence,
            before = before,
            after = after,
            intensity = intensity.coerceIn(0f, 1f),
            boxCovered = state.optical.boxCovered,
        )

        _uiState.update {
            it.copy(
                orientation = after,
                confidence = newConfidence,
                lastMove = direction,
                moveNonce = it.moveNonce + 1,
                undoStack = (it.undoStack + (before to state.confidence)).takeLast(30),
                movementLog = (listOf(event) + it.movementLog).take(80),
            )
        }
    }

    fun undoLastMove() {
        _uiState.update { state ->
            val previous = state.undoStack.lastOrNull() ?: return@update state
            state.copy(
                orientation = previous.first,
                confidence = previous.second,
                undoStack = state.undoStack.dropLast(1),
                movementLog = if (state.movementLog.isNotEmpty()) state.movementLog.drop(1) else emptyList(),
                moveNonce = state.moveNonce + 1,
                lastMove = null,
            )
        }
    }

    fun resetOrientation() {
        val state = _uiState.value
        val def = DiceOrientation.default(state.prefs.handedness)
        _uiState.update {
            it.copy(
                orientation = def,
                confidence = ConfidenceLevel.EXACT,
                lastMove = null,
                moveNonce = it.moveNonce + 1,
                undoStack = emptyList(),
            )
        }
    }

    fun logCurrentTopRoll() {
        val state = _uiState.value
        val roll = LoggedRoll(
            id = nextEventId++,
            timestampMs = System.currentTimeMillis(),
            face = state.orientation.top,
            confidence = state.confidence,
            boxCovered = state.optical.boxCovered,
        )
        _uiState.update {
            it.copy(
                loggedRolls = (listOf(roll) + it.loggedRolls).take(120),
                runningTotal = it.runningTotal + roll.face,
            )
        }
    }

    fun addScoreToTotal(value: Int) {
        _uiState.update { it.copy(runningTotal = (it.runningTotal + value).coerceAtLeast(0)) }
    }

    fun resetRunningTotal() {
        _uiState.update { it.copy(runningTotal = 0) }
    }

    fun clearLogs() {
        _uiState.update { it.copy(movementLog = emptyList(), loggedRolls = emptyList(), runningTotal = 0) }
    }

    fun updateCalcTop(top: Int) {
        _uiState.update { state ->
            val validFronts = DiceOrientation.validAdjacentFaces(top)
            val newFront = if (state.calcFrontSelection in validFronts) {
                state.calcFrontSelection
            } else {
                validFronts.first()
            }
            state.copy(calcTopSelection = top, calcFrontSelection = newFront)
        }
    }

    fun updateCalcFront(front: Int) {
        _uiState.update { state ->
            if (front != state.calcTopSelection && front + state.calcTopSelection != 7) {
                state.copy(calcFrontSelection = front)
            } else {
                state
            }
        }
    }

    fun adjustMultiDiceCount(delta: Int) {
        _uiState.update { state ->
            val count = (state.multiDiceCount + delta).coerceIn(1, 6)
            val clampedTarget = state.targetSum.coerceIn(count, count * 6)
            state.copy(multiDiceCount = count, targetSum = clampedTarget)
        }
    }

    fun adjustTargetSum(delta: Int) {
        _uiState.update { state ->
            val target = (state.targetSum + delta).coerceIn(state.multiDiceCount, state.multiDiceCount * 6)
            state.copy(targetSum = target)
        }
    }

    fun setHandedness(handedness: DieHandedness) {
        viewModelScope.launch { preferencesStore.setHandedness(handedness) }
    }

    fun setMotionSource(source: MotionSourceSetting) {
        viewModelScope.launch { preferencesStore.setMotionSource(source) }
    }

    fun setSensitivity(value: Float) {
        viewModelScope.launch { preferencesStore.setSensitivity(value) }
    }

    fun setCoverThreshold(value: Float) {
        viewModelScope.launch { preferencesStore.setCoverThreshold(value) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesStore.setHapticsEnabled(enabled) }
    }

    fun setXrayEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesStore.setXrayEnabled(enabled) }
    }

    fun setBoxShellEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesStore.setBoxShellEnabled(enabled) }
    }

    fun setAutoTrackEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesStore.setAutoTrackEnabled(enabled) }
    }
}
