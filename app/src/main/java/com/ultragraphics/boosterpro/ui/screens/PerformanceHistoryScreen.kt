package com.ultragraphics.boosterpro.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ultragraphics.boosterpro.R
import com.ultragraphics.boosterpro.data.model.BenchmarkResult
import com.ultragraphics.boosterpro.data.model.PerformanceSession
import com.ultragraphics.boosterpro.data.system.FormatUtils
import com.ultragraphics.boosterpro.ui.components.NeonCard
import com.ultragraphics.boosterpro.ui.components.SectionHeader
import com.ultragraphics.boosterpro.ui.components.SpecRow
import com.ultragraphics.boosterpro.ui.components.StatusPill
import com.ultragraphics.boosterpro.ui.theme.NeonColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PerformanceHistoryScreen(
    sessions: List<PerformanceSession>,
    benchmarks: List<BenchmarkResult>,
    onDeleteSession: (PerformanceSession) -> Unit,
    onClearSessions: () -> Unit,
    onDeleteBenchmark: (BenchmarkResult) -> Unit,
    onClearBenchmarks: () -> Unit
) {
    var tabIndex by remember { mutableIntStateOf(0) }
    val dateFmt = remember { SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()) }

    val totalPlaySec = sessions.sumOf { it.durationSec }
    val peakTemp = maxOf(
        sessions.maxOfOrNull { it.maxBatteryTempC } ?: 0f,
        benchmarks.maxOfOrNull { it.peakTempC } ?: 0f
    )
    val bestScore = benchmarks.maxOfOrNull { it.totalScore } ?: 0

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(title = stringResource(R.string.history_title), accent = NeonColors.RedNeon) {
                TextButton(
                    onClick = { if (tabIndex == 0) onClearSessions() else onClearBenchmarks() }
                ) {
                    Text(stringResource(R.string.clear_history), color = NeonColors.RedNeon)
                }
            }
        }

        // KPI Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KpiMiniCard(stringResource(R.string.total_sessions), "${sessions.size}", NeonColors.CyanNeon, Modifier.weight(1f))
                KpiMiniCard(stringResource(R.string.total_playtime), FormatUtils.formatDuration(totalPlaySec), NeonColors.BlueNeon, Modifier.weight(1f))
                KpiMiniCard(stringResource(R.string.peak_temp), FormatUtils.formatTemp(peakTemp), NeonColors.AmberWarn, Modifier.weight(1f))
                KpiMiniCard(stringResource(R.string.best_score), if (bestScore > 0) "$bestScore" else "—", NeonColors.RedNeon, Modifier.weight(1f))
            }
        }

        item {
            TabRow(
                selectedTabIndex = tabIndex,
                containerColor = NeonColors.CardSurface,
                contentColor = NeonColors.CyanNeon
            ) {
                Tab(
                    selected = tabIndex == 0,
                    onClick = { tabIndex = 0 },
                    text = { Text("${stringResource(R.string.tab_sessions)} (${sessions.size})") }
                )
                Tab(
                    selected = tabIndex == 1,
                    onClick = { tabIndex = 1 },
                    text = { Text("${stringResource(R.string.tab_benchmarks)} (${benchmarks.size})") }
                )
            }
        }

        if (tabIndex == 0) {
            if (sessions.isEmpty()) {
                item {
                    NeonCard {
                        Text(stringResource(R.string.no_sessions_yet), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            } else {
                items(sessions, key = { it.id }) { s ->
                    NeonCard(accentColor = NeonColors.CyanNeon, glowIntensity = 0.2f) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(s.gameName, fontWeight = FontWeight.Bold, color = NeonColors.TextPrimary)
                                Text(dateFmt.format(Date(s.startTimeMs)), style = MaterialTheme.typography.bodySmall)
                            }
                            StatusPill(FormatUtils.formatDuration(s.durationSec), NeonColors.CyanNeon)
                            IconButton(onClick = { onDeleteSession(s) }) {
                                Icon(Icons.Outlined.DeleteOutline, null, tint = NeonColors.RedNeon)
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        SpecRow("Avg / Min / Max FPS", "${s.avgFps.toInt()} / ${s.minFps.toInt()} / ${s.maxFps.toInt()}")
                        SpecRow("Avg / Peak RAM", "${s.avgRamUsedMb} / ${s.peakRamUsedMb} MB")
                        SpecRow("Peak Temp / Thermal", "${FormatUtils.formatTemp(s.maxBatteryTempC)} (${FormatUtils.thermalStatusLabel(s.peakThermalStatus)})")
                        if (s.warningCount > 0) {
                            SpecRow("Thermal Warnings", "${s.warningCount}", NeonColors.RedNeon)
                        }
                    }
                }
            }
        } else {
            if (benchmarks.isEmpty()) {
                item {
                    NeonCard {
                        Text(stringResource(R.string.no_benchmarks_yet), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            } else {
                items(benchmarks, key = { it.id }) { b ->
                    NeonCard(accentColor = NeonColors.RedNeon, glowIntensity = 0.25f) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Score: ${b.totalScore}", fontWeight = FontWeight.ExtraBold, color = NeonColors.CyanNeon, fontSize = 16.sp, fontFamily = FontFamily.Monospace)
                                Text("${b.deviceModel} • ${dateFmt.format(Date(b.timestamp))}", style = MaterialTheme.typography.bodySmall)
                            }
                            IconButton(onClick = { onDeleteBenchmark(b) }) {
                                Icon(Icons.Outlined.DeleteOutline, null, tint = NeonColors.RedNeon)
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        SpecRow("CPU / Frame Score", "${b.cpuScore} / ${b.gpuFrameScore}")
                        SpecRow("Avg / 1% Low FPS", "${b.avgFps} / ${b.onePercentLowFps} FPS")
                        SpecRow("Frame Time / Drops", "${b.avgFrameTimeMs} ms / ${b.droppedFrames}")
                        SpecRow("Resolution / Peak Temp", "${b.resolutionLabel} • ${FormatUtils.formatTemp(b.peakTempC)}")
                    }
                }
            }
        }
        item { Spacer(Modifier.height(18.dp)) }
    }
}

@Composable
private fun KpiMiniCard(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    NeonCard(modifier = modifier, accentColor = color, glowIntensity = 0.2f, cornerRadius = 12.dp) {
        Text(
            text = value,
            color = color,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 14.sp,
            fontFamily = FontFamily.Monospace,
            maxLines = 1
        )
        Spacer(Modifier.width(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp),
            maxLines = 1
        )
    }
}
