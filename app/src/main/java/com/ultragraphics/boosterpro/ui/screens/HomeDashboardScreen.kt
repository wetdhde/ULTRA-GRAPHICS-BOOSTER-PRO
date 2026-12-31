package com.ultragraphics.boosterpro.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.ultragraphics.boosterpro.R
import com.ultragraphics.boosterpro.data.model.DeviceHardwareInfo
import com.ultragraphics.boosterpro.data.model.GameInfo
import com.ultragraphics.boosterpro.data.model.LiveMetricsSample
import com.ultragraphics.boosterpro.data.model.PerformanceSession
import com.ultragraphics.boosterpro.data.system.FormatUtils
import com.ultragraphics.boosterpro.ui.AppDestination
import com.ultragraphics.boosterpro.ui.components.HonestyBanner
import com.ultragraphics.boosterpro.ui.components.MetricGauge
import com.ultragraphics.boosterpro.ui.components.NeonCard
import com.ultragraphics.boosterpro.ui.components.SectionHeader
import com.ultragraphics.boosterpro.ui.components.StatusPill
import com.ultragraphics.boosterpro.ui.theme.NeonColors

@Composable
fun HomeDashboardScreen(
    deviceInfo: DeviceHardwareInfo?,
    liveMetrics: LiveMetricsSample,
    games: List<GameInfo>,
    profilesCount: Int,
    recentSession: PerformanceSession?,
    isOverlayRunning: Boolean,
    isWideScreen: Boolean,
    onNavigate: (AppDestination) -> Unit,
    onRescanGames: () -> Unit,
    onToggleOverlay: () -> Unit,
    onLaunchGame: (GameInfo) -> Unit,
    onConfigureGame: (GameInfo) -> Unit,
    loadIcon: (String) -> android.graphics.drawable.Drawable?
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            // Hero Header Card
            NeonCard(
                accentColor = NeonColors.CyanNeon,
                glowIntensity = 0.4f
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.sp
                            )
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.home_subtitle),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    StatusPill(
                        text = if (deviceInfo?.isRedmiPad2Match == true) "REDMI PAD 2" else "UNIVERSAL",
                        color = if (deviceInfo?.isRedmiPad2Match == true) NeonColors.RedNeon else NeonColors.CyanNeon
                    )
                }

                Spacer(Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(NeonColors.CyanNeon, NeonColors.RedNeon, Color.Transparent)
                            )
                        )
                )
                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = deviceInfo?.let { "${it.manufacturer} ${it.model}" } ?: "Analyzing hardware…",
                            color = NeonColors.TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = deviceInfo?.let {
                                "${it.gpuRenderer} • ${it.displayWidthPx}×${it.displayHeightPx} • ${FormatUtils.formatRamMb(it.ramTotalMb)}"
                            } ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    StatusPill(
                        text = deviceInfo?.gpuTier?.name ?: "…",
                        color = NeonColors.BlueNeon
                    )
                }
            }
        }

        if (liveMetrics.isThermalWarning) {
            item {
                NeonCard(
                    accentColor = NeonColors.RedGlow,
                    glowIntensity = 0.55f,
                    cornerRadius = 14.dp
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.WarningAmber,
                            contentDescription = null,
                            tint = NeonColors.RedGlow
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.thermal_warning_active),
                            color = NeonColors.TextPrimary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        item {
            HonestyBanner()
        }

        item {
            // Live Gauges Card
            NeonCard(accentColor = NeonColors.BlueNeon, glowIntensity = 0.32f) {
                SectionHeader(
                    title = stringResource(R.string.nav_monitor),
                    accent = NeonColors.CyanNeon
                ) {
                    StatusPill(
                        text = liveMetrics.thermalStatusLabel.uppercase(),
                        color = if (liveMetrics.isThermalWarning) NeonColors.RedNeon else NeonColors.SafeEmerald
                    )
                }
                Spacer(Modifier.height(14.dp))
                val maxHz = deviceInfo?.supportedRefreshRatesHz?.maxOrNull() ?: 60f
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    MetricGauge(
                        label = stringResource(R.string.live_fps),
                        valueText = "${liveMetrics.uiFps.toInt()}",
                        subLabel = "/${maxHz.toInt()} Hz",
                        progress = (liveMetrics.uiFps / maxHz.coerceAtLeast(30f)),
                        color = NeonColors.CyanNeon
                    )
                    MetricGauge(
                        label = stringResource(R.string.live_ram),
                        valueText = "${liveMetrics.ramUsedPercent}%",
                        subLabel = "${liveMetrics.ramUsedMb / 1024}G",
                        progress = liveMetrics.ramUsedPercent / 100f,
                        color = NeonColors.BlueNeon
                    )
                    MetricGauge(
                        label = stringResource(R.string.live_temp),
                        valueText = if (liveMetrics.batteryTempCelsius > 0f) {
                            "${liveMetrics.batteryTempCelsius.toInt()}°"
                        } else "N/A",
                        subLabel = "BAT",
                        progress = (liveMetrics.batteryTempCelsius / 55f).coerceIn(0f, 1f),
                        color = if (liveMetrics.isThermalWarning) NeonColors.RedNeon else NeonColors.AmberWarn
                    )
                }
            }
        }

        item {
            // Summary Counters + Quick Actions
            if (isWideScreen) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SummaryStatCard(
                        title = stringResource(R.string.detected_games_summary),
                        value = "${games.size}",
                        icon = Icons.Outlined.SportsEsports,
                        color = NeonColors.CyanNeon,
                        modifier = Modifier.weight(1f)
                    ) { onNavigate(AppDestination.GAMES) }
                    SummaryStatCard(
                        title = stringResource(R.string.saved_profiles_summary),
                        value = "$profilesCount",
                        icon = Icons.Outlined.Tune,
                        color = NeonColors.RedNeon,
                        modifier = Modifier.weight(1f)
                    ) { onNavigate(AppDestination.PROFILES) }
                    SummaryStatCard(
                        title = stringResource(R.string.opengl_version),
                        value = deviceInfo?.openglEsVersion?.take(14) ?: "—",
                        icon = Icons.Outlined.Memory,
                        color = NeonColors.BlueNeon,
                        modifier = Modifier.weight(1f)
                    ) { onNavigate(AppDestination.GPU) }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SummaryStatCard(
                        title = stringResource(R.string.detected_games_summary),
                        value = "${games.size}",
                        icon = Icons.Outlined.SportsEsports,
                        color = NeonColors.CyanNeon,
                        modifier = Modifier.weight(1f)
                    ) { onNavigate(AppDestination.GAMES) }
                    SummaryStatCard(
                        title = stringResource(R.string.saved_profiles_summary),
                        value = "$profilesCount",
                        icon = Icons.Outlined.Tune,
                        color = NeonColors.RedNeon,
                        modifier = Modifier.weight(1f)
                    ) { onNavigate(AppDestination.PROFILES) }
                }
            }
        }

        item {
            SectionHeader(title = stringResource(R.string.quick_actions), accent = NeonColors.RedNeon)
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onRescanGames,
                    colors = ButtonDefaults.buttonColors(containerColor = NeonColors.CyanNeon, contentColor = NeonColors.Obsidian),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.action_scan_games), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Button(
                    onClick = onToggleOverlay,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isOverlayRunning) NeonColors.RedGlow else NeonColors.RedNeon,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.Layers, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(if (isOverlayRunning) R.string.action_overlay_off else R.string.action_overlay_on),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { onNavigate(AppDestination.MONITOR) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.Speed, contentDescription = null, modifier = Modifier.size(16.dp), tint = NeonColors.CyanNeon)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.action_benchmark), color = NeonColors.CyanNeon, maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onNavigate(AppDestination.GPU) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.Memory, contentDescription = null, modifier = Modifier.size(16.dp), tint = NeonColors.BlueNeon)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.action_gpu_report), color = NeonColors.BlueNeon, maxLines = 1)
                }
            }
        }

        if (games.isNotEmpty()) {
            item {
                SectionHeader(
                    title = stringResource(R.string.games_title),
                    accent = NeonColors.CyanNeon
                ) {
                    Text(
                        text = stringResource(R.string.filter_all),
                        color = NeonColors.CyanNeon,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable { onNavigate(AppDestination.GAMES) }
                    )
                }
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(games.take(8), key = { it.packageName }) { game ->
                        val bitmap = remember(game.packageName) {
                            runCatching { loadIcon(game.packageName)?.toBitmap(96, 96) }.getOrNull()
                        }
                        GameCarouselCard(
                            game = game,
                            iconBitmap = bitmap,
                            onLaunch = { onLaunchGame(game) },
                            onConfigure = { onConfigureGame(game) }
                        )
                    }
                }
            }
        }

        item {
            NeonCard(accentColor = NeonColors.RedNeon, glowIntensity = 0.2f) {
                SectionHeader(title = stringResource(R.string.recent_session), accent = NeonColors.RedNeon)
                Spacer(Modifier.height(8.dp))
                if (recentSession == null) {
                    Text(
                        text = stringResource(R.string.no_sessions_yet),
                        style = MaterialTheme.typography.bodyMedium
                    )
                } else {
                    Text(
                        text = recentSession.gameName,
                        color = NeonColors.TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Duration: ${FormatUtils.formatDuration(recentSession.durationSec)}",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "Avg ${recentSession.avgFps.toInt()} FPS • Peak ${FormatUtils.formatTemp(recentSession.maxBatteryTempC)}",
                            color = NeonColors.CyanNeon,
                            fontSize = 11.5.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(18.dp)) }
    }
}

@Composable
private fun SummaryStatCard(
    title: String,
    value: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    NeonCard(
        modifier = modifier.clickable(onClick = onClick),
        accentColor = color,
        glowIntensity = 0.25f,
        cornerRadius = 14.dp
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(8.dp))
        Text(
            text = value,
            color = NeonColors.TextPrimary,
            fontSize = 20.sp,
            fontWeight = FontWeight.ExtraBold,
            fontFamily = FontFamily.Monospace,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = title,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun GameCarouselCard(
    game: GameInfo,
    iconBitmap: Bitmap?,
    onLaunch: () -> Unit,
    onConfigure: () -> Unit
) {
    NeonCard(
        modifier = Modifier
            .width(176.dp)
            .clickable(onClick = onConfigure),
        accentColor = if (game.isKnownGame) NeonColors.CyanNeon else NeonColors.BlueNeon,
        glowIntensity = 0.25f,
        cornerRadius = 16.dp
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (iconBitmap != null) {
                Image(
                    bitmap = iconBitmap.asImageBitmap(),
                    contentDescription = game.appName,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(NeonColors.BorderDim),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.SportsEsports, null, tint = NeonColors.CyanNeon)
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = game.appName,
                    color = NeonColors.TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = game.categoryLabel,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Button(
            onClick = onLaunch,
            modifier = Modifier.fillMaxWidth().height(34.dp),
            contentPadding = PaddingValues(0.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = NeonColors.CyanNeon.copy(alpha = 0.16f),
                contentColor = NeonColors.CyanNeon
            )
        ) {
            Text(stringResource(R.string.launch), fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}
