package com.example.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import com.example.model.DeviceTelemetry
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class DeviceTelemetryProvider(private val context: Context) {

    private val appContext = context.applicationContext

    fun observeTelemetry(): Flow<DeviceTelemetry> = callbackFlow {
        var batteryPct = readInitialBatteryPercent()
        var isCharging = readInitialCharging()

        fun buildSnapshot(): DeviceTelemetry {
            val cal = Calendar.getInstance()
            val now = Date()
            val timeFmt = SimpleDateFormat("HH:mm", Locale.getDefault())
            val secFmt = SimpleDateFormat("ss", Locale.getDefault())
            val dayName = when (cal.get(Calendar.DAY_OF_WEEK)) {
                Calendar.MONDAY -> "Thứ 2"
                Calendar.TUESDAY -> "Thứ 3"
                Calendar.WEDNESDAY -> "Thứ 4"
                Calendar.THURSDAY -> "Thứ 5"
                Calendar.FRIDAY -> "Thứ 6"
                Calendar.SATURDAY -> "Thứ 7"
                else -> "Chủ Nhật"
            }
            val jpDay = when (cal.get(Calendar.DAY_OF_WEEK)) {
                Calendar.MONDAY -> "月曜日"
                Calendar.TUESDAY -> "火曜日"
                Calendar.WEDNESDAY -> "水曜日"
                Calendar.THURSDAY -> "木曜日"
                Calendar.FRIDAY -> "金曜日"
                Calendar.SATURDAY -> "土曜日"
                else -> "日曜日"
            }
            val dayOfMonth = cal.get(Calendar.DAY_OF_MONTH)
            val month = cal.get(Calendar.MONTH) + 1
            return DeviceTelemetry(
                timeText = timeFmt.format(now),
                secondsText = secFmt.format(now),
                dateText = "$dayName, $dayOfMonth Th$month",
                jpDayLabel = jpDay,
                hourOfDay = cal.get(Calendar.HOUR_OF_DAY),
                batteryPercent = batteryPct,
                charging = isCharging
            )
        }

        val batteryReceiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent == null) return
                val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
                if (level >= 0 && scale > 0) {
                    batteryPct = ((level * 100f) / scale).toInt().coerceIn(0, 100)
                }
                val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == BatteryManager.BATTERY_STATUS_FULL
                trySend(buildSnapshot())
            }
        }

        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            appContext.registerReceiver(batteryReceiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            appContext.registerReceiver(batteryReceiver, filter)
        }

        trySend(buildSnapshot())

        val clockJob = launch {
            while (isActive) {
                delay(1000L)
                trySend(buildSnapshot())
            }
        }

        awaitClose {
            clockJob.cancel()
            try {
                appContext.unregisterReceiver(batteryReceiver)
            } catch (_: Exception) {
            }
        }
    }

    private fun readInitialBatteryPercent(): Int {
        val bm = appContext.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val cap = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
        return if (cap in 0..100) cap else 88
    }

    private fun readInitialCharging(): Boolean {
        val bm = appContext.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        return bm?.isCharging == true
    }
}
