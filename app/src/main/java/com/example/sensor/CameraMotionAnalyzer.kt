package com.example.sensor

import android.os.SystemClock
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.example.model.MoveDirection
import com.example.model.OpticalTelemetry
import kotlin.math.abs
import kotlin.math.hypot

/**
 * Dual-mode real-time CameraX analyzer built for BOTH setups:
 * 1) Table View (camera watches die covered by a mug/cup): captures an open-die baseline
 *    of the center ROI, automatically detects when a mug covers the die, tracks the mug's
 *    live centroid (cx, cy), breadcrumb trail, velocity vector (UP/DOWN/LEFT/RIGHT), and
 *    rapid shake impulses.
 * 2) Under-Mug View (mug covers the phone lens): detects luminance drop and flags
 *    lens-covered mode so phone accelerometer & gyroscope take over cleanly.
 */
class CameraMotionAnalyzer(
    private val isFrontCamera: () -> Boolean,
    private val sensitivityProvider: () -> Float,
    private val coverThresholdProvider: () -> Float,
    private val baselineRequestNonceProvider: () -> Int,
    private val clearBaselineNonceProvider: () -> Int,
    private val onTelemetry: (OpticalTelemetry) -> Unit,
    private val onMotionTrigger: (MoveDirection, Float) -> Unit,
) : ImageAnalysis.Analyzer {

    companion object {
        private const val GRID_COLS = 8
        private const val GRID_ROWS = 6
        private const val GRID_SIZE = GRID_COLS * GRID_ROWS
        private const val TRIGGER_COOLDOWN_MS = 580L
        private const val TELEMETRY_INTERVAL_MS = 50L
        private const val DARK_PIXEL_LUMA = 40
        private const val MAX_TRAIL_POINTS = 16
        private const val MUG_ROI_DIFF_THRESHOLD = 28f // mean luma shift in center ROI
    }

    private var previousGrid: FloatArray? = null
    private var baselineGrid: FloatArray? = null
    private var lastBaselineNonce = 0
    private var lastClearNonce = 0

    private var trackedX = 0.5f
    private var trackedY = 0.5f
    private var prevTrackedX = 0.5f
    private var prevTrackedY = 0.5f
    private var hasPrevTrack = false
    private val trail = ArrayDeque<Pair<Float, Float>>()

    private var lastTriggerMs = 0L
    private var lastEmitMs = 0L
    private var highEnergyFrames = 0
    private var mugSettledFrames = 0
    private var mugLocked = false

    private var smoothedEnergy = 0f
    private var smoothedVecX = 0f
    private var smoothedVecY = 0f

    override fun analyze(image: ImageProxy) {
        try {
            val now = SystemClock.elapsedRealtime()
            val plane = image.planes.firstOrNull() ?: return
            val buffer = plane.buffer
            val rowStride = plane.rowStride
            val pixelStride = plane.pixelStride
            val width = image.width
            val height = image.height
            if (width <= 0 || height <= 0) return

            val currentGrid = FloatArray(GRID_SIZE)
            val counts = IntArray(GRID_SIZE)

            var totalLuma = 0L
            var totalSamples = 0
            var darkSamples = 0

            val stepX = (width / 32).coerceAtLeast(1)
            val stepY = (height / 24).coerceAtLeast(1)
            val rotation = image.imageInfo.rotationDegrees
            val mirrored = isFrontCamera()

            var y = 0
            while (y < height) {
                val rowOffset = y * rowStride
                var x = 0
                while (x < width) {
                    val idx = rowOffset + x * pixelStride
                    if (idx < buffer.limit()) {
                        val luma = buffer.get(idx).toInt() and 0xFF
                        totalLuma += luma
                        totalSamples++
                        if (luma < DARK_PIXEL_LUMA) darkSamples++

                        val nx = x.toFloat() / width
                        val ny = y.toFloat() / height
                        val (rx, ry) = rotateNormalized(nx, ny, rotation)
                        val fx = if (mirrored) 1f - rx else rx
                        val col = (fx * GRID_COLS).toInt().coerceIn(0, GRID_COLS - 1)
                        val row = (ry * GRID_ROWS).toInt().coerceIn(0, GRID_ROWS - 1)
                        val cellIdx = row * GRID_COLS + col
                        currentGrid[cellIdx] += luma
                        counts[cellIdx]++
                    }
                    x += stepX
                }
                y += stepY
            }

            if (totalSamples == 0) return

            for (i in 0 until GRID_SIZE) {
                if (counts[i] > 0) {
                    currentGrid[i] /= counts[i].toFloat()
                }
            }

            // Handle capture/clear baseline commands from UI thread
            val reqClear = clearBaselineNonceProvider()
            if (reqClear != lastClearNonce) {
                lastClearNonce = reqClear
                baselineGrid = null
                mugLocked = false
                mugSettledFrames = 0
                trail.clear()
            }

            val reqCapture = baselineRequestNonceProvider()
            if (reqCapture != lastBaselineNonce) {
                lastBaselineNonce = reqCapture
                baselineGrid = currentGrid.copyOf()
                mugLocked = false
                mugSettledFrames = 0
                trail.clear()
            }

            val meanLuma = totalLuma.toFloat() / totalSamples
            val darkRatio = darkSamples.toFloat() / totalSamples
            val coverThresholdLuma = coverThresholdProvider().coerceIn(0.08f, 0.55f) * 255f
            val lensCovered = meanLuma < coverThresholdLuma || darkRatio > 0.78f

            // Check center ROI (cols 2..5, rows 1..4) against open-die baseline to detect mug cover
            var roiDiffSum = 0f
            var roiCells = 0
            val base = baselineGrid
            if (base != null) {
                for (row in 1..4) {
                    for (col in 2..5) {
                        val idx = row * GRID_COLS + col
                        roiDiffSum += abs(currentGrid[idx] - base[idx])
                        roiCells++
                    }
                }
            }
            val roiMeanDiff = if (roiCells > 0) roiDiffSum / roiCells else 0f
            val roiScore = (roiMeanDiff / 60f).coerceIn(0f, 1f)

            // Frame-to-frame motion energy and active object centroid (mug/hand/box)
            val prev = previousGrid
            var frameEnergy = 0f
            var weightSum = 0f
            var cx = 0f
            var cy = 0f
            val cellEnergies = FloatArray(GRID_SIZE)

            if (prev != null) {
                for (row in 0 until GRID_ROWS) {
                    for (col in 0 until GRID_COLS) {
                        val i = row * GRID_COLS + col
                        val diff = abs(currentGrid[i] - prev[i])
                        val energy = (diff / 52f).coerceIn(0f, 1f)
                        cellEnergies[i] = energy
                        frameEnergy += energy
                        if (energy > 0.10f) {
                            val cellX = (col + 0.5f) / GRID_COLS
                            val cellY = (row + 0.5f) / GRID_ROWS
                            cx += cellX * energy
                            cy += cellY * energy
                            weightSum += energy
                        }
                    }
                }
                frameEnergy = (frameEnergy / GRID_SIZE * 3.1f).coerceIn(0f, 1f)
            }

            // Detect mug placement once ROI shifts strongly and settles down
            if (base != null && !lensCovered) {
                if (roiMeanDiff >= MUG_ROI_DIFF_THRESHOLD && frameEnergy < 0.35f) {
                    mugSettledFrames++
                    if (mugSettledFrames >= 4) mugLocked = true
                } else if (roiMeanDiff < MUG_ROI_DIFF_THRESHOLD * 0.6f) {
                    mugSettledFrames = 0
                    mugLocked = false
                }
            }

            var rawVecX = 0f
            var rawVecY = 0f
            if (weightSum > 0.30f) {
                val curX = (cx / weightSum).coerceIn(0.05f, 0.95f)
                val curY = (cy / weightSum).coerceIn(0.05f, 0.95f)
                trackedX = trackedX * 0.4f + curX * 0.6f
                trackedY = trackedY * 0.4f + curY * 0.6f

                if (hasPrevTrack) {
                    rawVecX = ((curX - prevTrackedX) * 5.2f).coerceIn(-1f, 1f)
                    rawVecY = ((curY - prevTrackedY) * 5.2f).coerceIn(-1f, 1f)
                }
                prevTrackedX = curX
                prevTrackedY = curY
                hasPrevTrack = true

                trail.addLast(trackedX to trackedY)
                while (trail.size > MAX_TRAIL_POINTS) trail.removeFirst()
            } else {
                hasPrevTrack = false
                // Slowly fade out trail when scene is completely still
                if (trail.isNotEmpty() && now - lastEmitMs > 120L) {
                    trail.removeFirst()
                }
            }

            previousGrid = currentGrid

            smoothedEnergy = smoothedEnergy * 0.50f + frameEnergy * 0.50f
            smoothedVecX = smoothedVecX * 0.45f + rawVecX * 0.55f
            smoothedVecY = smoothedVecY * 0.45f + rawVecY * 0.55f

            val sensitivity = sensitivityProvider().coerceIn(0.1f, 1.0f)
            val moveThreshold = 0.44f - sensitivity * 0.28f
            val shakeThreshold = 0.78f - sensitivity * 0.24f

            var detectedDir: MoveDirection? = null
            if (smoothedEnergy >= shakeThreshold) {
                highEnergyFrames++
            } else {
                highEnergyFrames = 0
            }

            if (now - lastTriggerMs >= TRIGGER_COOLDOWN_MS) {
                if (highEnergyFrames >= 3) {
                    detectedDir = MoveDirection.SHAKE
                    lastTriggerMs = now
                    highEnergyFrames = 0
                    onMotionTrigger(MoveDirection.SHAKE, smoothedEnergy)
                } else if (smoothedEnergy >= moveThreshold) {
                    val mag = hypot(smoothedVecX, smoothedVecY)
                    if (mag >= 0.22f) {
                        detectedDir = if (abs(smoothedVecX) >= abs(smoothedVecY)) {
                            if (smoothedVecX > 0f) MoveDirection.ROLL_RIGHT else MoveDirection.ROLL_LEFT
                        } else {
                            if (smoothedVecY > 0f) MoveDirection.FLIP_DOWN else MoveDirection.FLIP_UP
                        }
                        lastTriggerMs = now
                        onMotionTrigger(detectedDir, smoothedEnergy)
                    }
                }
            }

            if (now - lastEmitMs >= TELEMETRY_INTERVAL_MS || detectedDir != null) {
                lastEmitMs = now
                onTelemetry(
                    OpticalTelemetry(
                        cameraReady = true,
                        meanLuminance = meanLuma,
                        darkPixelRatio = darkRatio,
                        lensCovered = lensCovered,
                        mugDetected = mugLocked,
                        boxCovered = lensCovered || mugLocked,
                        roiChangeScore = roiScore,
                        baselineLocked = base != null,
                        centroidX = trackedX,
                        centroidY = trackedY,
                        motionEnergy = smoothedEnergy,
                        vectorX = smoothedVecX,
                        vectorY = smoothedVecY,
                        cellEnergy = cellEnergies.toList(),
                        trailPoints = trail.toList(),
                        lastDetectedDirection = detectedDir,
                    ),
                )
            }
        } finally {
            image.close()
        }
    }

    private fun rotateNormalized(x: Float, y: Float, rotationDegrees: Int): Pair<Float, Float> {
        return when ((rotationDegrees % 360 + 360) % 360) {
            90 -> Pair(1f - y, x)
            180 -> Pair(1f - x, 1f - y)
            270 -> Pair(y, 1f - x)
            else -> Pair(x, y)
        }
    }
}
