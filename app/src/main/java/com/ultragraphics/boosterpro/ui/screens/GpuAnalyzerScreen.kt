package com.ultragraphics.boosterpro.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.ultragraphics.boosterpro.R
import com.ultragraphics.boosterpro.data.model.DeviceHardwareInfo
import com.ultragraphics.boosterpro.data.system.FormatUtils
import com.ultragraphics.boosterpro.ui.components.NeonCard
import com.ultragraphics.boosterpro.ui.components.SectionHeader
import com.ultragraphics.boosterpro.ui.components.SpecRow
import com.ultragraphics.boosterpro.ui.components.StatusPill
import com.ultragraphics.boosterpro.ui.theme.NeonColors

@Composable
fun GpuAnalyzerScreen(
    deviceInfo: DeviceHardwareInfo?,
    onRefresh: () -> Unit,
    onBuildReport: () -> String,
    onCopied: () -> Unit
) {
    val clipboard = LocalClipboardManager.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(title = stringResource(R.string.gpu_title), accent = NeonColors.CyanNeon) {
                if (deviceInfo != null) {
                    StatusPill(deviceInfo.gpuTier.name, NeonColors.RedNeon)
                }
            }
        }

        if (deviceInfo == null) {
            item {
                NeonCard {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    Text("Querying EGL / OpenGL ES, Vulkan, CPU, and Display APIs…")
                }
            }
        } else {
            // Graphics Hardware
            item {
                NeonCard(accentColor = NeonColors.CyanNeon, glowIntensity = 0.35f) {
                    SpecRow(stringResource(R.string.gpu_vendor), deviceInfo.gpuVendor, NeonColors.CyanNeon)
                    SpecRow(stringResource(R.string.gpu_renderer), deviceInfo.gpuRenderer, NeonColors.TextPrimary)
                    SpecRow(stringResource(R.string.opengl_version), deviceInfo.openglEsVersion)
                    SpecRow(stringResource(R.string.glsl_version), "${deviceInfo.glslVersion} (${deviceInfo.glExtensionsCount} ext)")
                    SpecRow(
                        label = stringResource(R.string.vulkan_status),
                        value = if (deviceInfo.vulkanSupported) deviceInfo.vulkanVersionName else stringResource(R.string.unsupported),
                        valueColor = if (deviceInfo.vulkanSupported) NeonColors.SafeEmerald else NeonColors.AmberWarn
                    )
                    if (deviceInfo.vulkanSupported) {
                        SpecRow(stringResource(R.string.vulkan_level), "Level ${deviceInfo.vulkanFeatureLevel}")
                    }
                    SpecRow(stringResource(R.string.gpu_tier_label), deviceInfo.gpuTier.name, NeonColors.RedNeon)
                }
            }

            // CPU & Memory
            item {
                NeonCard(accentColor = NeonColors.BlueNeon) {
                    SpecRow(stringResource(R.string.cpu_info), deviceInfo.cpuModel)
                    SpecRow(stringResource(R.string.cpu_cores), "${deviceInfo.cpuCores} cores • ${deviceInfo.cpuAbi}")
                    if (deviceInfo.cpuMaxFreqMhz > 0) {
                        SpecRow(stringResource(R.string.cpu_freq), "${deviceInfo.cpuMaxFreqMhz} MHz")
                    }
                    Spacer(Modifier.height(6.dp))
                    SpecRow(
                        stringResource(R.string.ram_status),
                        "${FormatUtils.formatRamMb(deviceInfo.ramAvailableMb)} free / ${FormatUtils.formatRamMb(deviceInfo.ramTotalMb)} (${deviceInfo.ramUsedPercent}%)"
                    )
                    LinearProgressIndicator(
                        progress = { deviceInfo.ramUsedPercent / 100f },
                        modifier = Modifier.fillMaxWidth().height(6.dp),
                        color = NeonColors.BlueNeon,
                        trackColor = NeonColors.BorderDim
                    )
                }
            }

            // Display & OS & Thermals
            item {
                NeonCard(accentColor = NeonColors.RedNeon) {
                    SpecRow(
                        stringResource(R.string.display_resolution),
                        "${deviceInfo.displayWidthPx} × ${deviceInfo.displayHeightPx} (${deviceInfo.displayDensityDpi} dpi)"
                    )
                    SpecRow(
                        stringResource(R.string.display_refresh_rates),
                        deviceInfo.supportedRefreshRatesHz.joinToString { "${it.toInt()} Hz" },
                        NeonColors.CyanNeon
                    )
                    SpecRow(stringResource(R.string.android_version), deviceInfo.androidVersionName)
                    SpecRow(
                        stringResource(R.string.thermal_status),
                        "${deviceInfo.thermalStatusLabel} (${deviceInfo.thermalStatus})",
                        if (deviceInfo.thermalStatus >= 2) NeonColors.RedNeon else NeonColors.SafeEmerald
                    )
                    SpecRow(
                        stringResource(R.string.battery_temp),
                        FormatUtils.formatTemp(deviceInfo.batteryTempCelsius),
                        NeonColors.AmberWarn
                    )
                    SpecRow(
                        stringResource(R.string.game_mode_api),
                        if (deviceInfo.gameModeApiSupported) stringResource(R.string.supported) else stringResource(R.string.unsupported),
                        if (deviceInfo.gameModeApiSupported) NeonColors.SafeEmerald else NeonColors.TextMuted
                    )
                    SpecRow(
                        stringResource(R.string.adpf_api),
                        if (deviceInfo.adpfSupported) stringResource(R.string.supported) else stringResource(R.string.unsupported),
                        if (deviceInfo.adpfSupported) NeonColors.SafeEmerald else NeonColors.TextMuted
                    )
                }
            }

            // Primary Target Reference Comparison
            item {
                NeonCard(
                    accentColor = if (deviceInfo.isRedmiPad2Match) NeonColors.SafeEmerald else NeonColors.CyanNeon
                ) {
                    Text(stringResource(R.string.device_compat_title), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (deviceInfo.isRedmiPad2Match) {
                            stringResource(R.string.target_profile_match)
                        } else {
                            stringResource(R.string.target_profile_other)
                        },
                        color = if (deviceInfo.isRedmiPad2Match) NeonColors.SafeEmerald else NeonColors.CyanNeon,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(6.dp))
                    SpecRow("Reference Target", "Xiaomi Redmi Pad 2")
                    SpecRow("Reference SoC / GPU", "Helio G100 • Mali-G57 MC2")
                    SpecRow("Reference Display", "2560 × 1600 • 8 GB RAM • ARM64")
                    SpecRow("This Device", "${deviceInfo.manufacturer} ${deviceInfo.model}")
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(onClick = onRefresh, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Outlined.Refresh, null)
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.rescan))
                    }
                    Button(
                        onClick = {
                            clipboard.setText(AnnotatedString(onBuildReport()))
                            onCopied()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonColors.CyanNeon,
                            contentColor = NeonColors.Obsidian
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.ContentCopy, null)
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.copy_report))
                    }
                }
            }
        }
        item { Spacer(Modifier.height(18.dp)) }
    }
}
