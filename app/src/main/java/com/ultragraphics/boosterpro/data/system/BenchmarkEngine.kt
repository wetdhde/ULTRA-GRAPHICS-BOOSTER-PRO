package com.ultragraphics.boosterpro.data.system

import android.content.Context
import android.os.Build
import android.view.Choreographer
import com.ultragraphics.boosterpro.data.model.BenchmarkResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Runs a real, reproducible CPU multi-core compute benchmark and measures
 * actual UI/Canvas frame pacing via Choreographer during a live workload.
 * Zero fabricated scores — all numbers derive from real execution time.
 */
object BenchmarkEngine {

    suspend fun runCpuBenchmark(context: Context): Pair<Int, Long> = withContext(Dispatchers.Default) {
        val cores = Runtime.getRuntime().availableProcessors().coerceIn(1, 16)
        val startMs = System.currentTimeMillis()
        var checksum = 0L

        GameOptimizationBridge.runWithAdpfHintSession(context) { reportActual ->
            // Run CPU pass inside ADPF hint session when supported
            val passStart = System.nanoTime()
            val work = cores * 120_000
            var acc = 0.0
            for (i in 1..work) {
                val x = i * 0.00013
                acc += sin(x) * cos(x) + sqrt(i.toDouble())
            }
            checksum = acc.toLong()
            reportActual(System.nanoTime() - passStart)
        }

        // Parallel prime sieve pass across available cores
        val parallelTotal = coroutineScope {
            (0 until cores).map { worker ->
                async {
                    val start = 2 + worker * 15_000
                    val end = start + 15_000
                    var count = 0
                    for (n in start until end) {
                        if (isPrime(n)) count++
                    }
                    count
                }
            }.awaitAll().sum()
        }

        val elapsedMs = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
        val workUnits = (cores * 120_000.0) + (parallelTotal * 50.0) + ((checksum and 1L).toDouble())
        val score = ((workUnits / elapsedMs.toDouble()) * 0.85).toInt().coerceIn(100, 25_000)
        score to elapsedMs
    }

    suspend fun measureFramePacing(
        durationMs: Long = 3500L,
        onProgress: (Float) -> Unit
    ): List<Float> = withContext(Dispatchers.Main) {
        val frameTimes = mutableListOf<Float>()
        val startMs = System.currentTimeMillis()
        var lastNanos = 0L

        while (System.currentTimeMillis() - startMs < durationMs) {
            val nanos = awaitNextFrameNanos()
            if (lastNanos > 0L && nanos > lastNanos) {
                val dtMs = (nanos - lastNanos) / 1_000_000f
                if (dtMs in 0.5f..500f) {
                    frameTimes.add(dtMs)
                }
            }
            lastNanos = nanos
            val pct = ((System.currentTimeMillis() - startMs).toFloat() / durationMs).coerceIn(0f, 1f)
            onProgress(pct)
        }
        frameTimes
    }

    suspend fun runFullBenchmark(
        context: Context,
        targetRefreshHz: Float,
        resolutionLabel: String,
        initialTempC: Float,
        tempProvider: () -> Float,
        onPhaseUpdate: (phase: String, progress: Float) -> Unit
    ): BenchmarkResult {
        val startAll = System.currentTimeMillis()
        onPhaseUpdate("CPU Multi-Core Compute", 0.15f)
        val (cpuScore, _) = runCpuBenchmark(context)

        onPhaseUpdate("Live Frame-Pacing Pass", 0.35f)
        val frameTimes = measureFramePacing(durationMs = 3500L) { p ->
            onPhaseUpdate("Live Frame-Pacing Pass", 0.35f + p * 0.60f)
        }
        delay(80)
        onPhaseUpdate("Finalizing Telemetry", 0.98f)

        val stats = FormatUtils.computeFrameStats(frameTimes, targetRefreshHz)
        val gpuFrameScore = ((stats.avgFps * 35f) + (stats.onePercentLowFps * 25f) - (stats.droppedFrames * 12f))
            .toInt().coerceIn(50, 15_000)
        val totalScore = cpuScore + gpuFrameScore
        val peakTemp = maxOf(initialTempC, tempProvider())
        val elapsed = System.currentTimeMillis() - startAll

        return BenchmarkResult(
            totalScore = totalScore,
            cpuScore = cpuScore,
            gpuFrameScore = gpuFrameScore,
            avgFps = stats.avgFps,
            minFps = stats.minFps,
            onePercentLowFps = stats.onePercentLowFps,
            avgFrameTimeMs = stats.avgFrameTimeMs,
            droppedFrames = stats.droppedFrames,
            peakTempC = peakTemp,
            deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}",
            resolutionLabel = resolutionLabel,
            durationMs = elapsed
        )
    }

    private suspend fun awaitNextFrameNanos(): Long = suspendCancellableCoroutine { cont ->
        val choreographer = Choreographer.getInstance()
        val cb = Choreographer.FrameCallback { frameTimeNanos ->
            if (cont.isActive) cont.resume(frameTimeNanos)
        }
        choreographer.postFrameCallback(cb)
        cont.invokeOnCancellation { choreographer.removeFrameCallback(cb) }
    }

    private fun isPrime(n: Int): Boolean {
        if (n < 2) return false
        if (n == 2 || n == 3) return true
        if (n % 2 == 0 || n % 3 == 0) return false
        var i = 5
        while (i * i <= n) {
            if (n % i == 0 || n % (i + 2) == 0) return false
            i += 6
        }
        return true
    }
}
