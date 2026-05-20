package com.proyecto.petpulseia.walks

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.sqrt

enum class WalkPedometerMode {
    STEP_DETECTOR,
    STEP_COUNTER,
    ACCELEROMETER
}

data class WalkSessionState(
    val isActive: Boolean = false,
    val isPaused: Boolean = false,
    val steps: Int = 0,
    val elapsedSeconds: Long = 0,
    val mode: WalkPedometerMode? = null
)

class WalkPedometerController(context: Context) : SensorEventListener {

    private val appContext = context.applicationContext
    private val sensorManager = appContext.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val stepDetector = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR)
    private val stepCounter = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
    private val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private val _state = MutableStateFlow(WalkSessionState())
    val state: StateFlow<WalkSessionState> = _state.asStateFlow()

    private var activeMode: WalkPedometerMode? = null
    private var baselineSteps: Float = 0f
    private var hasBaseline = false
    private var startElapsedMs: Long = 0L
    private var pausedAccumulatedMs: Long = 0L
    private var pauseStartedMs: Long = 0L

    private var lastAccelMagnitude = 0f
    private var lastStepAccelMs = 0L
    private var accelWasAbove = false

    val hasStepSensor: Boolean
        get() = stepDetector != null || stepCounter != null

    val preferredMode: WalkPedometerMode?
        get() = when {
            stepDetector != null -> WalkPedometerMode.STEP_DETECTOR
            stepCounter != null -> WalkPedometerMode.STEP_COUNTER
            accelerometer != null -> WalkPedometerMode.ACCELEROMETER
            else -> null
        }

    fun modeLabel(mode: WalkPedometerMode?): String = when (mode) {
        WalkPedometerMode.STEP_DETECTOR -> "Sensor de pasos del teléfono"
        WalkPedometerMode.STEP_COUNTER -> "Contador de pasos del teléfono"
        WalkPedometerMode.ACCELEROMETER -> "Estimación por movimiento"
        null -> "Sin sensor disponible"
    }

    fun start() {
        val mode = preferredMode ?: return
        stopInternal(reset = true)
        activeMode = mode
        hasBaseline = false
        baselineSteps = 0f
        startElapsedMs = SystemClock.elapsedRealtime()
        pausedAccumulatedMs = 0L
        pauseStartedMs = 0L

        val sensor = when (mode) {
            WalkPedometerMode.STEP_DETECTOR -> stepDetector
            WalkPedometerMode.STEP_COUNTER -> stepCounter
            WalkPedometerMode.ACCELEROMETER -> accelerometer
        } ?: return

        val delay = if (mode == WalkPedometerMode.ACCELEROMETER) {
            SensorManager.SENSOR_DELAY_GAME
        } else {
            SensorManager.SENSOR_DELAY_NORMAL
        }
        sensorManager.registerListener(this, sensor, delay)

        _state.value = WalkSessionState(
            isActive = true,
            isPaused = false,
            steps = 0,
            elapsedSeconds = 0,
            mode = mode
        )
    }

    fun pause() {
        if (!_state.value.isActive || _state.value.isPaused) return
        pauseStartedMs = SystemClock.elapsedRealtime()
        _state.value = _state.value.copy(isPaused = true)
        sensorManager.unregisterListener(this)
    }

    fun resume() {
        if (!_state.value.isActive || !_state.value.isPaused) return
        pausedAccumulatedMs += SystemClock.elapsedRealtime() - pauseStartedMs
        val mode = activeMode ?: return
        val sensor = when (mode) {
            WalkPedometerMode.STEP_DETECTOR -> stepDetector
            WalkPedometerMode.STEP_COUNTER -> stepCounter
            WalkPedometerMode.ACCELEROMETER -> accelerometer
        } ?: return
        sensorManager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_NORMAL)
        _state.value = _state.value.copy(isPaused = false)
    }

    fun stop(): WalkSessionState {
        val final = currentSnapshot()
        stopInternal(reset = true)
        return final
    }

    fun dispose() {
        stopInternal(reset = true)
    }

    private fun stopInternal(reset: Boolean) {
        sensorManager.unregisterListener(this)
        activeMode = null
        if (reset) {
            _state.value = WalkSessionState()
        }
    }

    fun tickElapsed() {
        val s = _state.value
        if (!s.isActive || s.isPaused) return
        _state.value = s.copy(elapsedSeconds = elapsedSecondsNow())
    }

    private fun elapsedSecondsNow(): Long {
        if (startElapsedMs == 0L) return 0L
        val now = SystemClock.elapsedRealtime()
        val pausedExtra = if (_state.value.isPaused && pauseStartedMs > 0L) {
            now - pauseStartedMs
        } else 0L
        val totalMs = now - startElapsedMs - pausedAccumulatedMs - pausedExtra
        return (totalMs / 1000L).coerceAtLeast(0L)
    }

    private fun currentSnapshot(): WalkSessionState {
        return _state.value.copy(elapsedSeconds = elapsedSecondsNow())
    }

    private fun addStep(count: Int = 1) {
        if (!_state.value.isActive || _state.value.isPaused) return
        _state.value = _state.value.copy(
            steps = _state.value.steps + count,
            elapsedSeconds = elapsedSecondsNow()
        )
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null || !_state.value.isActive || _state.value.isPaused) return
        when (event.sensor.type) {
            Sensor.TYPE_STEP_DETECTOR -> addStep(1)
            Sensor.TYPE_STEP_COUNTER -> {
                val total = event.values[0]
                if (!hasBaseline) {
                    baselineSteps = total
                    hasBaseline = true
                } else {
                    val delta = (total - baselineSteps).toInt().coerceAtLeast(0)
                    if (delta > _state.value.steps) {
                        _state.value = _state.value.copy(
                            steps = delta,
                            elapsedSeconds = elapsedSecondsNow()
                        )
                    }
                }
            }
            Sensor.TYPE_ACCELEROMETER -> processAccelerometer(event)
        }
    }

    private fun processAccelerometer(event: SensorEvent) {
        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]
        val magnitude = sqrt(x * x + y * y + z * z)
        val now = SystemClock.elapsedRealtime()

        val thresholdHigh = 11.2f
        val thresholdLow = 9.4f
        val minGapMs = 380L

        if (magnitude > thresholdHigh && !accelWasAbove) {
            accelWasAbove = true
        }
        if (magnitude < thresholdLow && accelWasAbove) {
            accelWasAbove = false
            if (now - lastStepAccelMs >= minGapMs) {
                lastStepAccelMs = now
                addStep(1)
            }
        }
        lastAccelMagnitude = magnitude
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}

fun formatWalkDuration(totalSeconds: Long): String {
    val m = totalSeconds / 60
    val s = totalSeconds % 60
    return if (m > 0) "${m} min ${s} s" else "${s} s"
}
