package com.ultragraphics.boosterpro.ui

import android.app.Application
import android.content.Context
import android.graphics.drawable.Drawable
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ultragraphics.boosterpro.UltraGraphicsApp
import com.ultragraphics.boosterpro.data.json.JsonImportResult
import com.ultragraphics.boosterpro.data.json.ProfileJsonCodec
import com.ultragraphics.boosterpro.data.model.AppSettings
import com.ultragraphics.boosterpro.data.model.BenchmarkResult
import com.ultragraphics.boosterpro.data.model.DeviceHardwareInfo
import com.ultragraphics.boosterpro.data.model.GameInfo
import com.ultragraphics.boosterpro.data.model.GameMetadataEntity
import com.ultragraphics.boosterpro.data.model.GameModePreference
import com.ultragraphics.boosterpro.data.model.GraphicsPreset
import com.ultragraphics.boosterpro.data.model.GraphicsProfile
import com.ultragraphics.boosterpro.data.model.LiveMetricsSample
import com.ultragraphics.boosterpro.data.model.PerformanceSession
import com.ultragraphics.boosterpro.data.model.QualityLevel
import com.ultragraphics.boosterpro.data.model.UnsupportedSettingWarning
import com.ultragraphics.boosterpro.data.system.BenchmarkEngine
import com.ultragraphics.boosterpro.data.system.GameOptimizationBridge
import com.ultragraphics.boosterpro.data.system.RecommendationEngine
import com.ultragraphics.boosterpro.service.FloatingOverlayService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppDestination(val route: String) {
    HOME("home"),
    GAMES("games"),
    GRAPHICS("graphics"),
    GPU("gpu"),
    MONITOR("monitor"),
    PROFILES("profiles"),
    HISTORY("history"),
    SETTINGS("settings")
}

data class BenchmarkUiState(
    val isRunning: Boolean = false,
    val phase: String = "",
    val progress: Float = 0f,
    val latestResult: BenchmarkResult? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as UltraGraphicsApp
    private val db = app.database
    private val profileDao = db.graphicsProfileDao()
    private val metaDao = db.gameMetadataDao()
    private val sessionDao = db.performanceSessionDao()
    private val benchmarkDao = db.benchmarkResultDao()

    val settings: StateFlow<AppSettings> = app.settingsDataStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    val profiles: StateFlow<List<GraphicsProfile>> = profileDao.observeAll()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val sessions: StateFlow<List<PerformanceSession>> = sessionDao.observeAll()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val benchmarks: StateFlow<List<BenchmarkResult>> = benchmarkDao.observeAll()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val isOverlayRunning: StateFlow<Boolean> = FloatingOverlayService.isRunning

    private val _deviceInfo = MutableStateFlow<DeviceHardwareInfo?>(null)
    val deviceInfo: StateFlow<DeviceHardwareInfo?> = _deviceInfo.asStateFlow()

    private val _installedGames = MutableStateFlow<List<GameInfo>>(emptyList())
    val installedGames: StateFlow<List<GameInfo>> = _installedGames.asStateFlow()

    private val _isScanningGames = MutableStateFlow(false)
    val isScanningGames: StateFlow<Boolean> = _isScanningGames.asStateFlow()

    private val _selectedGame = MutableStateFlow<GameInfo?>(null)
    val selectedGame: StateFlow<GameInfo?> = _selectedGame.asStateFlow()

    private val _editingProfile = MutableStateFlow(
        GraphicsProfile(name = "Global • MEDIUM", preset = GraphicsPreset.MEDIUM, isDefault = true)
    )
    val editingProfile: StateFlow<GraphicsProfile> = _editingProfile.asStateFlow()

    private val _warnings = MutableStateFlow<List<UnsupportedSettingWarning>>(emptyList())
    val warnings: StateFlow<List<UnsupportedSettingWarning>> = _warnings.asStateFlow()

    private val _liveMetrics = MutableStateFlow(LiveMetricsSample())
    val liveMetrics: StateFlow<LiveMetricsSample> = _liveMetrics.asStateFlow()

    private val _fpsHistory = MutableStateFlow<List<Float>>(emptyList())
    val fpsHistory: StateFlow<List<Float>> = _fpsHistory.asStateFlow()

    private val _ramHistory = MutableStateFlow<List<Float>>(emptyList())
    val ramHistory: StateFlow<List<Float>> = _ramHistory.asStateFlow()

    private val _tempHistory = MutableStateFlow<List<Float>>(emptyList())
    val tempHistory: StateFlow<List<Float>> = _tempHistory.asStateFlow()

    private val _isSessionActive = MutableStateFlow(false)
    val isSessionActive: StateFlow<Boolean> = _isSessionActive.asStateFlow()

    private val _sessionElapsedSec = MutableStateFlow(0L)
    val sessionElapsedSec: StateFlow<Long> = _sessionElapsedSec.asStateFlow()

    private val _sessionGameName = MutableStateFlow("Manual Session")
    val sessionGameName: StateFlow<String> = _sessionGameName.asStateFlow()

    private val _benchmarkState = MutableStateFlow(BenchmarkUiState())
    val benchmarkState: StateFlow<BenchmarkUiState> = _benchmarkState.asStateFlow()

    private val _snackbar = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbar = _snackbar.asSharedFlow()

    private val iconCache = mutableMapOf<String, Drawable?>()

    // Active session aggregation
    private var sessionStartMs = 0L
    private var sessionGamePackage: String? = null
    private var sessionFpsSamples = mutableListOf<Float>()
    private var sessionRamSamples = mutableListOf<Int>()
    private var sessionCpuSamples = mutableListOf<Float>()
    private var sessionMaxTemp = 0f
    private var sessionPeakThermal = 0
    private var sessionWarnings = 0
    private var timerJob: Job? = null
    private var monitorJob: Job? = null

    init {
        viewModelScope.launch {
            refreshDeviceInfo()
            seedDefaultProfileIfEmpty()
            rescanGames()
        }
        startLiveTelemetry()
        observeMetadataForGames()
    }

    private fun observeMetadataForGames() {
        viewModelScope.launch {
            combine(metaDao.observeAll(), profileDao.observeAll()) { metas, profs ->
                metas.associateBy { it.packageName } to profs
            }.collectLatest { (metaMap, profs) ->
                val byPkg = profs.filter { it.packageName != null }
                    .associateBy { it.packageName!! }
                val byId = profs.associateBy { it.id }
                _installedGames.value = _installedGames.value.map { g ->
                    val m = metaMap[g.packageName]
                    val active = m?.activeProfileId?.let { byId[it] } ?: byPkg[g.packageName]
                    g.copy(
                        isFavorite = m?.isFavorite ?: g.isFavorite,
                        lastLaunchedAt = m?.lastLaunchedAt ?: g.lastLaunchedAt,
                        launchCount = m?.launchCount ?: g.launchCount,
                        activeProfileId = active?.id,
                        activeProfileName = active?.name
                    )
                }
            }
        }
    }

    private fun startLiveTelemetry() {
        monitorJob?.cancel()
        monitorJob = viewModelScope.launch {
            settings.collectLatest { s ->
                app.performanceMonitor.observeMetrics(
                    intervalMs = 1000L,
                    thermalWarningEnabled = s.thermalWarningEnabled,
                    thermalThresholdC = s.thermalWarningThresholdC
                ).collectLatest { sample ->
                    _liveMetrics.value = sample
                    _fpsHistory.value = (_fpsHistory.value + sample.uiFps).takeLast(36)
                    _ramHistory.value = (_ramHistory.value + sample.ramUsedPercent.toFloat()).takeLast(36)
                    _tempHistory.value = (_tempHistory.value + sample.batteryTempCelsius).takeLast(36)

                    if (_isSessionActive.value) {
                        sessionFpsSamples.add(sample.uiFps)
                        sessionRamSamples.add(sample.ramUsedMb.toInt())
                        sample.cpuLoadPercent?.let { sessionCpuSamples.add(it) }
                        if (sample.batteryTempCelsius > sessionMaxTemp) {
                            sessionMaxTemp = sample.batteryTempCelsius
                        }
                        if (sample.thermalStatus > sessionPeakThermal) {
                            sessionPeakThermal = sample.thermalStatus
                        }
                        if (sample.isThermalWarning) sessionWarnings++
                    }
                }
            }
        }
    }

    suspend fun refreshDeviceInfo() {
        val info = withContext(Dispatchers.Default) { app.gpuAnalyzer.analyze() }
        _deviceInfo.value = info
        recomputeWarnings()
    }

    fun triggerDeviceRefresh() {
        viewModelScope.launch { refreshDeviceInfo() }
    }

    private suspend fun seedDefaultProfileIfEmpty() {
        val info = _deviceInfo.value ?: return
        if (profileDao.count() == 0) {
            val recommendedPreset = RecommendationEngine.recommendedDefaultPreset(info)
            val seeded = RecommendationEngine.buildPresetProfile(
                device = info,
                preset = recommendedPreset,
                game = null,
                customName = "Global • ${recommendedPreset.name} (Recommended)"
            ).copy(isDefault = true)
            val id = profileDao.insert(seeded)
            _editingProfile.value = seeded.copy(id = id)
            recomputeWarnings()
        } else {
            val def = profileDao.getDefaultProfile()
            if (def != null) {
                _editingProfile.value = def
                recomputeWarnings()
            }
        }
    }

    fun rescanGames() {
        viewModelScope.launch {
            _isScanningGames.value = true
            val profs = profiles.value
            val byPkg = profs.filter { it.packageName != null }.associateBy { it.packageName!! }
            val byId = profs.associateBy { it.id }
            val scanned = app.gameDetector.scanInstalledGames(
                metadataMap = emptyMap(),
                profileByPackage = byPkg,
                profileById = byId
            )
            _installedGames.value = scanned
            _isScanningGames.value = false
        }
    }

    fun getGameIcon(packageName: String): Drawable? {
        return iconCache.getOrPut(packageName) {
            app.gameDetector.loadAppIcon(packageName)
        }
    }

    fun toggleFavoriteGame(game: GameInfo) {
        viewModelScope.launch {
            val existing = metaDao.get(game.packageName) ?: GameMetadataEntity(game.packageName)
            metaDao.upsert(existing.copy(isFavorite = !game.isFavorite))
        }
    }

    fun selectGameForEditing(game: GameInfo?) {
        _selectedGame.value = game
        viewModelScope.launch {
            val info = _deviceInfo.value ?: app.gpuAnalyzer.analyze().also { _deviceInfo.value = it }
            if (game == null) {
                val def = profileDao.getDefaultProfile()
                    ?: RecommendationEngine.buildPresetProfile(info, GraphicsPreset.MEDIUM)
                _editingProfile.value = def
            } else {
                val existing = game.activeProfileId?.let { profileDao.getById(it) }
                    ?: profileDao.getLatestForPackage(game.packageName)
                _editingProfile.value = existing ?: RecommendationEngine.buildPresetProfile(
                    device = info,
                    preset = RecommendationEngine.recommendedDefaultPreset(info),
                    game = game
                )
            }
            recomputeWarnings()
        }
    }

    fun applyPresetToEditor(preset: GraphicsPreset) {
        val info = _deviceInfo.value ?: return
        val current = _editingProfile.value
        val rebuilt = RecommendationEngine.buildPresetProfile(
            device = info,
            preset = preset,
            game = _selectedGame.value,
            customName = if (current.isDefault) current.name else null
        )
        _editingProfile.value = rebuilt.copy(
            id = current.id,
            isDefault = current.isDefault,
            isFavorite = current.isFavorite,
            createdAt = current.createdAt
        )
        recomputeWarnings()
    }

    fun updateEditingProfile(transform: (GraphicsProfile) -> GraphicsProfile) {
        val info = _deviceInfo.value
        val updated = transform(_editingProfile.value).let { p ->
            if (info != null) {
                p.copy(
                    recommendedResolution = RecommendationEngine.calculateScaledResolution(
                        info.displayWidthPx,
                        info.displayHeightPx,
                        p.resolutionScalePercent
                    ),
                    updatedAt = System.currentTimeMillis()
                )
            } else p.copy(updatedAt = System.currentTimeMillis())
        }
        _editingProfile.value = updated
        recomputeWarnings()
    }

    fun setTextureQuality(q: QualityLevel) = updateEditingProfile {
        it.copy(textureQuality = q, preset = GraphicsPreset.CUSTOM)
    }

    fun setShadowQuality(q: QualityLevel) = updateEditingProfile {
        it.copy(shadowQuality = q, preset = GraphicsPreset.CUSTOM)
    }

    fun setAntiAliasing(q: QualityLevel) = updateEditingProfile {
        it.copy(antiAliasing = q, preset = GraphicsPreset.CUSTOM)
    }

    fun setEffectsQuality(q: QualityLevel) = updateEditingProfile {
        it.copy(effectsQuality = q, preset = GraphicsPreset.CUSTOM)
    }

    fun setTargetFps(fps: Int) = updateEditingProfile {
        it.copy(targetFps = fps, preset = GraphicsPreset.CUSTOM)
    }

    fun setRenderScale(pct: Int) = updateEditingProfile {
        it.copy(resolutionScalePercent = pct.coerceIn(50, 100), preset = GraphicsPreset.CUSTOM)
    }

    fun setGameModePref(pref: GameModePreference) = updateEditingProfile {
        it.copy(gameModePreference = pref)
    }

    fun setAdpfEnabled(enabled: Boolean) = updateEditingProfile {
        it.copy(adpfHintEnabled = enabled)
    }

    fun saveEditingProfile(message: String = "Graphics profile saved") {
        viewModelScope.launch {
            val profile = _editingProfile.value.copy(updatedAt = System.currentTimeMillis())
            val id = profileDao.insert(profile)
            val saved = profile.copy(id = id)
            _editingProfile.value = saved
            saved.packageName?.let { pkg ->
                val meta = metaDao.get(pkg) ?: GameMetadataEntity(pkg)
                metaDao.upsert(meta.copy(activeProfileId = id))
            }
            _snackbar.tryEmit(message)
        }
    }

    fun duplicateProfile(profile: GraphicsProfile) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val copy = profile.copy(
                id = 0,
                name = "${profile.name} (Copy)",
                isDefault = false,
                createdAt = now,
                updatedAt = now
            )
            profileDao.insert(copy)
            _snackbar.tryEmit("Profile duplicated")
        }
    }

    fun createNewProfile(name: String, preset: GraphicsPreset, game: GameInfo?) {
        val info = _deviceInfo.value ?: return
        viewModelScope.launch {
            val created = RecommendationEngine.buildPresetProfile(
                device = info,
                preset = preset,
                game = game,
                customName = name.ifBlank { "Custom • ${preset.name}" }
            )
            val id = profileDao.insert(created)
            _editingProfile.value = created.copy(id = id)
            _selectedGame.value = game
            recomputeWarnings()
            _snackbar.tryEmit("Profile created")
        }
    }

    fun deleteProfile(profile: GraphicsProfile) {
        viewModelScope.launch {
            if (profile.isDefault) {
                _snackbar.tryEmit("Cannot delete the default global profile")
                return@launch
            }
            profileDao.delete(profile)
            _snackbar.tryEmit("Profile deleted")
        }
    }

    fun activateProfileForEditor(profile: GraphicsProfile) {
        _editingProfile.value = profile
        _selectedGame.value = profile.packageName?.let { pkg ->
            _installedGames.value.firstOrNull { it.packageName == pkg }
        }
        recomputeWarnings()
    }

    fun resetEditingProfileToRecommended() {
        val info = _deviceInfo.value ?: return
        val recPreset = RecommendationEngine.recommendedDefaultPreset(info)
        applyPresetToEditor(recPreset)
        _snackbar.tryEmit("Reset to hardware-recommended defaults")
    }

    fun exportProfileToUri(context: Context, uri: Uri, profile: GraphicsProfile) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val jsonText = ProfileJsonCodec.exportProfile(profile)
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(jsonText.toByteArray(Charsets.UTF_8))
                }
                _snackbar.tryEmit("Profile JSON exported")
            } catch (e: Exception) {
                _snackbar.tryEmit("Export failed: ${e.message}")
            }
        }
    }

    fun importProfileFromUri(context: Context, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: run {
                        _snackbar.tryEmit("Could not read selected file")
                        return@launch
                    }
                when (val result = ProfileJsonCodec.importProfile(raw)) {
                    is JsonImportResult.Success -> {
                        val id = profileDao.insert(result.profile)
                        _editingProfile.value = result.profile.copy(id = id)
                        recomputeWarnings()
                        val extra = if (result.warnings.isNotEmpty()) " (${result.warnings.size} warning(s))" else ""
                        _snackbar.tryEmit("Imported '${result.profile.name}'$extra")
                    }
                    is JsonImportResult.Failure -> {
                        _snackbar.tryEmit("Import error: ${result.reason}")
                    }
                }
            } catch (e: Exception) {
                _snackbar.tryEmit("Import failed: ${e.message}")
            }
        }
    }

    fun launchGame(game: GameInfo) {
        val ok = GameOptimizationBridge.launchGame(app, game.packageName)
        if (ok) {
            viewModelScope.launch {
                val meta = metaDao.get(game.packageName) ?: GameMetadataEntity(game.packageName)
                metaDao.upsert(
                    meta.copy(
                        lastLaunchedAt = System.currentTimeMillis(),
                        launchCount = meta.launchCount + 1
                    )
                )
            }
            if (settings.value.autoStartSessionTimer) {
                startSession(game.appName, game.packageName)
                _snackbar.tryEmit("${game.appName} launched — session timer started")
            }
        } else {
            _snackbar.tryEmit("Unable to open launch intent for ${game.appName}")
        }
    }

    fun startSession(gameName: String = "Manual Session", packageName: String? = null) {
        if (_isSessionActive.value) return
        _isSessionActive.value = true
        _sessionGameName.value = gameName
        sessionGamePackage = packageName
        sessionStartMs = System.currentTimeMillis()
        _sessionElapsedSec.value = 0L
        sessionFpsSamples.clear()
        sessionRamSamples.clear()
        sessionCpuSamples.clear()
        sessionMaxTemp = _liveMetrics.value.batteryTempCelsius
        sessionPeakThermal = _liveMetrics.value.thermalStatus
        sessionWarnings = 0

        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (_isSessionActive.value) {
                _sessionElapsedSec.value = ((System.currentTimeMillis() - sessionStartMs) / 1000L).coerceAtLeast(0L)
                delay(1000L)
            }
        }
    }

    fun stopSessionAndSave() {
        if (!_isSessionActive.value) return
        _isSessionActive.value = false
        timerJob?.cancel()
        val endMs = System.currentTimeMillis()
        val durationSec = ((endMs - sessionStartMs) / 1000L).coerceAtLeast(1L)

        val avgFps = if (sessionFpsSamples.isNotEmpty()) sessionFpsSamples.average().toFloat() else _liveMetrics.value.uiFps
        val minFps = sessionFpsSamples.minOrNull() ?: avgFps
        val maxFps = sessionFpsSamples.maxOrNull() ?: avgFps
        val avgRam = if (sessionRamSamples.isNotEmpty()) sessionRamSamples.average().toInt() else _liveMetrics.value.ramUsedMb.toInt()
        val peakRam = sessionRamSamples.maxOrNull() ?: avgRam
        val avgCpu = if (sessionCpuSamples.isNotEmpty()) sessionCpuSamples.average().toFloat() else null

        viewModelScope.launch {
            sessionDao.insert(
                PerformanceSession(
                    gamePackage = sessionGamePackage,
                    gameName = _sessionGameName.value,
                    startTimeMs = sessionStartMs,
                    endTimeMs = endMs,
                    durationSec = durationSec,
                    avgFps = avgFps,
                    minFps = minFps,
                    maxFps = maxFps,
                    avgRamUsedMb = avgRam,
                    peakRamUsedMb = peakRam,
                    maxBatteryTempC = sessionMaxTemp,
                    peakThermalStatus = sessionPeakThermal,
                    avgCpuLoadPct = avgCpu,
                    warningCount = sessionWarnings
                )
            )
            _snackbar.tryEmit("Session saved to history")
        }
    }

    fun runBenchmark() {
        if (_benchmarkState.value.isRunning) return
        viewModelScope.launch {
            val info = _deviceInfo.value ?: app.gpuAnalyzer.analyze().also { _deviceInfo.value = it }
            _benchmarkState.value = BenchmarkUiState(isRunning = true, phase = "Initializing", progress = 0.05f)
            val result = BenchmarkEngine.runFullBenchmark(
                context = app,
                targetRefreshHz = info.currentRefreshRateHz,
                resolutionLabel = "${info.displayWidthPx}x${info.displayHeightPx}",
                initialTempC = info.batteryTempCelsius,
                tempProvider = { app.gpuAnalyzer.queryBatteryTempCelsius() }
            ) { phase, progress ->
                _benchmarkState.value = _benchmarkState.value.copy(phase = phase, progress = progress)
            }
            benchmarkDao.insert(result)
            _benchmarkState.value = BenchmarkUiState(
                isRunning = false,
                phase = "Complete",
                progress = 1f,
                latestResult = result
            )
            _snackbar.tryEmit("Benchmark complete — Score: ${result.totalScore}")
        }
    }

    fun toggleOverlay(context: Context, onPermissionNeeded: () -> Unit) {
        if (FloatingOverlayService.isRunning.value) {
            FloatingOverlayService.stop(context)
            viewModelScope.launch { app.settingsDataStore.setOverlayEnabled(false) }
            return
        }
        if (!GameOptimizationBridge.canDrawOverlays(context)) {
            onPermissionNeeded()
            return
        }
        val started = FloatingOverlayService.start(context)
        if (started) {
            viewModelScope.launch { app.settingsDataStore.setOverlayEnabled(true) }
        }
    }

    fun deleteSession(session: PerformanceSession) {
        viewModelScope.launch { sessionDao.delete(session) }
    }

    fun clearAllSessions() {
        viewModelScope.launch {
            sessionDao.clearAll()
            _snackbar.tryEmit("Sessions cleared")
        }
    }

    fun deleteBenchmark(result: BenchmarkResult) {
        viewModelScope.launch { benchmarkDao.delete(result) }
    }

    fun clearAllBenchmarks() {
        viewModelScope.launch {
            benchmarkDao.clearAll()
            _snackbar.tryEmit("Benchmarks cleared")
        }
    }

    // Settings updates
    fun setLanguage(code: String) {
        viewModelScope.launch { app.settingsDataStore.setLanguage(code) }
    }

    fun setOverlayOpacity(v: Float) {
        viewModelScope.launch { app.settingsDataStore.setOverlayOpacity(v) }
    }

    fun setOverlayShowFps(v: Boolean) {
        viewModelScope.launch { app.settingsDataStore.setOverlayShowFps(v) }
    }

    fun setOverlayShowRam(v: Boolean) {
        viewModelScope.launch { app.settingsDataStore.setOverlayShowRam(v) }
    }

    fun setOverlayShowTemp(v: Boolean) {
        viewModelScope.launch { app.settingsDataStore.setOverlayShowTemp(v) }
    }

    fun setOverlayShowTimer(v: Boolean) {
        viewModelScope.launch { app.settingsDataStore.setOverlayShowTimer(v) }
    }

    fun setThermalWarningEnabled(v: Boolean) {
        viewModelScope.launch { app.settingsDataStore.setThermalWarningEnabled(v) }
    }

    fun setThermalThreshold(v: Float) {
        viewModelScope.launch { app.settingsDataStore.setThermalWarningThreshold(v) }
    }

    fun setAutoStartTimer(v: Boolean) {
        viewModelScope.launch { app.settingsDataStore.setAutoStartTimer(v) }
    }

    fun buildHardwareReportText(): String {
        val info = _deviceInfo.value ?: return "Hardware info not ready yet."
        return app.gpuAnalyzer.buildTextReport(info)
    }

    fun notifyMessage(msg: String) {
        _snackbar.tryEmit(msg)
    }

    private fun recomputeWarnings() {
        val info = _deviceInfo.value ?: return
        _warnings.value = RecommendationEngine.validateProfile(
            profile = _editingProfile.value,
            device = info,
            game = _selectedGame.value
        )
    }
}
