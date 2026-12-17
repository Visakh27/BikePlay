package com.bikeplay.core.connectivity

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import com.bikeplay.core.model.PowerMode

data class LocalBatterySnapshot(
    val percent: Int,
    val isCharging: Boolean,
    val temperatureCelsius: Float
) {
    val isThermalThrottlingRecommended: Boolean
        get() = temperatureCelsius >= 43.0f
}

/**
 * Reads local device battery & thermal telemetry so BikePlay can automatically
 * protect long-journey battery life and prevent overheating on handlebar mounts.
 */
object BatteryPowerMonitor {

    fun readSnapshot(context: Context): LocalBatterySnapshot {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val tempTenths = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 300) ?: 300

        val percent = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt() else 100
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        return LocalBatterySnapshot(
            percent = percent.coerceIn(0, 100),
            isCharging = isCharging,
            temperatureCelsius = tempTenths / 10f
        )
    }

    /**
     * Dynamically tightens GPS and FPS targets when battery is low (<25% & unplugged)
     * or when direct sunlight heats the mounted phone above 43C.
     */
    fun effectivePowerMode(requested: PowerMode, snapshot: LocalBatterySnapshot): PowerMode {
        if (snapshot.isThermalThrottlingRecommended) {
            return PowerMode.POCKET_AUDIO_ONLY
        }
        if (!snapshot.isCharging && snapshot.percent <= 20 && requested == PowerMode.STANDARD) {
            return PowerMode.ECO_LONG_JOURNEY
        }
        return requested
    }
}
