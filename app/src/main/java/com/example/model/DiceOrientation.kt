package com.example.model

enum class DieHandedness(val label: String, val shortLabel: String, val description: String) {
    RIGHT_HANDED(
        label = "Right-Handed (Western)",
        shortLabel = "RH · CCW 1-2-3",
        description = "Standard casino/Ludo die: 1→2→3 runs counter-clockwise around the shared corner.",
    ),
    LEFT_HANDED(
        label = "Left-Handed (CW 1-2-3)",
        shortLabel = "LH · CW 1-2-3",
        description = "Mirror chirality: 1→2→3 runs clockwise around the shared corner.",
    ),
}

enum class MoveDirection(val label: String, val shortLabel: String, val symbol: String) {
    FLIP_UP("Flip Up (Away)", "UP", "↑"),
    FLIP_DOWN("Flip Down (Toward)", "DOWN", "↓"),
    ROLL_LEFT("Roll Left", "LEFT", "←"),
    ROLL_RIGHT("Roll Right", "RIGHT", "→"),
    SPIN_CCW("Spin CCW", "CCW", "↺"),
    SPIN_CW("Spin CW", "CW", "↻"),
    SHAKE("Chaotic Shake", "SHAKE", "≋"),
}

enum class TrackingSource(val label: String) {
    MANUAL("MANUAL"),
    CAMERA("CAMERA"),
    IMU("SENSOR"),
    CALIBRATION("SET"),
}

enum class ConfidenceLevel(val badge: String) {
    EXACT("EXACT LOCK"),
    UNCERTAIN("UNCERTAIN"),
}

enum class MotionSourceSetting(val label: String, val shortLabel: String) {
    BOTH("Camera + Phone Sensors", "BOTH"),
    CAMERA_ONLY("Camera Flow Only", "CAMERA"),
    SENSORS_ONLY("Phone Sensors Only", "SENSORS"),
}

enum class DieFacePosition(val label: String) {
    TOP("TOP"),
    BOTTOM("BOT"),
    FRONT("FRONT"),
    BACK("BACK"),
    LEFT("LEFT"),
    RIGHT("RIGHT"),
}

private data class Vec3i(val x: Int, val y: Int, val z: Int) {
    fun cross(other: Vec3i): Vec3i = Vec3i(
        x = y * other.z - z * other.y,
        y = z * other.x - x * other.z,
        z = x * other.y - y * other.x,
    )
}

/**
 * Exact 6-face orientation state of a standard 6-sided die.
 * Opposites always sum to 7: 1<->6, 2<->5, 3<->4.
 * Coordinates looking at the die from the front:
 * +Y = Top, -Y = Bottom, +Z = Front, -Z = Back, +X = Right, -X = Left.
 */
data class DiceOrientation(
    val top: Int,
    val bottom: Int,
    val front: Int,
    val back: Int,
    val left: Int,
    val right: Int,
) {
    fun faceAt(position: DieFacePosition): Int = when (position) {
        DieFacePosition.TOP -> top
        DieFacePosition.BOTTOM -> bottom
        DieFacePosition.FRONT -> front
        DieFacePosition.BACK -> back
        DieFacePosition.LEFT -> left
        DieFacePosition.RIGHT -> right
    }

    fun applyMove(direction: MoveDirection): DiceOrientation = when (direction) {
        MoveDirection.FLIP_UP -> copy(
            top = front,
            back = top,
            bottom = back,
            front = bottom,
        )
        MoveDirection.FLIP_DOWN -> copy(
            top = back,
            front = top,
            bottom = front,
            back = bottom,
        )
        MoveDirection.ROLL_RIGHT -> copy(
            top = left,
            right = top,
            bottom = right,
            left = bottom,
        )
        MoveDirection.ROLL_LEFT -> copy(
            top = right,
            left = top,
            bottom = left,
            right = bottom,
        )
        MoveDirection.SPIN_CW -> copy(
            left = front,
            front = right,
            right = back,
            back = left,
        )
        MoveDirection.SPIN_CCW -> copy(
            right = front,
            front = left,
            left = back,
            back = right,
        )
        MoveDirection.SHAKE -> this
    }

    fun isValid(handedness: DieHandedness): Boolean {
        if (top + bottom != 7 || front + back != 7 || left + right != 7) return false
        val solved = fromTopAndFront(top, front, handedness) ?: return false
        return solved == this
    }

    fun summaryCode(): String = "T$top · F$front · R$right"

    companion object {
        fun opposite(face: Int): Int = 7 - face

        private fun canonicalVector(face: Int, handedness: DieHandedness): Vec3i = when (face) {
            1 -> Vec3i(0, 1, 0)
            6 -> Vec3i(0, -1, 0)
            2 -> Vec3i(0, 0, 1)
            5 -> Vec3i(0, 0, -1)
            3 -> if (handedness == DieHandedness.RIGHT_HANDED) Vec3i(1, 0, 0) else Vec3i(-1, 0, 0)
            4 -> if (handedness == DieHandedness.RIGHT_HANDED) Vec3i(-1, 0, 0) else Vec3i(1, 0, 0)
            else -> Vec3i(0, 0, 0)
        }

        private fun faceFromVector(vec: Vec3i, handedness: DieHandedness): Int? {
            for (face in 1..6) {
                if (canonicalVector(face, handedness) == vec) return face
            }
            return null
        }

        /**
         * Solves all 6 faces deterministically from any valid adjacent Top + Front pair.
         * Uses cross product invariance under proper rotations SO(3):
         * Top (+Y) x Front (+Z) = Right (+X).
         */
        fun fromTopAndFront(
            top: Int,
            front: Int,
            handedness: DieHandedness = DieHandedness.RIGHT_HANDED,
        ): DiceOrientation? {
            if (top !in 1..6 || front !in 1..6) return null
            if (top == front || top + front == 7) return null
            val rightVec = canonicalVector(top, handedness).cross(canonicalVector(front, handedness))
            val right = faceFromVector(rightVec, handedness) ?: return null
            return DiceOrientation(
                top = top,
                bottom = 7 - top,
                front = front,
                back = 7 - front,
                left = 7 - right,
                right = right,
            )
        }

        fun validAdjacentFaces(face: Int): List<Int> {
            val opp = opposite(face)
            return (1..6).filter { it != face && it != opp }
        }

        fun default(handedness: DieHandedness = DieHandedness.RIGHT_HANDED): DiceOrientation =
            fromTopAndFront(top = 1, front = 2, handedness = handedness)!!
    }
}

data class MovementEvent(
    val id: Long,
    val timestampMs: Long,
    val move: MoveDirection,
    val source: TrackingSource,
    val confidence: ConfidenceLevel,
    val before: DiceOrientation,
    val after: DiceOrientation,
    val intensity: Float = 1f,
    val boxCovered: Boolean = false,
)

data class LoggedRoll(
    val id: Long,
    val timestampMs: Long,
    val face: Int,
    val confidence: ConfidenceLevel,
    val boxCovered: Boolean,
)

data class OpticalTelemetry(
    val cameraReady: Boolean = false,
    val meanLuminance: Float = 128f, // 0..255
    val darkPixelRatio: Float = 0f,  // 0..1
    val lensCovered: Boolean = false,
    val mugDetected: Boolean = false,
    val boxCovered: Boolean = false,
    val roiChangeScore: Float = 0f,  // 0..1 diff from uncovered baseline
    val baselineLocked: Boolean = false,
    val centroidX: Float = 0.5f,     // 0..1 screen coords
    val centroidY: Float = 0.5f,     // 0..1 screen coords
    val motionEnergy: Float = 0f,    // 0..1 normalized
    val vectorX: Float = 0f,         // -1..1 (right positive)
    val vectorY: Float = 0f,         // -1..1 (down positive)
    val cellEnergy: List<Float> = List(48) { 0f }, // 8 x 6 grid
    val trailPoints: List<Pair<Float, Float>> = emptyList(),
    val lastDetectedDirection: MoveDirection? = null,
)

data class ImuTelemetry(
    val sensorsAvailable: Boolean = false,
    val accelX: Float = 0f,
    val accelY: Float = 0f,
    val accelZ: Float = 9.81f,
    val gyroX: Float = 0f,
    val gyroY: Float = 0f,
    val gyroZ: Float = 0f,
    val motionMagnitude: Float = 0f, // 0..1 normalized
)

/**
 * Exact probability distribution helper for multi-die sum calculator.
 */
object DiceMath {
    fun sumProbability(diceCount: Int, targetSum: Int): Double {
        if (diceCount <= 0 || targetSum < diceCount || targetSum > diceCount * 6) return 0.0
        var ways = DoubleArray(targetSum + 1)
        ways[0] = 1.0
        repeat(diceCount) {
            val next = DoubleArray(targetSum + 1)
            for (s in 0..targetSum) {
                if (ways[s] == 0.0) continue
                for (face in 1..6) {
                    if (s + face <= targetSum) {
                        next[s + face] += ways[s]
                    }
                }
            }
            ways = next
        }
        val total = Math.pow(6.0, diceCount.toDouble())
        return ways[targetSum] / total
    }

    fun expectedValue(diceCount: Int): Double = diceCount * 3.5

    /**
     * Exact probability distribution over faces 1..6 after an uncertain covered shake.
     * Physically an ideal fair die inside an opaque box has uniform 1/6 probability per face;
     * subtle opposite-pair constraint notes that whichever face lands up, bottom = 7 - top.
     */
    fun fairProbabilities(): Map<Int, Float> = (1..6).associateWith { 1f / 6f }
}
