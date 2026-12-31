package com.ultragraphics.boosterpro.data.system

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.PowerManager
import android.view.Choreographer
import com.ultragraphics.boosterpro.data.model.LiveMetricsSample
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

/**
 * Real-time performance telemetry collector using public Android APIs:
 * - Choreographer frame callback for UI/overlay frame pacing FPS
 * - ActivityManager.MemoryInfo for RAM usage
 * - /proc/stat delta for CPU load (returns null if restricted by SELinux/OS)
 * - PowerManager.currentThermalStatus for thermal state
 * - BatteryManager sticky broadcast for battery temperature
 */
class PerformanceMonitor(private val context: Context) {

    private var prevCpuTotal = 0L
    private var prevCpuIdle = 0L

    fun observeMetrics(
        intervalMs: Long = 1000L,
        thermalWarningEnabled: Boolean = true,
        thermalThresholdC: Float = 42.0f
    ): Flow<LiveMetricsSample> = callbackFlow {
        val frameCounter = AtomicInteger(0)
        val lastResetNanos = AtomicLong(System.nanoTime())
        val lastFrameDeltaMs = AtomicLong(16L)
        val prevFrameNanos = AtomicLong(0L)

        val choreographer = Choreographer.getInstance()
        val callback = object : Choreographer.FrameCallback {
            override fun doFrame(frameTimeNanos: Long) {
                val prev = prevFrameNanos.getAndSet(frameTimeNanos)
                if (prev > 0L && frameTimeNanos > prev) {
                    lastFrameDeltaMs.set(((frameTimeNanos - prev) / 1_000_000L).coerceIn(1L, 1000L))
                }
                frameCounter.incrementAndGet()
                choreographer.postFrameCallback(this)
            }
        }
        choreographer.postFrameCallback(callback)

        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val memInfo = ActivityManager.MemoryInfo()

        val pollingJob = launch {
            while (isActive) {
                delay(intervalMs)
                val nowNanos = System.nanoTime()
                val elapsedSec = ((nowNanos - lastResetNanos.getAndSet(nowNanos)) / 1_000_000_000.0)
                    .coerceAtLeast(0.1)
                val frames = frameCounter.getAndSet(0)
                val fps = (frames / elapsedSec).toFloat().coerceIn(0f, 240f)
                val frameMs = if (fps > 0.5f) (1000f / fps) else lastFrameDeltaMs.get().toFloat()

                am?.getMemoryInfo(memInfo)
                val totalMb = memInfo.totalMem / (1024L * 1024L)
                val availMb = memInfo.availMem / (1024L * 1024L)
                val usedMb = (totalMb - availMb).coerceAtLeast(0L)
                val usedPct = if (totalMb > 0) ((usedMb * 100f) / totalMb).toInt().coerceIn(0, 100) else 0

                val thermalStatus = pm?.currentThermalStatus ?: 0
                val thermalLabel = FormatUtils.thermalStatusLabel(thermalStatus)
                val batteryTemp = readBatteryTemp()
                val cpuLoad = readCpuLoadSafely()

                val isWarning = thermalWarningEnabled &&
                    (thermalStatus >= PowerManager.THERMAL_STATUS_MODERATE ||
                        (batteryTemp > 0f && batteryTemp >= thermalThresholdC))

                trySend(
                    LiveMetricsSample(
                        timestampMs = System.currentTimeMillis(),
                        uiFps = fps,
                        frameTimeMs = frameMs,
                        ramUsedMb = usedMb,
                        ramTotalMb = totalMb,
                        ramUsedPercent = usedPct,
                        cpuLoadPercent = cpuLoad,
                        batteryTempCelsius = batteryTemp,
                        thermalStatus = thermalStatus,
                        thermalStatusLabel = thermalLabel,
                        isThermalWarning = isWarning
                    )
                )
            }
        }

        awaitClose {
            pollingJob.cancel()
            choreographer.removeFrameCallback(callback)
        }
    }

    private fun readBatteryTemp(): Float {
        return try {
            val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val tenths = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1
            if (tenths > 0) tenths / 10f else 0f
        } catch (_: Exception) {
            0f
        }
    }

    private fun readCpuLoadSafely(): Float? {
        return try {
            val statFile = File("/proc/stat")
            if (!statFile.canRead()) return null
            val firstLine = statFile.bufferedReader().use { it.readLine() } ?: return null
            if (!firstLine.startsWith("cpu ")) return null
            val parts = firstLine.trim().split(Regex("\\s+")).drop(1).mapNotNull { it.toLongOrNull() }
            if (parts.size < 4) return null
            val idle = parts[3] + (parts.getOrNull(4) ?: 0L)
            val total = parts.sum()
            val deltaTotal = total - prevCpuTotal
            val deltaIdle = idle - prevCpuIdle
            prevCpuTotal = total
            prevCpuIdle = idle
            if (deltaTotal <= 0L || total == deltaTotal) return null
            (((deltaTotal - deltaIdle).toFloat() / deltaTotal.toFloat()) * 100f).coerceIn(0f, 100f)
        } catch (_: Exception) {
            null
        }
    }
}
