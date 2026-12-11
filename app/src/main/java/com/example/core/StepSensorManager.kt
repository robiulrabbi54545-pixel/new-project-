package com.example.core

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

sealed interface StepSensorState {
    data object PermissionRequired : StepSensorState
    data object HardwareUnavailable : StepSensorState
    data class Active(val rawCumulativeSteps: Int) : StepSensorState
}

class StepSensorManager(private val context: Context) {
    private val sensorManager =
        context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager

    fun hasStepSensorHardware(): Boolean =
        sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) != null

    fun hasActivityRecognitionPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACTIVITY_RECOGNITION
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun observeRawStepCounter(): Flow<StepSensorState> = callbackFlow {
        if (!hasActivityRecognitionPermission()) {
            trySend(StepSensorState.PermissionRequired)
            awaitClose {}
            return@callbackFlow
        }
        val stepSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
        if (sensorManager == null || stepSensor == null) {
            trySend(StepSensorState.HardwareUnavailable)
            awaitClose {}
            return@callbackFlow
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                val count = event?.values?.firstOrNull()?.toInt() ?: return
                trySend(StepSensorState.Active(count))
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        val registered = sensorManager.registerListener(
            listener,
            stepSensor,
            SensorManager.SENSOR_DELAY_UI
        )
        if (!registered) {
            trySend(StepSensorState.HardwareUnavailable)
        }
        awaitClose {
            sensorManager.unregisterListener(listener)
        }
    }
}
