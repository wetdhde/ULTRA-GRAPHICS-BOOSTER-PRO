package com.ultragraphics.boosterpro.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ultragraphics.boosterpro.R
import com.ultragraphics.boosterpro.data.model.LiveMetricsSample
import com.ultragraphics.boosterpro.data.system.FormatUtils
import com.ultragraphics.boosterpro.ui.BenchmarkUiState
import com.ultragraphics.boosterpro.ui.components.NeonCard
import com.ultragraphics.boosterpro.ui.components.NeonSparkline
import com.ultragraphics.boosterpro.ui.components.SectionHeader
import com.ultragraphics.boosterpro.ui.components.SpecRow
import com.ultragraphics.boosterpro.ui.components.StatusPill
import com.ultragraphics.boosterpro.ui.theme.NeonColors
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun PerformanceMonitorScreen(
    liveMetrics: LiveMetricsSample,
    fpsHistory: List<Float>,
    ramHistory: List<Float>,
    tempHistory: List<Float>,
    maxRefreshHz: Float,
    isSessionActive: Boolean,
    sessionElapsedSec: Long,
    sessionGameName: String,
    isOverlayRunning: Boolean,
    canDrawOverlay: Boolean,
    benchmarkState: BenchmarkUiState,
    onStartSession: () -> Unit,
    onStopSession: () -> Unit,
    onToggleOverlay: () -> Unit,
    onOpenOverlayPermission: () -> Unit,
    onRunBenchmark: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(title = stringResource(R.string.monitor_title), accent = NeonColors.CyanNeon)
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.monitor_fps_note),
                style = MaterialTheme.typography.bodySmall
            )
        }

        if (liveMetrics.isThermalWarning) {
            item {
                NeonCard(accentColor = NeonColors.RedGlow, glowIntensity = 0.5f) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.WarningAmber, null, tint = NeonColors.RedGlow)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.thermal_warning_active),
                            color = NeonColors.TextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.5.sp
                        )
                    }
                }
            }
        }

        // FPS Sparkline
        item {
            NeonCard(accentColor = NeonColors.CyanNeon, glowIntensity = 0.35f) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.live_fps), style = MaterialTheme.typography.titleMedium)
                    StatusPill(
                        text = "${liveMetrics.uiFps.toInt()} FPS (${String.format("%.1f", liveMetrics.frameTimeMs)} ms)",
                        color = NeonColors.CyanNeon
                    )
                }
                Spacer(Modifier.height(8.dp))
                NeonSparkline(
                    data = fpsHistory,
                    color = NeonColors.CyanNeon,
                    minValue = 0f,
                    maxValue = maxRefreshHz.coerceAtLeast(60f)
                )
            }
        }

        // RAM + CPU + Thermal
        item {
            NeonCard(accentColor = NeonColors.BlueNeon) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.live_ram), style = MaterialTheme.typography.titleMedium)
                    StatusPill(
                        "${liveMetrics.ramUsedPercent}% • ${FormatUtils.formatRamMb(liveMetrics.ramUsedMb)}",
                        NeonColors.BlueNeon
                    )
                }
                Spacer(Modifier.height(8.dp))
                NeonSparkline(ramHistory, NeonColors.BlueNeon, 0f, 100f)
                Spacer(Modifier.height(10.dp))
                SpecRow(
                    stringResource(R.string.live_cpu),
                    liveMetrics.cpuLoadPercent?.let { "${it.toInt()}%" } ?: stringResource(R.string.restricted_by_os),
                    if (liveMetrics.cpuLoadPercent != null) NeonColors.CyanNeon else NeonColors.TextMuted
                )
                SpecRow(
                    stringResource(R.string.live_temp),
                    FormatUtils.formatTemp(liveMetrics.batteryTempCelsius),
                    if (liveMetrics.isThermalWarning) NeonColors.RedNeon else NeonColors.AmberWarn
                )
                SpecRow(
                    stringResource(R.string.live_thermal),
                    "${liveMetrics.thermalStatusLabel} (${liveMetrics.thermalStatus})",
                    if (liveMetrics.thermalStatus >= 2) NeonColors.RedNeon else NeonColors.SafeEmerald
                )
                if (tempHistory.any { it > 0f }) {
                    Spacer(Modifier.height(6.dp))
                    NeonSparkline(tempHistory, NeonColors.RedNeon, 20f, 55f)
                }
            }
        }

        // Gaming Session Timer
        item {
            NeonCard(accentColor = NeonColors.RedNeon) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(stringResource(R.string.session_timer), style = MaterialTheme.typography.titleMedium)
                        Text(sessionGameName, style = MaterialTheme.typography.bodySmall)
                    }
                    Text(
                        text = FormatUtils.formatDuration(sessionElapsedSec),
                        color = if (isSessionActive) NeonColors.RedNeon else NeonColors.TextPrimary,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.Monospace
                    )
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { if (isSessionActive) onStopSession() else onStartSession() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSessionActive) NeonColors.RedGlow else NeonColors.CyanNeon,
                        contentColor = if (isSessionActive) Color.White else NeonColors.Obsidian
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(if (isSessionActive) Icons.Outlined.Stop else Icons.Outlined.PlayArrow, null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(if (isSessionActive) R.string.stop else R.string.start))
                }
            }
        }

        // Floating Overlay Control
        item {
            NeonCard(accentColor = NeonColors.CyanNeon) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Outlined.Layers, null, tint = NeonColors.CyanNeon)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.floating_overlay), style = MaterialTheme.typography.titleMedium)
                    }
                    StatusPill(
                        text = if (isOverlayRunning) "ON" else "OFF",
                        color = if (isOverlayRunning) NeonColors.SafeEmerald else NeonColors.TextMuted
                    )
                }
                Spacer(Modifier.height(8.dp))
                if (!canDrawOverlay) {
                    Text(
                        text = stringResource(R.string.overlay_permission_needed),
                        style = MaterialTheme.typography.bodySmall.copy(color = NeonColors.AmberWarn)
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onOpenOverlayPermission,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.grant_permission), color = NeonColors.AmberWarn)
                    }
                } else {
                    Button(
                        onClick = onToggleOverlay,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isOverlayRunning) NeonColors.RedGlow else NeonColors.BlueNeon,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(if (isOverlayRunning) R.string.action_overlay_off else R.string.action_overlay_on))
                    }
                }
            }
        }

        // Real Benchmark Card
        item {
            NeonCard(accentColor = NeonColors.RedNeon, glowIntensity = 0.35f) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Speed, null, tint = NeonColors.RedNeon)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.benchmark_title), style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(6.dp))
                Text(stringResource(R.string.benchmark_desc), style = MaterialTheme.typography.bodySmall)

                if (benchmarkState.isRunning) {
                    Spacer(Modifier.height(10.dp))
                    BenchmarkParticleWorkload()
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "${benchmarkState.phase} (${(benchmarkState.progress * 100).toInt()}%)",
                        color = NeonColors.CyanNeon,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { benchmarkState.progress },
                        modifier = Modifier.fillMaxWidth().height(6.dp),
                        color = NeonColors.RedNeon,
                        trackColor = NeonColors.BorderDim
                    )
                }

                benchmarkState.latestResult?.let { res ->
                    Spacer(Modifier.height(10.dp))
                    SpecRow("Total Score", "${res.totalScore}", NeonColors.CyanNeon)
                    SpecRow("CPU / Frame Score", "${res.cpuScore} / ${res.gpuFrameScore}")
                    SpecRow("Avg / 1% Low FPS", "${res.avgFps} / ${res.onePercentLowFps} FPS")
                    SpecRow("Frame Time / Drops", "${res.avgFrameTimeMs} ms / ${res.droppedFrames} drops")
                    SpecRow("Peak Battery Temp", FormatUtils.formatTemp(res.peakTempC), NeonColors.AmberWarn)
                }

                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = onRunBenchmark,
                    enabled = !benchmarkState.isRunning,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonColors.RedNeon,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(
                            if (benchmarkState.isRunning) R.string.benchmark_running else R.string.benchmark_start
                        ),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        item { Spacer(Modifier.height(18.dp)) }
    }
}

@Composable
private fun BenchmarkParticleWorkload() {
    var phase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        while (true) {
            withFrameNanos { nanos ->
                phase = (nanos / 1_000_000_000.0 % 62.8318).toFloat()
            }
        }
    }
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(92.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(NeonColors.Obsidian)
            .padding(4.dp)
    ) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val rx = size.width * 0.42f
        val ry = size.height * 0.36f
        for (i in 0 until 64) {
            val angle = phase * 2.2f + i * 0.24f
            val x = cx + cos(angle) * rx * (0.4f + 0.6f * sin(angle * 0.7f + i))
            val y = cy + sin(angle * 1.3f) * ry
            drawCircle(
                color = if (i % 2 == 0) NeonColors.CyanNeon.copy(alpha = 0.85f) else NeonColors.RedNeon.copy(alpha = 0.8f),
                radius = 4f + (i % 4),
                center = Offset(x, y)
            )
        }
    }
}
