package com.example.ui.components

import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.model.MoveDirection
import com.example.model.OpticalTelemetry
import com.example.sensor.CameraMotionAnalyzer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MintLock
import com.example.ui.theme.PulseCoral
import com.example.ui.theme.SignalAmber
import java.util.concurrent.Executors
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

@Composable
fun LiveCameraFeed(
    useFrontCamera: Boolean,
    torchEnabled: Boolean,
    sensitivity: Float,
    coverThreshold: Float,
    baselineRequestNonce: Int,
    clearBaselineNonce: Int,
    onTelemetry: (OpticalTelemetry) -> Unit,
    onMotionTrigger: (MoveDirection, Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentSensitivity by rememberUpdatedState(sensitivity)
    val currentCoverThreshold by rememberUpdatedState(coverThreshold)
    val currentIsFront by rememberUpdatedState(useFrontCamera)
    val currentBaselineNonce by rememberUpdatedState(baselineRequestNonce)
    val currentClearNonce by rememberUpdatedState(clearBaselineNonce)
    val currentOnTelemetry by rememberUpdatedState(onTelemetry)
    val currentOnTrigger by rememberUpdatedState(onMotionTrigger)

    val previewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }

    LaunchedEffect(boundCamera, torchEnabled, useFrontCamera) {
        runCatching {
            if (!useFrontCamera && boundCamera?.cameraInfo?.hasFlashUnit() == true) {
                boundCamera?.cameraControl?.enableTorch(torchEnabled)
            }
        }
    }

    DisposableEffect(lifecycleOwner, useFrontCamera) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        val listener = Runnable {
            runCatching {
                val cameraProvider = providerFuture.get()
                cameraProvider.unbindAll()

                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }

                val analyzer = CameraMotionAnalyzer(
                    isFrontCamera = { currentIsFront },
                    sensitivityProvider = { currentSensitivity },
                    coverThresholdProvider = { currentCoverThreshold },
                    baselineRequestNonceProvider = { currentBaselineNonce },
                    clearBaselineNonceProvider = { currentClearNonce },
                    onTelemetry = { telemetry ->
                        ContextCompat.getMainExecutor(context).execute {
                            currentOnTelemetry(telemetry)
                        }
                    },
                    onMotionTrigger = { dir, strength ->
                        ContextCompat.getMainExecutor(context).execute {
                            currentOnTrigger(dir, strength)
                        }
                    },
                )

                val imageAnalysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_YUV_420_888)
                    .build()
                    .also {
                        it.setAnalyzer(analysisExecutor, analyzer)
                    }

                val selector = if (useFrontCamera) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }

                boundCamera = cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    selector,
                    preview,
                    imageAnalysis,
                )
            }
        }
        providerFuture.addListener(listener, ContextCompat.getMainExecutor(context))

        onDispose {
            runCatching {
                if (providerFuture.isDone) {
                    providerFuture.get().unbindAll()
                }
            }
            boundCamera = null
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            analysisExecutor.shutdown()
        }
    }

    Box(modifier = modifier) {
        AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize(),
        )
    }
}

/**
 * Draws crystal-clear optical-flow HUD right over the live mobile camera:
 * - Center ROI zone for locking the open die before covering with a mug
 * - Live moving mug centroid ring & glowing breadcrumb trail
 * - Minimal subtle corner ticks & flow direction vector arrow
 */
@Composable
fun OpticalMotionHudOverlay(
    optical: OpticalTelemetry,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val cols = 8
        val rows = 6
        val cellW = size.width / cols
        val cellH = size.height / rows

        // Very light motion cells so the real mobile camera remains completely clear
        if (optical.cellEnergy.size >= cols * rows) {
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    val e = optical.cellEnergy[r * cols + c]
                    if (e > 0.14f) {
                        val color = when {
                            e > 0.68f -> PulseCoral.copy(alpha = (e * 0.18f).coerceAtMost(0.22f))
                            optical.boxCovered -> SignalAmber.copy(alpha = (e * 0.18f).coerceAtMost(0.22f))
                            else -> ElectricCyan.copy(alpha = (e * 0.16f).coerceAtMost(0.20f))
                        }
                        drawRect(
                            color = color,
                            topLeft = Offset(c * cellW + 3f, r * cellH + 3f),
                            size = Size(cellW - 6f, cellH - 6f),
                        )
                    }
                }
            }
        }

        // Center ROI frame (corresponds to cols 2..5, rows 1..4 in analyzer!)
        val roiColor = when {
            optical.mugDetected -> SignalAmber
            optical.lensCovered -> PulseCoral
            optical.baselineLocked -> MintLock
            else -> ElectricCyan.copy(alpha = 0.68f)
        }
        val roiLeft = size.width * (2f / cols)
        val roiTop = size.height * (1f / rows)
        val roiWidth = size.width * (4f / cols)
        val roiHeight = size.height * (4f / rows)
        drawRoundRect(
            color = roiColor.copy(alpha = if (optical.mugDetected || optical.baselineLocked) 0.85f else 0.45f),
            topLeft = Offset(roiLeft, roiTop),
            size = Size(roiWidth, roiHeight),
            cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
            style = Stroke(
                width = if (optical.mugDetected) 2.2.dp.toPx() else 1.4.dp.toPx(),
                pathEffect = if (optical.mugDetected) null else PathEffect.dashPathEffect(floatArrayOf(14f, 10f)),
            ),
        )

        // Outer corner reticle brackets
        val frameColor = if (optical.boxCovered) SignalAmber else ElectricCyan
        val pad = 12.dp.toPx()
        val cornerLen = 18.dp.toPx()
        val stroke = 2.dp.toPx()
        val left = pad
        val top = pad
        val right = size.width - pad
        val bottom = size.height - pad

        drawLine(frameColor, Offset(left, top), Offset(left + cornerLen, top), stroke, StrokeCap.Round)
        drawLine(frameColor, Offset(left, top), Offset(left, top + cornerLen), stroke, StrokeCap.Round)
        drawLine(frameColor, Offset(right, top), Offset(right - cornerLen, top), stroke, StrokeCap.Round)
        drawLine(frameColor, Offset(right, top), Offset(right, top + cornerLen), stroke, StrokeCap.Round)
        drawLine(frameColor, Offset(left, bottom), Offset(left + cornerLen, bottom), stroke, StrokeCap.Round)
        drawLine(frameColor, Offset(left, bottom), Offset(left, bottom - cornerLen), stroke, StrokeCap.Round)
        drawLine(frameColor, Offset(right, bottom), Offset(right - cornerLen, bottom), stroke, StrokeCap.Round)
        drawLine(frameColor, Offset(right, bottom), Offset(right, bottom - cornerLen), stroke, StrokeCap.Round)

        // Glowing motion breadcrumb trail showing exact path of moving mug
        if (optical.trailPoints.size >= 2) {
            val trailColor = if (optical.boxCovered) SignalAmber else ElectricCyan
            for (i in 1 until optical.trailPoints.size) {
                val p0 = optical.trailPoints[i - 1]
                val p1 = optical.trailPoints[i]
                val alpha = (i.toFloat() / optical.trailPoints.size) * 0.85f
                drawLine(
                    color = trailColor.copy(alpha = alpha),
                    start = Offset(p0.first * size.width, p0.second * size.height),
                    end = Offset(p1.first * size.width, p1.second * size.height),
                    strokeWidth = (1.5f + alpha * 2.5f).dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        }

        // Live target reticle at tracked mug centroid
        val targetX = optical.centroidX * size.width
        val targetY = optical.centroidY * size.height
        if (optical.motionEnergy > 0.12f || optical.mugDetected) {
            val ringColor = if (optical.motionEnergy > 0.65f) PulseCoral else frameColor
            drawCircle(
                color = ringColor.copy(alpha = 0.25f),
                radius = 22.dp.toPx(),
                center = Offset(targetX, targetY),
            )
            drawCircle(
                color = ringColor,
                radius = 12.dp.toPx(),
                center = Offset(targetX, targetY),
                style = Stroke(width = 2.dp.toPx()),
            )
            drawCircle(
                color = ringColor,
                radius = 3.dp.toPx(),
                center = Offset(targetX, targetY),
            )
        }

        // Directional flow arrow originating from centroid
        val mag = hypot(optical.vectorX, optical.vectorY)
        if (mag > 0.14f) {
            val maxLen = min(size.width, size.height) * 0.28f
            val endX = (targetX + optical.vectorX * maxLen).coerceIn(16f, size.width - 16f)
            val endY = (targetY + optical.vectorY * maxLen).coerceIn(16f, size.height - 16f)
            val arrowColor = if (optical.motionEnergy > 0.65f) PulseCoral else frameColor

            drawLine(
                color = arrowColor,
                start = Offset(targetX, targetY),
                end = Offset(endX, endY),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round,
            )

            val angle = atan2(endY - targetY, endX - targetX)
            val headLen = 11.dp.toPx()
            val headPath = Path().apply {
                moveTo(endX, endY)
                lineTo(
                    endX - headLen * cos(angle - 0.5f),
                    endY - headLen * sin(angle - 0.5f),
                )
                moveTo(endX, endY)
                lineTo(
                    endX - headLen * cos(angle + 0.5f),
                    endY - headLen * sin(angle + 0.5f),
                )
            }
            drawPath(
                path = headPath,
                color = arrowColor,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
            )
        }

        // Subtle rim glow if covered by mug or lens is blocked
        if (optical.boxCovered) {
            drawRect(
                color = SignalAmber.copy(alpha = 0.05f),
                topLeft = Offset.Zero,
                size = size,
            )
            drawRect(
                color = SignalAmber.copy(alpha = 0.6f),
                topLeft = Offset(2f, 2f),
                size = Size(size.width - 4f, size.height - 4f),
                style = Stroke(width = 2.5.dp.toPx()),
            )
        }
    }
}
