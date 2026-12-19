package com.example.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import com.example.model.ImuTelemetry
import com.example.model.MoveDirection
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Tracks real Android device accelerometer & gyroscope telemetry to detect
 * 90-degree flips, rolls, yaw spins, and high-energy box shakes when the phone
 * moves with the table or box.
 */
class DeviceMotionTracker(
    context: Context,
    private val sensitivityProvider: () -> Float,
    private val onTelemetry: (ImuTelemetry) -> Unit,
    private val onMotionTrigger: (MoveDirection, Float) -> Unit,
) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val accelerometer: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val gyroscope: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)

    private var lastEmitMs = 0L
    private var lastTriggerMs = 0L
    private var accel = FloatArray(3) { if (it == 2) 9.81f else 0f }
    private var gyro = FloatArray(3)
    private var gravityFiltered = FloatArray(3) { if (it == 2) 9.81f else 0f }
    private var linearMagSmoothed = 0f

    val isAvailable: Boolean
        get() = accelerometer != null || gyroscope != null

    fun start() {
        accelerometer?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
        gyroscope?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
        onTelemetry(
            ImuTelemetry(
                sensorsAvailable = isAvailable,
                accelX = accel[0],
                accelY = accel[1],
                accelZ = accel[2],
            ),
        )
    }

    fun stop() {
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event ?: return
        val now = SystemClock.elapsedRealtime()
        when (event.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> {
                val alpha = 0.8f
                gravityFiltered[0] = alpha * gravityFiltered[0] + (1 - alpha) * event.values[0]
                gravityFiltered[1] = alpha * gravityFiltered[1] + (1 - alpha) * event.values[1]
                gravityFiltered[2] = alpha * gravityFiltered[2] + (1 - alpha) * event.values[2]

                val linX = event.values[0] - gravityFiltered[0]
                val linY = event.values[1] - gravityFiltered[1]
                val linZ = event.values[2] - gravityFiltered[2]
                accel[0] = event.values[0]
                accel[1] = event.values[1]
                accel[2] = event.values[2]

                val linMag = sqrt(linX * linX + linY * linY + linZ * linZ)
                linearMagSmoothed = linearMagSmoothed * 0.65f + (linMag / 14f).coerceIn(0f, 1f) * 0.35f

                val sensitivity = sensitivityProvider().coerceIn(0.1f, 1.0f)
                val shakeLimit = 0.85f - sensitivity * 0.35f
                if (linearMagSmoothed >= shakeLimit && now - lastTriggerMs > 850L) {
                    lastTriggerMs = now
                    onMotionTrigger(MoveDirection.SHAKE, linearMagSmoothed)
                }
            }

            Sensor.TYPE_GYROSCOPE -> {
                gyro[0] = event.values[0]
                gyro[1] = event.values[1]
                gyro[2] = event.values[2]

                val sensitivity = sensitivityProvider().coerceIn(0.1f, 1.0f)
                // Threshold in rad/s (~1.6 to 3.4 rad/s)
                val rotThreshold = 3.4f - sensitivity * 1.8f
                val gx = gyro[0]
                val gy = gyro[1]
                val gz = gyro[2]
                val peak = maxOf(abs(gx), abs(gy), abs(gz))

                if (peak >= rotThreshold && now - lastTriggerMs > 700L) {
                    val direction = when (peak) {
                        abs(gx) -> if (gx > 0f) MoveDirection.FLIP_DOWN else MoveDirection.FLIP_UP
                        abs(gy) -> if (gy > 0f) MoveDirection.ROLL_RIGHT else MoveDirection.ROLL_LEFT
                        else -> if (gz > 0f) MoveDirection.SPIN_CCW else MoveDirection.SPIN_CW
                    }
                    lastTriggerMs = now
                    onMotionTrigger(direction, (peak / 6f).coerceIn(0f, 1f))
                }
            }
        }

        if (now - lastEmitMs >= 80L) {
            lastEmitMs = now
            val gyroMag = (sqrt(gyro[0] * gyro[0] + gyro[1] * gyro[1] + gyro[2] * gyro[2]) / 6f)
                .coerceIn(0f, 1f)
            onTelemetry(
                ImuTelemetry(
                    sensorsAvailable = true,
                    accelX = accel[0],
                    accelY = accel[1],
                    accelZ = accel[2],
                    gyroX = gyro[0],
                    gyroY = gyro[1],
                    gyroZ = gyro[2],
                    motionMagnitude = maxOf(linearMagSmoothed, gyroMag),
                ),
            )
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
