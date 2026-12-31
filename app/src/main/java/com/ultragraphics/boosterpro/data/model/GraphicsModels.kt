package com.ultragraphics.boosterpro.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
enum class GraphicsPreset {
    LOW, MEDIUM, HIGH, ULTRA, CUSTOM
}

@Serializable
enum class QualityLevel {
    OFF, LOW, MEDIUM, HIGH, ULTRA
}

@Serializable
enum class GameModePreference {
    STANDARD, PERFORMANCE, BATTERY
}

@Serializable
enum class GpuTier {
    ENTRY, MIDRANGE, UPPER_MID, FLAGSHIP, UNKNOWN
}

@Serializable
data class UnsupportedSettingWarning(
    val field: String,
    val message: String,
    val severity: WarningSeverity = WarningSeverity.WARNING
)

@Serializable
enum class WarningSeverity {
    INFO, WARNING, CRITICAL
}

@Entity(tableName = "graphics_profiles")
@Serializable
data class GraphicsProfile(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val packageName: String? = null,
    val preset: GraphicsPreset = GraphicsPreset.MEDIUM,
    val resolutionScalePercent: Int = 85,
    val recommendedResolution: String = "1920x1200",
    val targetFps: Int = 60,
    val textureQuality: QualityLevel = QualityLevel.MEDIUM,
    val shadowQuality: QualityLevel = QualityLevel.LOW,
    val antiAliasing: QualityLevel = QualityLevel.LOW,
    val effectsQuality: QualityLevel = QualityLevel.MEDIUM,
    val gameModePreference: GameModePreference = GameModePreference.PERFORMANCE,
    val adpfHintEnabled: Boolean = true,
    val notes: String = "",
    val isDefault: Boolean = false,
    val isFavorite: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "game_metadata")
data class GameMetadataEntity(
    @PrimaryKey
    val packageName: String,
    val isFavorite: Boolean = false,
    val activeProfileId: Long? = null,
    val lastLaunchedAt: Long? = null,
    val launchCount: Int = 0
)

@Entity(tableName = "performance_sessions")
data class PerformanceSession(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val gamePackage: String? = null,
    val gameName: String,
    val startTimeMs: Long,
    val endTimeMs: Long,
    val durationSec: Long,
    val avgFps: Float,
    val minFps: Float,
    val maxFps: Float,
    val avgRamUsedMb: Int,
    val peakRamUsedMb: Int,
    val maxBatteryTempC: Float,
    val peakThermalStatus: Int,
    val avgCpuLoadPct: Float?,
    val warningCount: Int,
    val sourceNote: String = "Choreographer UI frame pacing & public system telemetry"
)

@Entity(tableName = "benchmark_results")
data class BenchmarkResult(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val totalScore: Int,
    val cpuScore: Int,
    val gpuFrameScore: Int,
    val avgFps: Float,
    val minFps: Float,
    val onePercentLowFps: Float,
    val avgFrameTimeMs: Float,
    val droppedFrames: Int,
    val peakTempC: Float,
    val deviceModel: String,
    val resolutionLabel: String,
    val durationMs: Long,
    val timestamp: Long = System.currentTimeMillis()
)

data class KnownGameEntry(
    val packageName: String,
    val displayName: String,
    val category: String,
    val maxKnownFps: Int,
    val supportsUltraTextures: Boolean,
    val supportsHighShadows: Boolean,
    val notes: String
)

data class GameInfo(
    val packageName: String,
    val appName: String,
    val versionName: String,
    val versionCode: Long,
    val categoryLabel: String,
    val isKnownGame: Boolean,
    val maxSupportedFpsHint: Int,
    val supportsUltraTextures: Boolean,
    val supportsHighShadows: Boolean,
    val detectedGameMode: Int? = null,
    val gameModeLabel: String = "Unavailable",
    val isFavorite: Boolean = false,
    val activeProfileId: Long? = null,
    val activeProfileName: String? = null,
    val lastLaunchedAt: Long? = null,
    val launchCount: Int = 0,
    val knownNotes: String = ""
)

data class DeviceHardwareInfo(
    val gpuVendor: String,
    val gpuRenderer: String,
    val openglEsVersion: String,
    val glslVersion: String,
    val glExtensionsCount: Int,
    val vulkanSupported: Boolean,
    val vulkanVersionName: String,
    val vulkanFeatureLevel: Int,
    val gpuTier: GpuTier,
    val cpuModel: String,
    val cpuCores: Int,
    val cpuAbi: String,
    val cpuMaxFreqMhz: Int,
    val ramTotalMb: Long,
    val ramAvailableMb: Long,
    val ramUsedPercent: Int,
    val displayWidthPx: Int,
    val displayHeightPx: Int,
    val displayDensityDpi: Int,
    val currentRefreshRateHz: Float,
    val supportedRefreshRatesHz: List<Float>,
    val androidVersionName: String,
    val sdkInt: Int,
    val manufacturer: String,
    val model: String,
    val brand: String,
    val hardware: String,
    val thermalStatus: Int,
    val thermalStatusLabel: String,
    val batteryTempCelsius: Float,
    val gameModeApiSupported: Boolean,
    val adpfSupported: Boolean,
    val isRedmiPad2Match: Boolean,
    val deviceSummary: String
)

data class LiveMetricsSample(
    val timestampMs: Long = System.currentTimeMillis(),
    val uiFps: Float = 0f,
    val frameTimeMs: Float = 0f,
    val ramUsedMb: Long = 0L,
    val ramTotalMb: Long = 0L,
    val ramUsedPercent: Int = 0,
    val cpuLoadPercent: Float? = null,
    val batteryTempCelsius: Float = 0f,
    val thermalStatus: Int = 0,
    val thermalStatusLabel: String = "Nominal",
    val isThermalWarning: Boolean = false
)

data class AppSettings(
    val languageCode: String = "en",
    val overlayEnabled: Boolean = false,
    val overlayShowFps: Boolean = true,
    val overlayShowRam: Boolean = true,
    val overlayShowTemp: Boolean = true,
    val overlayShowTimer: Boolean = true,
    val overlayOpacity: Float = 0.88f,
    val thermalWarningEnabled: Boolean = true,
    val thermalWarningThresholdC: Float = 42.0f,
    val autoStartSessionTimer: Boolean = true
)
