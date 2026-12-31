package com.ultragraphics.boosterpro

import android.Manifest
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.FolderSpecial
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ultragraphics.boosterpro.data.model.GraphicsProfile
import com.ultragraphics.boosterpro.data.system.GameOptimizationBridge
import com.ultragraphics.boosterpro.ui.AppDestination
import com.ultragraphics.boosterpro.ui.MainViewModel
import com.ultragraphics.boosterpro.ui.screens.AppSettingsScreen
import com.ultragraphics.boosterpro.ui.screens.CustomProfilesScreen
import com.ultragraphics.boosterpro.ui.screens.GpuAnalyzerScreen
import com.ultragraphics.boosterpro.ui.screens.GraphicsSettingsScreen
import com.ultragraphics.boosterpro.ui.screens.HomeDashboardScreen
import com.ultragraphics.boosterpro.ui.screens.InstalledGamesScreen
import com.ultragraphics.boosterpro.ui.screens.PerformanceHistoryScreen
import com.ultragraphics.boosterpro.ui.screens.PerformanceMonitorScreen
import com.ultragraphics.boosterpro.ui.theme.NeonColors
import com.ultragraphics.boosterpro.ui.theme.UltraGraphicsTheme
import kotlinx.coroutines.flow.collectLatest
import java.util.Locale

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            UltraGraphicsTheme {
                UltraGraphicsRoot(viewModel = viewModel)
            }
        }
    }
}

private data class NavItem(
    val dest: AppDestination,
    val labelRes: Int,
    val icon: ImageVector
)

private val allNavItems = listOf(
    NavItem(AppDestination.HOME, R.string.nav_home, Icons.Outlined.Dashboard),
    NavItem(AppDestination.GAMES, R.string.nav_games, Icons.Outlined.SportsEsports),
    NavItem(AppDestination.GRAPHICS, R.string.nav_graphics, Icons.Outlined.Tune),
    NavItem(AppDestination.GPU, R.string.nav_gpu, Icons.Outlined.Memory),
    NavItem(AppDestination.MONITOR, R.string.nav_monitor, Icons.Outlined.Speed),
    NavItem(AppDestination.PROFILES, R.string.nav_profiles, Icons.Outlined.FolderSpecial),
    NavItem(AppDestination.HISTORY, R.string.nav_history, Icons.Outlined.History),
    NavItem(AppDestination.SETTINGS, R.string.nav_settings, Icons.Outlined.Settings)
)

@Composable
private fun rememberLocalizedContext(languageCode: String): Context {
    val base = LocalContext.current
    return remember(base, languageCode) {
        val locale = Locale(languageCode)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        base.createConfigurationContext(config)
    }
}

@Composable
fun UltraGraphicsRoot(viewModel: MainViewModel) {
    val settings by viewModel.settings.collectAsState()
    val localizedContext = rememberLocalizedContext(settings.languageCode)
    val layoutDirection = if (settings.languageCode == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr

    val deviceInfo by viewModel.deviceInfo.collectAsState()
    val games by viewModel.installedGames.collectAsState()
    val isScanning by viewModel.isScanningGames.collectAsState()
    val selectedGame by viewModel.selectedGame.collectAsState()
    val editingProfile by viewModel.editingProfile.collectAsState()
    val warnings by viewModel.warnings.collectAsState()
    val profiles by viewModel.profiles.collectAsState()
    val sessions by viewModel.sessions.collectAsState()
    val benchmarks by viewModel.benchmarks.collectAsState()
    val liveMetrics by viewModel.liveMetrics.collectAsState()
    val fpsHistory by viewModel.fpsHistory.collectAsState()
    val ramHistory by viewModel.ramHistory.collectAsState()
    val tempHistory by viewModel.tempHistory.collectAsState()
    val isSessionActive by viewModel.isSessionActive.collectAsState()
    val sessionElapsedSec by viewModel.sessionElapsedSec.collectAsState()
    val sessionGameName by viewModel.sessionGameName.collectAsState()
    val isOverlayRunning by viewModel.isOverlayRunning.collectAsState()
    val benchmarkState by viewModel.benchmarkState.collectAsState()

    var currentDestination by remember { mutableStateOf(AppDestination.HOME) }
    var pendingExportProfile by remember { mutableStateOf<GraphicsProfile?>(null) }

    val baseContext = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.snackbar.collectLatest { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* Overlay works either way; notification is optional if denied */ }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val profile = pendingExportProfile
        if (uri != null && profile != null) {
            viewModel.exportProfileToUri(baseContext, uri, profile)
        }
        pendingExportProfile = null
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importProfileFromUri(baseContext, uri)
        }
    }

    val toggleOverlaySafe = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        viewModel.toggleOverlay(baseContext) {
            GameOptimizationBridge.openOverlayPermissionSettings(baseContext)
            viewModel.notifyMessage("Enable 'Display over other apps' permission to start the HUD.")
        }
    }

    CompositionLocalProvider(
        LocalContext provides localizedContext,
        LocalLayoutDirection provides layoutDirection
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            NeonColors.BlueNeon.copy(alpha = 0.08f),
                            NeonColors.Obsidian,
                            NeonColors.RedNeon.copy(alpha = 0.06f)
                        )
                    )
                )
        ) {
            val isWideScreen = maxWidth >= 840.dp

            Scaffold(
                containerColor = androidx.compose.ui.graphics.Color.Transparent,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!isWideScreen) {
                        Column {
                            // Quick secondary screen strip so ALL 8 screens stay one tap away on phones
                            val secondaryItems = listOf(
                                allNavItems[5], // Profiles
                                allNavItems[6], // History
                                allNavItems[7]  // Settings
                            )
                            LazyRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(NeonColors.SurfaceDark.copy(alpha = 0.96f))
                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(secondaryItems) { item ->
                                    FilterChip(
                                        selected = currentDestination == item.dest,
                                        onClick = { currentDestination = item.dest },
                                        leadingIcon = { Icon(item.icon, null, modifier = Modifier.size(16.dp)) },
                                        label = { Text(stringResource(item.labelRes), fontSize = 11.sp) }
                                    )
                                }
                            }
                            NavigationBar(containerColor = NeonColors.SurfaceDark) {
                                allNavItems.take(5).forEach { item ->
                                    NavigationBarItem(
                                        selected = currentDestination == item.dest,
                                        onClick = { currentDestination = item.dest },
                                        icon = { Icon(item.icon, contentDescription = stringResource(item.labelRes)) },
                                        label = { Text(stringResource(item.labelRes), fontSize = 10.sp, maxLines = 1) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = NeonColors.CyanNeon,
                                            selectedTextColor = NeonColors.CyanNeon,
                                            indicatorColor = NeonColors.CyanNeon.copy(alpha = 0.14f),
                                            unselectedIconColor = NeonColors.TextMuted,
                                            unselectedTextColor = NeonColors.TextMuted
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (isWideScreen) {
                        NavigationRail(
                            containerColor = NeonColors.SurfaceDark,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            Spacer(Modifier.size(10.dp))
                            Text(
                                text = "UGB",
                                color = NeonColors.CyanNeon,
                                fontWeight = FontWeight.Black,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 14.sp,
                                modifier = Modifier.padding(bottom = 12.dp)
                            )
                            allNavItems.forEach { item ->
                                NavigationRailItem(
                                    selected = currentDestination == item.dest,
                                    onClick = { currentDestination = item.dest },
                                    icon = { Icon(item.icon, contentDescription = stringResource(item.labelRes)) },
                                    label = { Text(stringResource(item.labelRes), fontSize = 10.sp, maxLines = 1) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = NeonColors.CyanNeon,
                                        selectedTextColor = NeonColors.CyanNeon,
                                        indicatorColor = NeonColors.CyanNeon.copy(alpha = 0.15f),
                                        unselectedIconColor = NeonColors.TextMuted,
                                        unselectedTextColor = NeonColors.TextMuted
                                    )
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        Crossfade(targetState = currentDestination, label = "screenTransition") { dest ->
                            when (dest) {
                                AppDestination.HOME -> HomeDashboardScreen(
                                    deviceInfo = deviceInfo,
                                    liveMetrics = liveMetrics,
                                    games = games,
                                    profilesCount = profiles.size,
                                    recentSession = sessions.firstOrNull(),
                                    isOverlayRunning = isOverlayRunning,
                                    isWideScreen = isWideScreen,
                                    onNavigate = { currentDestination = it },
                                    onRescanGames = { viewModel.rescanGames() },
                                    onToggleOverlay = toggleOverlaySafe,
                                    onLaunchGame = { viewModel.launchGame(it) },
                                    onConfigureGame = {
                                        viewModel.selectGameForEditing(it)
                                        currentDestination = AppDestination.GRAPHICS
                                    },
                                    loadIcon = { viewModel.getGameIcon(it) }
                                )

                                AppDestination.GAMES -> InstalledGamesScreen(
                                    games = games,
                                    isScanning = isScanning,
                                    onRescan = { viewModel.rescanGames() },
                                    onToggleFavorite = { viewModel.toggleFavoriteGame(it) },
                                    onLaunchGame = { viewModel.launchGame(it) },
                                    onConfigureGame = {
                                        viewModel.selectGameForEditing(it)
                                        currentDestination = AppDestination.GRAPHICS
                                    },
                                    loadIcon = { viewModel.getGameIcon(it) }
                                )

                                AppDestination.GRAPHICS -> GraphicsSettingsScreen(
                                    deviceInfo = deviceInfo,
                                    games = games,
                                    selectedGame = selectedGame,
                                    profile = editingProfile,
                                    warnings = warnings,
                                    onSelectGame = { viewModel.selectGameForEditing(it) },
                                    onApplyPreset = { viewModel.applyPresetToEditor(it) },
                                    onRenderScaleChange = { viewModel.setRenderScale(it) },
                                    onTargetFpsChange = { viewModel.setTargetFps(it) },
                                    onTextureChange = { viewModel.setTextureQuality(it) },
                                    onShadowChange = { viewModel.setShadowQuality(it) },
                                    onAntiAliasingChange = { viewModel.setAntiAliasing(it) },
                                    onEffectsChange = { viewModel.setEffectsQuality(it) },
                                    onGameModeChange = { viewModel.setGameModePref(it) },
                                    onAdpfToggle = { viewModel.setAdpfEnabled(it) },
                                    onNotesChange = { txt -> viewModel.updateEditingProfile { it.copy(notes = txt) } },
                                    onNameChange = { txt -> viewModel.updateEditingProfile { it.copy(name = txt) } },
                                    onSave = { viewModel.saveEditingProfile() },
                                    onDuplicate = { viewModel.duplicateProfile(editingProfile) },
                                    onReset = { viewModel.resetEditingProfileToRecommended() }
                                )

                                AppDestination.GPU -> GpuAnalyzerScreen(
                                    deviceInfo = deviceInfo,
                                    onRefresh = { viewModel.triggerDeviceRefresh() },
                                    onBuildReport = { viewModel.buildHardwareReportText() },
                                    onCopied = { viewModel.notifyMessage("Hardware report copied to clipboard") }
                                )

                                AppDestination.MONITOR -> PerformanceMonitorScreen(
                                    liveMetrics = liveMetrics,
                                    fpsHistory = fpsHistory,
                                    ramHistory = ramHistory,
                                    tempHistory = tempHistory,
                                    maxRefreshHz = deviceInfo?.supportedRefreshRatesHz?.maxOrNull() ?: 60f,
                                    isSessionActive = isSessionActive,
                                    sessionElapsedSec = sessionElapsedSec,
                                    sessionGameName = sessionGameName,
                                    isOverlayRunning = isOverlayRunning,
                                    canDrawOverlay = GameOptimizationBridge.canDrawOverlays(baseContext),
                                    benchmarkState = benchmarkState,
                                    onStartSession = { viewModel.startSession() },
                                    onStopSession = { viewModel.stopSessionAndSave() },
                                    onToggleOverlay = toggleOverlaySafe,
                                    onOpenOverlayPermission = {
                                        GameOptimizationBridge.openOverlayPermissionSettings(baseContext)
                                    },
                                    onRunBenchmark = { viewModel.runBenchmark() }
                                )

                                AppDestination.PROFILES -> CustomProfilesScreen(
                                    profiles = profiles,
                                    onCreateProfile = { name, preset ->
                                        viewModel.createNewProfile(name, preset, selectedGame)
                                    },
                                    onEditProfile = {
                                        viewModel.activateProfileForEditor(it)
                                        currentDestination = AppDestination.GRAPHICS
                                    },
                                    onDuplicateProfile = { viewModel.duplicateProfile(it) },
                                    onDeleteProfile = { viewModel.deleteProfile(it) },
                                    onExportJson = { profile ->
                                        pendingExportProfile = profile
                                        val safeFile = profile.name.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(36)
                                        exportJsonLauncher.launch("${safeFile}.json")
                                    },
                                    onImportJson = {
                                        importJsonLauncher.launch(arrayOf("application/json", "text/plain"))
                                    }
                                )

                                AppDestination.HISTORY -> PerformanceHistoryScreen(
                                    sessions = sessions,
                                    benchmarks = benchmarks,
                                    onDeleteSession = { viewModel.deleteSession(it) },
                                    onClearSessions = { viewModel.clearAllSessions() },
                                    onDeleteBenchmark = { viewModel.deleteBenchmark(it) },
                                    onClearBenchmarks = { viewModel.clearAllBenchmarks() }
                                )

                                AppDestination.SETTINGS -> AppSettingsScreen(
                                    settings = settings,
                                    onLanguageChange = { viewModel.setLanguage(it) },
                                    onOverlayOpacityChange = { viewModel.setOverlayOpacity(it) },
                                    onShowFpsChange = { viewModel.setOverlayShowFps(it) },
                                    onShowRamChange = { viewModel.setOverlayShowRam(it) },
                                    onShowTempChange = { viewModel.setOverlayShowTemp(it) },
                                    onShowTimerChange = { viewModel.setOverlayShowTimer(it) },
                                    onThermalWarningToggle = { viewModel.setThermalWarningEnabled(it) },
                                    onThermalThresholdChange = { viewModel.setThermalThreshold(it) },
                                    onAutoStartTimerToggle = { viewModel.setAutoStartTimer(it) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
