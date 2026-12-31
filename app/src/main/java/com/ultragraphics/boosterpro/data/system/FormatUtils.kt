package com.ultragraphics.boosterpro.data.system

import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToInt

data class FrameStats(
    val avgFps: Float,
    val minFps: Float,
    val maxFps: Float,
    val onePercentLowFps: Float,
    val avgFrameTimeMs: Float,
    val droppedFrames: Int
)

object FormatUtils {

    fun thermalStatusLabel(status: Int): String = when (status) {
        0 -> "Nominal"
        1 -> "Light"
        2 -> "Moderate"
        3 -> "Severe"
        4 -> "Critical"
        5 -> "Emergency"
        6 -> "Shutdown"
        else -> "Unknown"
    }

    fun formatDuration(seconds: Long): String {
        val safe = seconds.coerceAtLeast(0L)
        val h = safe / 3600
        val m = (safe % 3600) / 60
        val s = safe % 60
        return if (h > 0) {
            String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
        } else {
            String.format(Locale.US, "%02d:%02d", m, s)
        }
    }

    fun formatTemp(tempC: Float): String {
        return if (tempC > 0f) String.format(Locale.US, "%.1f°C", tempC) else "N/A"
    }

    fun formatRamMb(mb: Long): String {
        return if (mb >= 1024L) {
            String.format(Locale.US, "%.1f GB", mb / 1024.0)
        } else {
            "$mb MB"
        }
    }

    fun computeFrameStats(frameTimesMs: List<Float>, targetRefreshHz: Float = 60f): FrameStats {
        if (frameTimesMs.isEmpty()) {
            return FrameStats(0f, 0f, 0f, 0f, 0f, 0)
        }
        val clean = frameTimesMs.filter { it > 0.1f && it < 5000f }
        if (clean.isEmpty()) {
            return FrameStats(0f, 0f, 0f, 0f, 0f, 0)
        }
        val avgMs = clean.average().toFloat()
        val avgFps = (1000f / avgMs).coerceAtMost(240f)
        val fpsValues = clean.map { (1000f / it).coerceAtMost(240f) }.sorted()
        val minFps = fpsValues.first()
        val maxFps = fpsValues.last()
        val onePercentCount = ceil(fpsValues.size * 0.01).toInt().coerceAtLeast(1)
        val onePercentLow = fpsValues.take(onePercentCount).average().toFloat()
        val dropThresholdMs = (1000f / targetRefreshHz.coerceAtLeast(30f)) * 1.45f
        val dropped = clean.count { it > dropThresholdMs }
        return FrameStats(
            avgFps = (avgFps * 10f).roundToInt() / 10f,
            minFps = (minFps * 10f).roundToInt() / 10f,
            maxFps = (maxFps * 10f).roundToInt() / 10f,
            onePercentLowFps = (onePercentLow * 10f).roundToInt() / 10f,
            avgFrameTimeMs = (avgMs * 10f).roundToInt() / 10f,
            droppedFrames = dropped
        )
    }
}
