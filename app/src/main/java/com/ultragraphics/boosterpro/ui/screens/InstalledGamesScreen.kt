package com.ultragraphics.boosterpro.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.ultragraphics.boosterpro.R
import com.ultragraphics.boosterpro.data.model.GameInfo
import com.ultragraphics.boosterpro.ui.components.NeonCard
import com.ultragraphics.boosterpro.ui.components.SectionHeader
import com.ultragraphics.boosterpro.ui.components.StatusPill
import com.ultragraphics.boosterpro.ui.theme.NeonColors

@Composable
fun InstalledGamesScreen(
    games: List<GameInfo>,
    isScanning: Boolean,
    onRescan: () -> Unit,
    onToggleFavorite: (GameInfo) -> Unit,
    onLaunchGame: (GameInfo) -> Unit,
    onConfigureGame: (GameInfo) -> Unit,
    loadIcon: (String) -> android.graphics.drawable.Drawable?
) {
    var searchQuery by remember { mutableStateOf("") }
    var filterIndex by remember { mutableIntStateOf(0) } // 0=All, 1=Known, 2=Favorites

    val filtered = remember(games, searchQuery, filterIndex) {
        games.filter { g ->
            val matchQuery = searchQuery.isBlank() ||
                g.appName.contains(searchQuery, ignoreCase = true) ||
                g.packageName.contains(searchQuery, ignoreCase = true)
            val matchFilter = when (filterIndex) {
                1 -> g.isKnownGame
                2 -> g.isFavorite
                else -> true
            }
            matchQuery && matchFilter
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "${stringResource(R.string.games_title)} (${filtered.size})",
                accent = NeonColors.CyanNeon
            ) {
                OutlinedButton(onClick = onRescan, enabled = !isScanning) {
                    if (isScanning) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Outlined.Refresh, null, modifier = Modifier.size(16.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.rescan))
                }
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Outlined.Search, null, tint = NeonColors.CyanNeon) },
                placeholder = { Text(stringResource(R.string.search_games)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = filterIndex == 0,
                    onClick = { filterIndex = 0 },
                    label = { Text(stringResource(R.string.filter_all)) }
                )
                FilterChip(
                    selected = filterIndex == 1,
                    onClick = { filterIndex = 1 },
                    label = { Text(stringResource(R.string.filter_known)) }
                )
                FilterChip(
                    selected = filterIndex == 2,
                    onClick = { filterIndex = 2 },
                    label = { Text(stringResource(R.string.filter_favorites)) }
                )
            }
        }

        if (filtered.isEmpty()) {
            item {
                NeonCard(accentColor = NeonColors.BlueNeon) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Outlined.SportsEsports,
                            contentDescription = null,
                            tint = NeonColors.CyanNeon,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.no_games_found),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        } else {
            items(filtered, key = { it.packageName }) { game ->
                val iconBitmap = remember(game.packageName) {
                    runCatching { loadIcon(game.packageName)?.toBitmap(112, 112) }.getOrNull()
                }
                NeonCard(
                    accentColor = if (game.isFavorite) NeonColors.RedNeon else NeonColors.CyanNeon,
                    glowIntensity = if (game.isKnownGame) 0.35f else 0.18f
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (iconBitmap != null) {
                            Image(
                                bitmap = iconBitmap.asImageBitmap(),
                                contentDescription = game.appName,
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(NeonColors.BorderDim),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.SportsEsports, null, tint = NeonColors.CyanNeon)
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = game.appName,
                                color = NeonColors.TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${game.categoryLabel} • v${game.versionName}",
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = game.packageName,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { onToggleFavorite(game) }) {
                            Icon(
                                imageVector = if (game.isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = "Favorite",
                                tint = if (game.isFavorite) NeonColors.RedNeon else NeonColors.TextMuted
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(
                            text = "FPS CAP ~${game.maxSupportedFpsHint}",
                            color = NeonColors.CyanNeon
                        )
                        StatusPill(
                            text = game.gameModeLabel,
                            color = NeonColors.BlueNeon
                        )
                        if (game.activeProfileName != null) {
                            StatusPill(
                                text = game.activeProfileName.take(16),
                                color = NeonColors.SafeEmerald
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onConfigureGame(game) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.Tune, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.configure))
                        }
                        Button(
                            onClick = { onLaunchGame(game) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonColors.CyanNeon,
                                contentColor = NeonColors.Obsidian
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.PlayArrow, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.launch))
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(18.dp)) }
    }
}
