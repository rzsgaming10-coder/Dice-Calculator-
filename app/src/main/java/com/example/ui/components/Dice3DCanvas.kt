package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.ConfidenceLevel
import com.example.model.DiceOrientation
import com.example.model.DieFacePosition
import com.example.model.MoveDirection
import com.example.ui.theme.DieBodyDark
import com.example.ui.theme.DieBodySide
import com.example.ui.theme.DieBodyTop
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.IvoryPip
import com.example.ui.theme.MintLock
import com.example.ui.theme.PulseCoral
import com.example.ui.theme.SignalAmber
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private data class Vec3(val x: Float, val y: Float, val z: Float)

private fun rotateX(v: Vec3, rad: Float): Vec3 {
    val c = cos(rad)
    val s = sin(rad)
    return Vec3(v.x, v.y * c - v.z * s, v.y * s + v.z * c)
}

private fun rotateY(v: Vec3, rad: Float): Vec3 {
    val c = cos(rad)
    val s = sin(rad)
    return Vec3(v.x * c + v.z * s, v.y, -v.x * s + v.z * c)
}

private fun rotateZ(v: Vec3, rad: Float): Vec3 {
    val c = cos(rad)
    val s = sin(rad)
    return Vec3(v.x * c - v.y * s, v.x * s + v.y * c, v.z)
}

private fun pipCoordinates(value: Int): List<Pair<Float, Float>> = when (value) {
    1 -> listOf(0.5f to 0.5f)
    2 -> listOf(0.28f to 0.28f, 0.72f to 0.72f)
    3 -> listOf(0.26f to 0.26f, 0.5f to 0.5f, 0.74f to 0.74f)
    4 -> listOf(0.28f to 0.28f, 0.72f to 0.28f, 0.28f to 0.72f, 0.72f to 0.72f)
    5 -> listOf(0.27f to 0.27f, 0.73f to 0.27f, 0.5f to 0.5f, 0.27f to 0.73f, 0.73f to 0.73f)
    6 -> listOf(
        0.28f to 0.23f, 0.72f to 0.23f,
        0.28f to 0.50f, 0.72f to 0.50f,
        0.28f to 0.77f, 0.72f to 0.77f,
    )
    else -> emptyList()
}

private data class CubeFaceSpec(
    val position: DieFacePosition,
    val corners: List<Vec3>, // u0v0, u1v0, u1v1, u0v1
    val normal: Vec3,
    val baseFill: Color,
)

private val unitFaces = listOf(
    CubeFaceSpec(
        position = DieFacePosition.TOP,
        corners = listOf(Vec3(-1f, 1f, -1f), Vec3(1f, 1f, -1f), Vec3(1f, 1f, 1f), Vec3(-1f, 1f, 1f)),
        normal = Vec3(0f, 1f, 0f),
        baseFill = DieBodyTop,
    ),
    CubeFaceSpec(
        position = DieFacePosition.BOTTOM,
        corners = listOf(Vec3(-1f, -1f, 1f), Vec3(1f, -1f, 1f), Vec3(1f, -1f, -1f), Vec3(-1f, -1f, -1f)),
        normal = Vec3(0f, -1f, 0f),
        baseFill = DieBodySide,
    ),
    CubeFaceSpec(
        position = DieFacePosition.FRONT,
        corners = listOf(Vec3(-1f, 1f, 1f), Vec3(1f, 1f, 1f), Vec3(1f, -1f, 1f), Vec3(-1f, -1f, 1f)),
        normal = Vec3(0f, 0f, 1f),
        baseFill = DieBodyDark,
    ),
    CubeFaceSpec(
        position = DieFacePosition.BACK,
        corners = listOf(Vec3(1f, 1f, -1f), Vec3(-1f, 1f, -1f), Vec3(-1f, -1f, -1f), Vec3(1f, -1f, -1f)),
        normal = Vec3(0f, 0f, -1f),
        baseFill = DieBodySide,
    ),
    CubeFaceSpec(
        position = DieFacePosition.RIGHT,
        corners = listOf(Vec3(1f, 1f, 1f), Vec3(1f, 1f, -1f), Vec3(1f, -1f, -1f), Vec3(1f, -1f, 1f)),
        normal = Vec3(1f, 0f, 0f),
        baseFill = DieBodySide,
    ),
    CubeFaceSpec(
        position = DieFacePosition.LEFT,
        corners = listOf(Vec3(-1f, 1f, -1f), Vec3(-1f, 1f, 1f), Vec3(-1f, -1f, 1f), Vec3(-1f, -1f, -1f)),
        normal = Vec3(-1f, 0f, 0f),
        baseFill = DieBodySide,
    ),
)

@Composable
fun Dice3DCanvas(
    orientation: DiceOrientation,
    confidence: ConfidenceLevel,
    lastMove: MoveDirection?,
    moveNonce: Int,
    xrayEnabled: Boolean,
    showBoxShell: Boolean,
    boxCovered: Boolean,
    motionEnergy: Float,
    modifier: Modifier = Modifier,
) {
    val impulse = remember { Animatable(0f) }

    LaunchedEffect(moveNonce) {
        if (moveNonce > 0) {
            impulse.snapTo(1f)
            impulse.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
        }
    }

    val accentColor = when {
        confidence == ConfidenceLevel.UNCERTAIN -> SignalAmber
        boxCovered -> SignalAmber
        else -> ElectricCyan
    }

    val statusDotColor = when {
        confidence == ConfidenceLevel.UNCERTAIN -> SignalAmber
        else -> MintLock
    }

    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val baseScale = min(size.width, size.height) * (if (showBoxShell || boxCovered) 0.23f else 0.27f)

        // Base isometric-like viewing angle (shows Top, Front, Right clearly)
        val basePitch = (-26f * PI / 180f).toFloat()
        val baseYaw = (-34f * PI / 180f).toFloat()

        val imp = impulse.value
        var animPitch = 0f
        var animYaw = 0f
        var animRoll = 0f
        var shakeX = 0f
        var shakeY = 0f

        when (lastMove) {
            MoveDirection.FLIP_UP -> animPitch = -imp * 0.65f
            MoveDirection.FLIP_DOWN -> animPitch = imp * 0.65f
            MoveDirection.ROLL_LEFT -> animRoll = imp * 0.65f
            MoveDirection.ROLL_RIGHT -> animRoll = -imp * 0.65f
            MoveDirection.SPIN_CW -> animYaw = -imp * 0.72f
            MoveDirection.SPIN_CCW -> animYaw = imp * 0.72f
            MoveDirection.SHAKE -> {
                shakeX = sin(imp * 22f) * imp * 16f
                shakeY = cos(imp * 27f) * imp * 10f
                animYaw = sin(imp * 16f) * imp * 0.35f
                animPitch = cos(imp * 18f) * imp * 0.25f
            }
            null -> Unit
        }

        // Subtle live breathing wobble when motion energy rises
        val liveWobble = motionEnergy.coerceIn(0f, 1f) * 0.08f

        fun transform(v: Vec3): Vec3 {
            var p = rotateZ(v, animRoll)
            p = rotateX(p, animPitch + liveWobble)
            p = rotateY(p, animYaw + baseYaw)
            p = rotateX(p, basePitch)
            return p
        }

        fun project(v: Vec3, scale: Float = baseScale): Offset {
            val cameraDist = 5.4f
            val factor = cameraDist / (cameraDist - v.z)
            return Offset(
                x = cx + shakeX + v.x * scale * factor,
                y = cy + shakeY - v.y * scale * factor,
            )
        }

        // Soft glowing halo behind the cube
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    accentColor.copy(alpha = if (boxCovered) 0.22f else 0.16f),
                    Color.Transparent,
                ),
                center = Offset(cx, cy),
                radius = baseScale * 2.15f,
            ),
            center = Offset(cx, cy),
            radius = baseScale * 2.15f,
        )

        // Painter's algorithm sort by transformed face center Z
        val transformedFaces = unitFaces.map { spec ->
            val tCorners = spec.corners.map(::transform)
            val tNormal = transform(spec.normal)
            val centerZ = tCorners.map { it.z }.average().toFloat()
            Triple(spec, tCorners to tNormal, centerZ)
        }.sortedBy { it.third }

        // Draw back faces first (X-Ray visible!)
        val backFaces = transformedFaces.filter { it.second.second.z <= 0f }
        val frontFaces = transformedFaces.filter { it.second.second.z > 0f }

        if (xrayEnabled) {
            for ((spec, data, _) in backFaces) {
                val tCorners = data.first
                val pts = tCorners.map { project(it) }
                val path = Path().apply {
                    moveTo(pts[0].x, pts[0].y)
                    lineTo(pts[1].x, pts[1].y)
                    lineTo(pts[2].x, pts[2].y)
                    lineTo(pts[3].x, pts[3].y)
                    close()
                }
                drawPath(
                    path = path,
                    color = accentColor.copy(alpha = 0.055f),
                )
                drawPath(
                    path = path,
                    color = accentColor.copy(alpha = 0.28f),
                    style = Stroke(
                        width = 1.4.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
                    ),
                )

                val value = orientation.faceAt(spec.position)
                val centerPt = project(
                    Vec3(
                        tCorners.map { it.x }.average().toFloat(),
                        tCorners.map { it.y }.average().toFloat(),
                        tCorners.map { it.z }.average().toFloat(),
                    ),
                )
                drawGhostFaceLabel(
                    center = centerPt,
                    text = "${spec.position.label} $value",
                    color = accentColor.copy(alpha = 0.65f),
                )
            }
        }

        // Draw visible front faces
        for ((spec, data, _) in frontFaces) {
            val (tCorners, tNormal) = data
            val pts = tCorners.map { project(it) }
            val path = Path().apply {
                moveTo(pts[0].x, pts[0].y)
                lineTo(pts[1].x, pts[1].y)
                lineTo(pts[2].x, pts[2].y)
                lineTo(pts[3].x, pts[3].y)
                close()
            }

            // Directional studio lighting
            val lightDot = (tNormal.x * -0.25f + tNormal.y * 0.72f + tNormal.z * 0.65f).coerceIn(0f, 1f)
            val faceColor = if (xrayEnabled) {
                spec.baseFill.copy(alpha = 0.66f + lightDot * 0.16f)
            } else {
                spec.baseFill.copy(alpha = 0.94f)
            }
            drawPath(path = path, color = faceColor)

            // Subtle sheen highlight gradient
            drawPath(
                path = path,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.10f * lightDot),
                        Color.Transparent,
                    ),
                    start = pts[0],
                    end = pts[2],
                ),
            )

            // Crisp neon rim edge
            drawPath(
                path = path,
                color = if (spec.position == DieFacePosition.TOP) {
                    accentColor.copy(alpha = 0.95f)
                } else {
                    accentColor.copy(alpha = 0.68f)
                },
                style = Stroke(
                    width = if (spec.position == DieFacePosition.TOP) 2.2.dp.toPx() else 1.5.dp.toPx(),
                    join = StrokeJoin.Round,
                ),
            )

            // Bilinear interpolated pips on the 3D face quad
            val faceValue = orientation.faceAt(spec.position)
            val pipColor = when {
                confidence == ConfidenceLevel.UNCERTAIN -> SignalAmber.copy(alpha = 0.8f)
                spec.position == DieFacePosition.TOP -> IvoryPip
                else -> IvoryPip.copy(alpha = 0.88f)
            }
            val pipRadiusBase = baseScale * 0.135f
            for ((u, v) in pipCoordinates(faceValue)) {
                val p3d = bilinear(tCorners, u, v)
                val p2d = project(p3d)
                // Draw subtle depth pip glow
                drawCircle(
                    color = accentColor.copy(alpha = 0.25f),
                    radius = pipRadiusBase * 1.45f,
                    center = p2d,
                )
                drawCircle(
                    color = pipColor,
                    radius = pipRadiusBase * (0.85f + 0.15f * tNormal.z),
                    center = p2d,
                )
            }

            // Tiny corner indicator for face position on TOP
            if (spec.position == DieFacePosition.TOP) {
                val topTagPt = project(bilinear(tCorners, 0.5f, 0.12f))
                drawGhostFaceLabel(
                    center = Offset(topTagPt.x, topTagPt.y - 6.dp.toPx()),
                    text = if (confidence == ConfidenceLevel.UNCERTAIN) "?" else "$faceValue",
                    color = statusDotColor,
                    bold = true,
                )
            }
        }

        // Translucent outer "Covered Box Shell" when enabled or occluded
        if (showBoxShell || boxCovered) {
            val boxScale = baseScale * 1.42f
            val boxColor = if (boxCovered) SignalAmber else PulseCoral.copy(alpha = 0.55f)
            val effectiveBoxColor = if (boxCovered) SignalAmber else ElectricCyan.copy(alpha = 0.52f)
            drawBoxWireframe(
                transform = ::transform,
                project = { project(it, boxScale) },
                strokeColor = effectiveBoxColor,
                fillAlpha = if (boxCovered) 0.08f else 0.03f,
                tickColor = boxColor,
            )
        }
    }
}

private fun bilinear(corners: List<Vec3>, u: Float, v: Float): Vec3 {
    val top = Vec3(
        x = corners[0].x + (corners[1].x - corners[0].x) * u,
        y = corners[0].y + (corners[1].y - corners[0].y) * u,
        z = corners[0].z + (corners[1].z - corners[0].z) * u,
    )
    val bot = Vec3(
        x = corners[3].x + (corners[2].x - corners[3].x) * u,
        y = corners[3].y + (corners[2].y - corners[3].y) * u,
        z = corners[3].z + (corners[2].z - corners[3].z) * u,
    )
    return Vec3(
        x = top.x + (bot.x - top.x) * v,
        y = top.y + (bot.y - top.y) * v,
        z = top.z + (bot.z - top.z) * v,
    )
}

private fun DrawScope.drawBoxWireframe(
    transform: (Vec3) -> Vec3,
    project: (Vec3) -> Offset,
    strokeColor: Color,
    fillAlpha: Float,
    tickColor: Color,
) {
    val vertices = listOf(
        Vec3(-1f, -1f, -1f), Vec3(1f, -1f, -1f), Vec3(1f, 1f, -1f), Vec3(-1f, 1f, -1f),
        Vec3(-1f, -1f, 1f), Vec3(1f, -1f, 1f), Vec3(1f, 1f, 1f), Vec3(-1f, 1f, 1f),
    ).map(transform)

    val pts = vertices.map(project)
    val edges = listOf(
        0 to 1, 1 to 2, 2 to 3, 3 to 0,
        4 to 5, 5 to 6, 6 to 7, 7 to 4,
        0 to 4, 1 to 5, 2 to 6, 3 to 7,
    )

    // Soft lid plane tint
    val lid = Path().apply {
        moveTo(pts[3].x, pts[3].y)
        lineTo(pts[2].x, pts[2].y)
        lineTo(pts[6].x, pts[6].y)
        lineTo(pts[7].x, pts[7].y)
        close()
    }
    drawPath(lid, color = strokeColor.copy(alpha = fillAlpha))

    for ((a, b) in edges) {
        drawLine(
            color = strokeColor,
            start = pts[a],
            end = pts[b],
            strokeWidth = 1.2.dp.toPx(),
            cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f)),
        )
    }

    // Highlight corner nodes
    for (p in pts) {
        drawCircle(color = tickColor.copy(alpha = 0.7f), radius = 2.4.dp.toPx(), center = p)
    }
}

private fun DrawScope.drawGhostFaceLabel(
    center: Offset,
    text: String,
    color: Color,
    bold: Boolean = false,
) {
    val paint = android.graphics.Paint().apply {
        isAntiAlias = true
        this.color = color.toArgb()
        textAlign = android.graphics.Paint.Align.CENTER
        textSize = if (bold) 11.dp.toPx() else 9.dp.toPx()
        typeface = android.graphics.Typeface.create(
            android.graphics.Typeface.MONOSPACE,
            if (bold) android.graphics.Typeface.BOLD else android.graphics.Typeface.NORMAL,
        )
    }
    val yOffset = (paint.descent() + paint.ascent()) / 2f
    drawContext.canvas.nativeCanvas.drawText(text, center.x, center.y - yOffset, paint)
}

/**
 * Crisp 2D die face chip showing authentic pips 1..6.
 */
@Composable
fun DiePipFace(
    value: Int,
    accentColor: Color = ElectricCyan,
    backgroundColor: Color = DieBodyDark,
    pipColor: Color = IvoryPip,
    borderWidth: Dp = 1.5.dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .background(backgroundColor, RoundedCornerShape(10.dp))
            .border(borderWidth, accentColor.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
            .padding(4.dp),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = min(size.width, size.height) * 0.115f
            for ((u, v) in pipCoordinates(value)) {
                drawCircle(
                    color = pipColor,
                    radius = r,
                    center = Offset(size.width * u, size.height * v),
                )
            }
        }
    }
}
