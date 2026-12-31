package com.ultragraphics.boosterpro.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ultragraphics.boosterpro.R
import com.ultragraphics.boosterpro.data.model.DeviceHardwareInfo
import com.ultragraphics.boosterpro.data.model.GameInfo
import com.ultragraphics.boosterpro.data.model.GameModePreference
import com.ultragraphics.boosterpro.data.model.GraphicsPreset
import com.ultragraphics.boosterpro.data.model.GraphicsProfile
import com.ultragraphics.boosterpro.data.model.QualityLevel
import com.ultragraphics.boosterpro.data.model.UnsupportedSettingWarning
import com.ultragraphics.boosterpro.data.model.WarningSeverity
import com.ultragraphics.boosterpro.ui.components.NeonCard
import com.ultragraphics.boosterpro.ui.components.SectionHeader
import com.ultragraphics.boosterpro.ui.components.SpecRow
import com.ultragraphics.boosterpro.ui.components.StatusPill
import com.ultragraphics.boosterpro.ui.theme.NeonColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GraphicsSettingsScreen(
    deviceInfo: DeviceHardwareInfo?,
    games: List<GameInfo>,
    selectedGame: GameInfo?,
    profile: GraphicsProfile,
    warnings: List<UnsupportedSettingWarning>,
    onSelectGame: (GameInfo?) -> Unit,
    onApplyPreset: (GraphicsPreset) -> Unit,
    onRenderScaleChange: (Int) -> Unit,
    onTargetFpsChange: (Int) -> Unit,
    onTextureChange: (QualityLevel) -> Unit,
    onShadowChange: (QualityLevel) -> Unit,
    onAntiAliasingChange: (QualityLevel) -> Unit,
    onEffectsChange: (QualityLevel) -> Unit,
    onGameModeChange: (GameModePreference) -> Unit,
    onAdpfToggle: (Boolean) -> Unit,
    onNotesChange: (String) -> Unit,
    onNameChange: (String) -> Unit,
    onSave: () -> Unit,
    onDuplicate: () -> Unit,
    onReset: () -> Unit
) {
    var gameMenuExpanded by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(title = stringResource(R.string.graphics_title), accent = NeonColors.CyanNeon)
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.external_note),
                style = MaterialTheme.typography.bodySmall.copy(color = NeonColors.AmberWarn)
            )
        }

        // Target Game Dropdown + Name
        item {
            NeonCard(accentColor = NeonColors.BlueNeon) {
                ExposedDropdownMenuBox(
                    expanded = gameMenuExpanded,
                    onExpandedChange = { gameMenuExpanded = it }
                ) {
                    OutlinedTextField(
                        value = selectedGame?.appName ?: stringResource(R.string.global_profile_label),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(R.string.select_game_label)) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = gameMenuExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = gameMenuExpanded,
                        onDismissRequest = { gameMenuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.global_profile_label)) },
                            onClick = {
                                onSelectGame(null)
                                gameMenuExpanded = false
                            }
                        )
                        games.forEach { game ->
                            DropdownMenuItem(
                                text = { Text(game.appName) },
                                onClick = {
                                    onSelectGame(game)
                                    gameMenuExpanded = false
                                }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = profile.name,
                    onValueChange = onNameChange,
                    label = { Text(stringResource(R.string.profile_name_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Preset selector
        item {
            NeonCard(accentColor = NeonColors.CyanNeon) {
                Text(stringResource(R.string.preset_label), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GraphicsPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = profile.preset == preset,
                            onClick = { onApplyPreset(preset) },
                            label = {
                                Text(
                                    text = preset.name,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        )
                    }
                }
            }
        }

        // Unsupported / Compatibility Warnings
        if (warnings.isNotEmpty()) {
            item {
                NeonCard(
                    accentColor = if (warnings.any { it.severity == WarningSeverity.CRITICAL }) {
                        NeonColors.RedGlow
                    } else NeonColors.AmberWarn,
                    glowIntensity = 0.45f
                ) {
                    Text(
                        text = stringResource(R.string.unsupported_warnings_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = NeonColors.AmberWarn
                    )
                    Spacer(Modifier.height(8.dp))
                    warnings.forEach { w ->
                        Row(
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = if (w.severity == WarningSeverity.INFO) Icons.Outlined.Info else Icons.Outlined.WarningAmber,
                                contentDescription = null,
                                tint = when (w.severity) {
                                    WarningSeverity.CRITICAL -> NeonColors.RedGlow
                                    WarningSeverity.WARNING -> NeonColors.AmberWarn
                                    WarningSeverity.INFO -> NeonColors.CyanNeon
                                }
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = w.message,
                                style = MaterialTheme.typography.bodySmall.copy(color = NeonColors.TextPrimary)
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                }
            }
        }

        // Resolution & Render Scale + FPS
        item {
            NeonCard(accentColor = NeonColors.RedNeon) {
                SpecRow(
                    label = stringResource(R.string.resolution_rec),
                    value = profile.recommendedResolution,
                    valueColor = NeonColors.CyanNeon
                )
                SpecRow(
                    label = stringResource(R.string.refresh_rate_info),
                    value = deviceInfo?.let {
                        "${it.currentRefreshRateHz.toInt()} Hz (Max ${it.supportedRefreshRatesHz.maxOrNull()?.toInt() ?: 60} Hz)"
                    } ?: "—"
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(stringResource(R.string.render_scale), style = MaterialTheme.typography.titleMedium)
                    StatusPill("${profile.resolutionScalePercent}%", NeonColors.CyanNeon)
                }
                Slider(
                    value = profile.resolutionScalePercent.toFloat(),
                    onValueChange = { onRenderScaleChange(it.toInt()) },
                    valueRange = 50f..100f,
                    steps = 9,
                    colors = SliderDefaults.colors(
                        thumbColor = NeonColors.CyanNeon,
                        activeTrackColor = NeonColors.CyanNeon
                    )
                )

                Spacer(Modifier.height(10.dp))
                Text(stringResource(R.string.target_fps), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(30, 45, 60, 90, 120).forEach { fps ->
                        FilterChip(
                            selected = profile.targetFps == fps,
                            onClick = { onTargetFpsChange(fps) },
                            label = { Text("$fps FPS", fontFamily = FontFamily.Monospace) }
                        )
                    }
                }
            }
        }

        // Quality Controls
        item {
            NeonCard(accentColor = NeonColors.CyanNeon) {
                QualitySelector(
                    label = stringResource(R.string.texture_quality),
                    selected = profile.textureQuality,
                    options = listOf(QualityLevel.LOW, QualityLevel.MEDIUM, QualityLevel.HIGH, QualityLevel.ULTRA),
                    onSelect = onTextureChange
                )
                Spacer(Modifier.height(10.dp))
                QualitySelector(
                    label = stringResource(R.string.shadow_quality),
                    selected = profile.shadowQuality,
                    options = QualityLevel.entries,
                    onSelect = onShadowChange
                )
                Spacer(Modifier.height(10.dp))
                QualitySelector(
                    label = stringResource(R.string.anti_aliasing),
                    selected = profile.antiAliasing,
                    options = listOf(QualityLevel.OFF, QualityLevel.LOW, QualityLevel.MEDIUM, QualityLevel.HIGH),
                    onSelect = onAntiAliasingChange
                )
                Spacer(Modifier.height(10.dp))
                QualitySelector(
                    label = stringResource(R.string.effects_quality),
                    selected = profile.effectsQuality,
                    options = listOf(QualityLevel.LOW, QualityLevel.MEDIUM, QualityLevel.HIGH, QualityLevel.ULTRA),
                    onSelect = onEffectsChange
                )
            }
        }

        // Safe Android API options
        item {
            NeonCard(accentColor = NeonColors.BlueNeon) {
                Text(stringResource(R.string.game_mode_pref), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GameModePreference.entries.forEach { gm ->
                        FilterChip(
                            selected = profile.gameModePreference == gm,
                            onClick = { onGameModeChange(gm) },
                            label = { Text(gm.name, fontFamily = FontFamily.Monospace) }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.adpf_hint), style = MaterialTheme.typography.bodyMedium, color = NeonColors.TextPrimary)
                        Text(
                            text = if (deviceInfo?.adpfSupported == true) {
                                stringResource(R.string.supported)
                            } else stringResource(R.string.unsupported),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (deviceInfo?.adpfSupported == true) NeonColors.SafeEmerald else NeonColors.TextMuted
                        )
                    }
                    Switch(
                        checked = profile.adpfHintEnabled,
                        onCheckedChange = onAdpfToggle,
                        enabled = deviceInfo?.adpfSupported == true
                    )
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = profile.notes,
                    onValueChange = onNotesChange,
                    label = { Text(stringResource(R.string.profile_notes)) },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Action Buttons
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onSave,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonColors.CyanNeon,
                        contentColor = NeonColors.Obsidian
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.Save, null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.save), fontWeight = FontWeight.Bold)
                }
                OutlinedButton(onClick = onDuplicate, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.ContentCopy, null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.duplicate))
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = onReset,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Outlined.RestartAlt, null, tint = NeonColors.RedNeon)
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.reset), color = Color(0xFFFF6B8B))
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QualitySelector(
    label: String,
    selected: QualityLevel,
    options: List<QualityLevel>,
    onSelect: (QualityLevel) -> Unit
) {
    Column {
        Text(label, style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp))
        Spacer(Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { level ->
                FilterChip(
                    selected = selected == level,
                    onClick = { onSelect(level) },
                    label = { Text(level.name, fontSize = 11.5.sp, fontFamily = FontFamily.Monospace) }
                )
            }
        }
    }
}
