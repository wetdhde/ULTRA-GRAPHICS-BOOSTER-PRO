package com.ultragraphics.boosterpro.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.ultragraphics.boosterpro.BuildConfig
import com.ultragraphics.boosterpro.R
import com.ultragraphics.boosterpro.data.model.AppSettings
import com.ultragraphics.boosterpro.data.system.GameOptimizationBridge
import com.ultragraphics.boosterpro.ui.components.NeonCard
import com.ultragraphics.boosterpro.ui.components.SectionHeader
import com.ultragraphics.boosterpro.ui.components.StatusPill
import com.ultragraphics.boosterpro.ui.theme.NeonColors

@Composable
fun AppSettingsScreen(
    settings: AppSettings,
    onLanguageChange: (String) -> Unit,
    onOverlayOpacityChange: (Float) -> Unit,
    onShowFpsChange: (Boolean) -> Unit,
    onShowRamChange: (Boolean) -> Unit,
    onShowTempChange: (Boolean) -> Unit,
    onShowTimerChange: (Boolean) -> Unit,
    onThermalWarningToggle: (Boolean) -> Unit,
    onThermalThresholdChange: (Float) -> Unit,
    onAutoStartTimerToggle: (Boolean) -> Unit
) {
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(title = stringResource(R.string.settings_title), accent = NeonColors.CyanNeon)
        }

        // Language & RTL
        item {
            NeonCard(accentColor = NeonColors.CyanNeon) {
                Text(stringResource(R.string.language_label), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilterChip(
                        selected = settings.languageCode == "en",
                        onClick = { onLanguageChange("en") },
                        label = { Text(stringResource(R.string.language_en)) }
                    )
                    FilterChip(
                        selected = settings.languageCode == "ar",
                        onClick = { onLanguageChange("ar") },
                        label = { Text(stringResource(R.string.language_ar)) }
                    )
                }
            }
        }

        // Overlay HUD customization
        item {
            NeonCard(accentColor = NeonColors.BlueNeon) {
                Text(stringResource(R.string.overlay_section), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(stringResource(R.string.overlay_opacity), style = MaterialTheme.typography.bodyMedium)
                    StatusPill("${(settings.overlayOpacity * 100).toInt()}%", NeonColors.CyanNeon)
                }
                Slider(
                    value = settings.overlayOpacity,
                    onValueChange = onOverlayOpacityChange,
                    valueRange = 0.4f..1.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = NeonColors.CyanNeon,
                        activeTrackColor = NeonColors.CyanNeon
                    )
                )
                SettingToggleRow(stringResource(R.string.show_fps), settings.overlayShowFps, onShowFpsChange)
                SettingToggleRow(stringResource(R.string.show_ram), settings.overlayShowRam, onShowRamChange)
                SettingToggleRow(stringResource(R.string.show_temp), settings.overlayShowTemp, onShowTempChange)
                SettingToggleRow(stringResource(R.string.show_timer), settings.overlayShowTimer, onShowTimerChange)
            }
        }

        // Thermal & Safety
        item {
            NeonCard(accentColor = NeonColors.RedNeon) {
                Text(stringResource(R.string.thermal_section), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                SettingToggleRow(
                    stringResource(R.string.thermal_warnings_toggle),
                    settings.thermalWarningEnabled,
                    onThermalWarningToggle
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(stringResource(R.string.thermal_threshold), style = MaterialTheme.typography.bodyMedium)
                    StatusPill("${settings.thermalWarningThresholdC.toInt()}°C", NeonColors.RedNeon)
                }
                Slider(
                    value = settings.thermalWarningThresholdC,
                    onValueChange = onThermalThresholdChange,
                    valueRange = 36f..50f,
                    steps = 13,
                    colors = SliderDefaults.colors(
                        thumbColor = NeonColors.RedNeon,
                        activeTrackColor = NeonColors.RedNeon
                    )
                )
                SettingToggleRow(
                    stringResource(R.string.auto_timer_toggle),
                    settings.autoStartSessionTimer,
                    onAutoStartTimerToggle
                )
            }
        }

        // System Shortcuts
        item {
            NeonCard(accentColor = NeonColors.CyanNeon) {
                Text(stringResource(R.string.system_shortcuts), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { GameOptimizationBridge.openDisplaySettings(context) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.open_display_settings))
                    }
                    OutlinedButton(
                        onClick = { GameOptimizationBridge.openOverlayPermissionSettings(context) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.open_overlay_settings))
                    }
                    OutlinedButton(
                        onClick = { GameOptimizationBridge.openDeveloperOptions(context) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.open_dev_options))
                    }
                }
            }
        }

        // About & Safety Policy
        item {
            NeonCard(accentColor = NeonColors.SafeEmerald) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.about_section), style = MaterialTheme.typography.titleMedium)
                    StatusPill("v${BuildConfig.VERSION_NAME}", NeonColors.SafeEmerald)
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.safety_policy_body),
                    style = MaterialTheme.typography.bodySmall.copy(color = NeonColors.TextSecondary)
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "MIT License • ${BuildConfig.APPLICATION_ID}",
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
        item { Spacer(Modifier.height(18.dp)) }
    }
}

@Composable
private fun SettingToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = NeonColors.TextPrimary,
            modifier = Modifier.weight(1f)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
