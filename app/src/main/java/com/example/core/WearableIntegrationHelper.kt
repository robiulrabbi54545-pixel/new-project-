package com.example.core

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorManager
import android.net.Uri
import android.os.Build
import android.provider.Settings

enum class HealthConnectAvailability(val label: String, val detail: String) {
    BUILT_IN_ANDROID_14_PLUS(
        "Platform Ready",
        "Android 14+ Health Connect framework is built into your device settings."
    ),
    APP_INSTALLED(
        "Installed",
        "Health Connect companion app is installed and ready for wearable data sharing."
    ),
    INSTALL_AVAILABLE(
        "Install Available",
        "Install Google Health Connect to bridge Wear OS, Pixel Watch, Galaxy Watch, and Fitbit data."
    ),
    UNSUPPORTED_OS(
        "Android 9+ Needed",
        "Health Connect requires Android 9 or higher. On-device sensors and manual logging remain active."
    )
}

data class WearableCapabilities(
    val healthConnectStatus: HealthConnectAvailability,
    val hasStepCounterSensor: Boolean,
    val hasHeartRateSensor: Boolean,
    val hasBleSupport: Boolean,
    val androidVersionLabel: String
)

object WearableIntegrationHelper {
    private const val HEALTH_CONNECT_PACKAGE = "com.google.android.apps.healthdata"

    fun inspectCapabilities(context: Context): WearableCapabilities {
        val pm = context.packageManager
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager

        val hcStatus = when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> {
                HealthConnectAvailability.BUILT_IN_ANDROID_14_PLUS
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.P -> {
                val installed = isPackageInstalled(pm, HEALTH_CONNECT_PACKAGE)
                if (installed) HealthConnectAvailability.APP_INSTALLED
                else HealthConnectAvailability.INSTALL_AVAILABLE
            }
            else -> HealthConnectAvailability.UNSUPPORTED_OS
        }

        val hasSteps = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) != null
        val hasHr = sensorManager?.getDefaultSensor(Sensor.TYPE_HEART_RATE) != null
        val hasBle = pm.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE)

        return WearableCapabilities(
            healthConnectStatus = hcStatus,
            hasStepCounterSensor = hasSteps,
            hasHeartRateSensor = hasHr,
            hasBleSupport = hasBle,
            androidVersionLabel = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
        )
    }

    @Suppress("DEPRECATION")
    private fun isPackageInstalled(pm: PackageManager, packageName: String): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                pm.getPackageInfo(packageName, 0)
            }
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }

    fun openHealthConnect(context: Context): Boolean {
        val candidates = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                add(Intent("android.health.connect.action.HEALTH_HOME_SETTINGS"))
            }
            add(Intent("androidx.health.ACTION_HEALTH_CONNECT_SETTINGS"))
            context.packageManager.getLaunchIntentForPackage(HEALTH_CONNECT_PACKAGE)?.let { add(it) }
            add(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$HEALTH_CONNECT_PACKAGE")))
            add(
                Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://play.google.com/store/apps/details?id=$HEALTH_CONNECT_PACKAGE")
                )
            )
        }
        for (intent in candidates) {
            try {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                return true
            } catch (_: ActivityNotFoundException) {
                continue
            } catch (_: SecurityException) {
                continue
            }
        }
        return false
    }

    fun openBluetoothSettings(context: Context): Boolean {
        return try {
            val intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }
}
