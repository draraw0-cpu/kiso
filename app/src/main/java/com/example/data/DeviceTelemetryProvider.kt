package com.example.data

import android.app.ActivityManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.display.DisplayManager
import android.os.BatteryManager
import android.os.Build
import android.view.Display
import com.example.model.DeviceTelemetry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

class DeviceTelemetryProvider(private val context: Context) {

    private val appContext = context.applicationContext

    @Volatile
    private var lastBatteryPct: Int = readInitialBatteryPercent()

    @Volatile
    private var lastBatteryTempC: Float = 32.0f

    @Volatile
    private var lastCharging: Boolean = readInitialCharging()

    fun readNow(): DeviceTelemetry = buildSnapshot()

    fun observeTelemetry(): Flow<DeviceTelemetry> = callbackFlow {
        val batteryReceiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent == null) return
                val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
                if (level >= 0 && scale > 0) {
                    lastBatteryPct = ((level * 100f) / scale).toInt().coerceIn(0, 100)
                }
                val tempTenths = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1)
                if (tempTenths > 0) {
                    lastBatteryTempC = (tempTenths / 10f).coerceIn(10f, 70f)
                }
                val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                lastCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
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

        // Tick cleanly every 15s (or right after minute boundary) instead of 1Hz to eliminate jank
        val clockJob = launch(Dispatchers.Default) {
            while (isActive) {
                val nowMs = System.currentTimeMillis()
                val msUntilNextMinute = 60_000L - (nowMs % 60_000L)
                val sleepMs = minOf(msUntilNextMinute + 150L, 15_000L)
                delay(sleepMs)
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
    }.distinctUntilChanged()

    private fun buildSnapshot(): DeviceTelemetry {
        val cal = Calendar.getInstance()
        val now = Date()
        val timeFmt = SimpleDateFormat("HH:mm", Locale.getDefault())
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
        val (ramPct, ramAvailGb, ramTotalGb) = readRamStats()
        val hz = readRefreshRateHz()

        return DeviceTelemetry(
            timeText = timeFmt.format(now),
            dateText = "$dayName, $dayOfMonth Th$month",
            jpDayLabel = jpDay,
            hourOfDay = cal.get(Calendar.HOUR_OF_DAY),
            batteryPercent = lastBatteryPct,
            batteryTempC = lastBatteryTempC,
            charging = lastCharging,
            ramUsedPercent = ramPct,
            ramAvailableGb = ramAvailGb,
            ramTotalGb = ramTotalGb,
            refreshRateHz = hz
        )
    }

    private fun readRamStats(): Triple<Int, Float, Float> {
        val am = appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            ?: return Triple(45, 4.0f, 8.0f)
        val memInfo = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memInfo)
        val total = memInfo.totalMem.coerceAtLeast(1L)
        val avail = memInfo.availMem.coerceIn(0L, total)
        val usedPct = (((total - avail) * 100.0) / total.toDouble()).roundToInt().coerceIn(1, 99)
        val gb = 1024f * 1024f * 1024f
        val availGb = ((avail / gb) * 10f).roundToInt() / 10f
        val totalGb = ((total / gb) * 10f).roundToInt() / 10f
        return Triple(usedPct, availGb, totalGb.coerceAtLeast(1f))
    }

    private fun readRefreshRateHz(): Int {
        val dm = appContext.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
        val display = dm?.getDisplay(Display.DEFAULT_DISPLAY)
        val rate = display?.refreshRate ?: 60f
        return rate.roundToInt().coerceIn(60, 240)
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
