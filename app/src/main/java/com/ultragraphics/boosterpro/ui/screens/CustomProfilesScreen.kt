package com.ultragraphics.boosterpro.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import com.ultragraphics.boosterpro.data.model.GraphicsPreset
import com.ultragraphics.boosterpro.data.model.GraphicsProfile
import com.ultragraphics.boosterpro.ui.components.NeonCard
import com.ultragraphics.boosterpro.ui.components.SectionHeader
import com.ultragraphics.boosterpro.ui.components.StatusPill
import com.ultragraphics.boosterpro.ui.theme.NeonColors

@Composable
fun CustomProfilesScreen(
    profiles: List<GraphicsProfile>,
    onCreateProfile: (name: String, preset: GraphicsPreset) -> Unit,
    onEditProfile: (GraphicsProfile) -> Unit,
    onDuplicateProfile: (GraphicsProfile) -> Unit,
    onDeleteProfile: (GraphicsProfile) -> Unit,
    onExportJson: (GraphicsProfile) -> Unit,
    onImportJson: () -> Unit
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var newPreset by remember { mutableStateOf(GraphicsPreset.MEDIUM) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "${stringResource(R.string.profiles_title)} (${profiles.size})",
                accent = NeonColors.CyanNeon
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { showCreateDialog = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonColors.CyanNeon,
                        contentColor = NeonColors.Obsidian
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.Add, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.create_profile))
                }
                OutlinedButton(
                    onClick = onImportJson,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.Upload, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.import_json))
                }
            }
        }

        if (profiles.isEmpty()) {
            item {
                NeonCard(accentColor = NeonColors.BlueNeon) {
                    Text(stringResource(R.string.no_profiles_found), style = MaterialTheme.typography.bodyMedium)
                }
            }
        } else {
            items(profiles, key = { it.id }) { profile ->
                NeonCard(
                    accentColor = if (profile.isDefault) NeonColors.SafeEmerald else NeonColors.RedNeon,
                    glowIntensity = if (profile.isDefault) 0.35f else 0.22f
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile.name,
                                color = NeonColors.TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.5.sp
                            )
                            Text(
                                text = profile.packageName ?: stringResource(R.string.global_profile_label),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        if (profile.isDefault) {
                            StatusPill(stringResource(R.string.default_badge), NeonColors.SafeEmerald)
                        } else {
                            StatusPill(profile.preset.name, NeonColors.CyanNeon)
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusPill("${profile.resolutionScalePercent}% • ${profile.recommendedResolution}", NeonColors.BlueNeon)
                        StatusPill("${profile.targetFps} FPS", NeonColors.RedNeon)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "TEX: ${profile.textureQuality.name} • SHD: ${profile.shadowQuality.name} • AA: ${profile.antiAliasing.name} • FX: ${profile.effectsQuality.name}",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace
                    )

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(onClick = { onEditProfile(profile) }) {
                            Icon(Icons.Outlined.Tune, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.configure))
                        }
                        Row {
                            IconButton(onClick = { onExportJson(profile) }) {
                                Icon(Icons.Outlined.Download, contentDescription = "Export JSON", tint = NeonColors.CyanNeon)
                            }
                            IconButton(onClick = { onDuplicateProfile(profile) }) {
                                Icon(Icons.Outlined.ContentCopy, contentDescription = "Duplicate", tint = NeonColors.BlueNeon)
                            }
                            if (!profile.isDefault) {
                                IconButton(onClick = { onDeleteProfile(profile) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", tint = NeonColors.RedNeon)
                                }
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(18.dp)) }
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = NeonColors.CardElevated,
            title = { Text(stringResource(R.string.create_profile)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text(stringResource(R.string.profile_name_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(stringResource(R.string.preset_label), style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(GraphicsPreset.LOW, GraphicsPreset.MEDIUM, GraphicsPreset.HIGH, GraphicsPreset.ULTRA).forEach { p ->
                            FilterChip(
                                selected = newPreset == p,
                                onClick = { newPreset = p },
                                label = { Text(p.name, fontSize = 10.sp) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateProfile(newName.trim(), newPreset)
                        newName = ""
                        showCreateDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonColors.CyanNeon, contentColor = NeonColors.Obsidian)
                ) {
                    Text(stringResource(R.string.save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}
