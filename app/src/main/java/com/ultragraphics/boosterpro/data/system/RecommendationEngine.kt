package com.ultragraphics.boosterpro.data.system

import com.ultragraphics.boosterpro.data.model.DeviceHardwareInfo
import com.ultragraphics.boosterpro.data.model.GameInfo
import com.ultragraphics.boosterpro.data.model.GameModePreference
import com.ultragraphics.boosterpro.data.model.GpuTier
import com.ultragraphics.boosterpro.data.model.GraphicsPreset
import com.ultragraphics.boosterpro.data.model.GraphicsProfile
import com.ultragraphics.boosterpro.data.model.KnownGameCatalog
import com.ultragraphics.boosterpro.data.model.QualityLevel
import com.ultragraphics.boosterpro.data.model.UnsupportedSettingWarning
import com.ultragraphics.boosterpro.data.model.WarningSeverity
import kotlin.math.roundToInt

/**
 * Pure Kotlin recommendation and validation engine.
 * Calculates realistic resolution scales, presets, FPS targets, and flags
 * unsupported or risky combinations based on real hardware specs.
 */
object RecommendationEngine {

    fun classifyGpuTier(renderer: String, ramTotalMb: Long): GpuTier {
        val r = renderer.lowercase()
        if (r.isBlank() || r == "unknown") return GpuTier.UNKNOWN

        val isFlagship = listOf(
            "adreno (tm) 750", "adreno (tm) 740", "adreno (tm) 830", "adreno (tm) 730",
            "immortalis-g715", "immortalis-g720", "immortalis-g925",
            "mali-g715", "mali-g720", "xclipse 940", "xclipse 920"
        ).any { r.contains(it) }
        if (isFlagship) return GpuTier.FLAGSHIP

        val isUpperMid = listOf(
            "adreno (tm) 720", "adreno (tm) 710", "adreno (tm) 660", "adreno (tm) 650",
            "adreno (tm) 642", "mali-g78", "mali-g77", "mali-g610", "mali-g615",
            "mali-g68", "mali-g710", "xclipse 530"
        ).any { r.contains(it) }
        if (isUpperMid) return GpuTier.UPPER_MID

        val isMidRange = listOf(
            "mali-g57", "mali-g52", "mali-g76", "adreno (tm) 640", "adreno (tm) 620",
            "adreno (tm) 619", "adreno (tm) 618", "adreno (tm) 616", "adreno (tm) 612",
            "adreno (tm) 610", "powervr", "apple"
        ).any { r.contains(it) }
        if (isMidRange) {
            return if (ramTotalMb >= 3800) GpuTier.MIDRANGE else GpuTier.ENTRY
        }

        return if (ramTotalMb >= 7500) GpuTier.MIDRANGE else GpuTier.ENTRY
    }

    fun calculateScaledResolution(widthPx: Int, heightPx: Int, scalePercent: Int): String {
        val safeScale = scalePercent.coerceIn(50, 100) / 100.0
        val w = ((widthPx.coerceAtLeast(640) * safeScale) / 2.0).roundToInt() * 2
        val h = ((heightPx.coerceAtLeast(360) * safeScale) / 2.0).roundToInt() * 2
        return "${w}x${h}"
    }

    fun maxDisplayRefreshRateInt(device: DeviceHardwareInfo): Int {
        val max = (device.supportedRefreshRatesHz.maxOrNull() ?: device.currentRefreshRateHz)
        return when {
            max >= 115f -> 120
            max >= 85f -> 90
            max >= 55f -> 60
            else -> 60
        }
    }

    fun buildPresetProfile(
        device: DeviceHardwareInfo,
        preset: GraphicsPreset,
        game: GameInfo? = null,
        customName: String? = null
    ): GraphicsProfile {
        val known = game?.let { KnownGameCatalog.find(it.packageName) }
        val displayMaxFps = maxDisplayRefreshRateInt(device)
        val gameMaxFps = known?.maxKnownFps ?: 60
        val effectiveCap = minOf(displayMaxFps, gameMaxFps)
        val highResDisplay = device.displayWidthPx.toLong() * device.displayHeightPx.toLong() >= 2500L * 1400L

        val (scale, fps, tex, shadow, aa, effects, mode) = when (preset) {
            GraphicsPreset.LOW -> PresetTuple(
                scale = if (highResDisplay) 65 else 75,
                fps = minOf(60, effectiveCap),
                tex = QualityLevel.LOW,
                shadow = QualityLevel.OFF,
                aa = QualityLevel.OFF,
                effects = QualityLevel.LOW,
                mode = GameModePreference.PERFORMANCE
            )
            GraphicsPreset.MEDIUM -> PresetTuple(
                scale = when {
                    device.gpuTier == GpuTier.FLAGSHIP -> 90
                    highResDisplay && device.gpuTier == GpuTier.MIDRANGE -> 75
                    highResDisplay -> 70
                    else -> 85
                },
                fps = minOf(60, effectiveCap),
                tex = QualityLevel.MEDIUM,
                shadow = QualityLevel.LOW,
                aa = QualityLevel.LOW,
                effects = QualityLevel.MEDIUM,
                mode = GameModePreference.PERFORMANCE
            )
            GraphicsPreset.HIGH -> PresetTuple(
                scale = when (device.gpuTier) {
                    GpuTier.FLAGSHIP -> 100
                    GpuTier.UPPER_MID -> if (highResDisplay) 85 else 95
                    GpuTier.MIDRANGE -> if (highResDisplay) 80 else 90
                    else -> 75
                },
                fps = when (device.gpuTier) {
                    GpuTier.FLAGSHIP, GpuTier.UPPER_MID -> minOf(90, effectiveCap)
                    else -> minOf(60, effectiveCap)
                },
                tex = QualityLevel.HIGH,
                shadow = QualityLevel.MEDIUM,
                aa = QualityLevel.MEDIUM,
                effects = QualityLevel.HIGH,
                mode = GameModePreference.STANDARD
            )
            GraphicsPreset.ULTRA -> PresetTuple(
                scale = if (device.gpuTier == GpuTier.FLAGSHIP) 100 else 95,
                fps = effectiveCap,
                tex = if (known?.supportsUltraTextures == false) QualityLevel.HIGH else QualityLevel.ULTRA,
                shadow = if (known?.supportsHighShadows == false) QualityLevel.MEDIUM else QualityLevel.ULTRA,
                aa = QualityLevel.HIGH,
                effects = QualityLevel.ULTRA,
                mode = GameModePreference.PERFORMANCE
            )
            GraphicsPreset.CUSTOM -> PresetTuple(
                scale = if (highResDisplay) 80 else 90,
                fps = minOf(60, effectiveCap),
                tex = QualityLevel.MEDIUM,
                shadow = QualityLevel.LOW,
                aa = QualityLevel.LOW,
                effects = QualityLevel.MEDIUM,
                mode = GameModePreference.PERFORMANCE
            )
        }

        val name = customName ?: if (game != null) {
            "${game.appName} • ${preset.name}"
        } else {
            "Global • ${preset.name}"
        }

        val notes = buildString {
            append("Apply matching settings in the official in-game graphics menu. ")
            if (highResDisplay && device.gpuTier == GpuTier.MIDRANGE) {
                append("On 2560x1600 Mali-G57 MC2 hardware, ~75-80% render scale helps sustain smoother FPS and lower thermals. ")
            }
            if (known != null && known.notes.isNotBlank()) {
                append(known.notes)
            }
        }.trim()

        return GraphicsProfile(
            name = name,
            packageName = game?.packageName,
            preset = preset,
            resolutionScalePercent = scale,
            recommendedResolution = calculateScaledResolution(device.displayWidthPx, device.displayHeightPx, scale),
            targetFps = fps,
            textureQuality = tex,
            shadowQuality = shadow,
            antiAliasing = aa,
            effectsQuality = effects,
            gameModePreference = mode,
            adpfHintEnabled = device.adpfSupported,
            notes = notes,
            isDefault = game == null && preset == GraphicsPreset.MEDIUM
        )
    }

    fun recommendedDefaultPreset(device: DeviceHardwareInfo): GraphicsPreset {
        return when (device.gpuTier) {
            GpuTier.FLAGSHIP -> GraphicsPreset.HIGH
            GpuTier.UPPER_MID -> GraphicsPreset.HIGH
            GpuTier.MIDRANGE -> GraphicsPreset.MEDIUM
            GpuTier.ENTRY -> GraphicsPreset.LOW
            GpuTier.UNKNOWN -> GraphicsPreset.MEDIUM
        }
    }

    fun validateProfile(
        profile: GraphicsProfile,
        device: DeviceHardwareInfo,
        game: GameInfo? = null
    ): List<UnsupportedSettingWarning> {
        val warnings = mutableListOf<UnsupportedSettingWarning>()
        val displayMaxFps = maxDisplayRefreshRateInt(device)
        val known = game?.let { KnownGameCatalog.find(it.packageName) }

        if (profile.targetFps > displayMaxFps) {
            warnings.add(
                UnsupportedSettingWarning(
                    field = "targetFps",
                    message = "Target ${profile.targetFps} FPS exceeds your display's max detected refresh rate (${displayMaxFps} Hz). Frames above ${displayMaxFps} Hz cannot be shown on screen.",
                    severity = WarningSeverity.WARNING
                )
            )
        }

        if (known != null && profile.targetFps > known.maxKnownFps) {
            warnings.add(
                UnsupportedSettingWarning(
                    field = "targetFps",
                    message = "${known.displayName} typically caps official FPS at ${known.maxKnownFps} FPS.",
                    severity = WarningSeverity.WARNING
                )
            )
        }

        if (known != null && !known.supportsUltraTextures && profile.textureQuality == QualityLevel.ULTRA) {
            warnings.add(
                UnsupportedSettingWarning(
                    field = "textureQuality",
                    message = "${known.displayName} does not expose Ultra texture packs in its standard official menu.",
                    severity = WarningSeverity.INFO
                )
            )
        }

        if (known != null && !known.supportsHighShadows && profile.shadowQuality >= QualityLevel.HIGH) {
            warnings.add(
                UnsupportedSettingWarning(
                    field = "shadowQuality",
                    message = "High/Ultra dynamic shadows may be unsupported in ${known.displayName}.",
                    severity = WarningSeverity.INFO
                )
            )
        }

        val highResDisplay = device.displayWidthPx.toLong() * device.displayHeightPx.toLong() >= 2500L * 1400L
        if (device.gpuTier in listOf(GpuTier.ENTRY, GpuTier.MIDRANGE) &&
            highResDisplay &&
            profile.resolutionScalePercent >= 95 &&
            (profile.preset == GraphicsPreset.ULTRA || profile.shadowQuality == QualityLevel.ULTRA)
        ) {
            warnings.add(
                UnsupportedSettingWarning(
                    field = "resolutionScalePercent",
                    message = "Native ${device.displayWidthPx}x${device.displayHeightPx} at ${profile.resolutionScalePercent}% scale with Ultra settings may cause frame drops and heat on ${device.gpuRenderer}. Recommend 75-80% scale.",
                    severity = WarningSeverity.CRITICAL
                )
            )
        }

        if (device.thermalStatus >= 2 && (profile.targetFps >= 90 || profile.preset == GraphicsPreset.ULTRA)) {
            warnings.add(
                UnsupportedSettingWarning(
                    field = "thermal",
                    message = "Device thermal state is currently elevated (${device.thermalStatusLabel}). Reduce FPS target or quality until cooled.",
                    severity = WarningSeverity.CRITICAL
                )
            )
        }

        if (profile.adpfHintEnabled && !device.adpfSupported) {
            warnings.add(
                UnsupportedSettingWarning(
                    field = "adpf",
                    message = "Android Dynamic Performance Framework (ADPF) requires Android 12 (API 31+) and vendor support.",
                    severity = WarningSeverity.INFO
                )
            )
        }

        if (!device.gameModeApiSupported && profile.gameModePreference != GameModePreference.STANDARD) {
            warnings.add(
                UnsupportedSettingWarning(
                    field = "gameMode",
                    message = "Android Game Mode API requires Android 12 (API 31+).",
                    severity = WarningSeverity.INFO
                )
            )
        }

        return warnings
    }

    private data class PresetTuple(
        val scale: Int,
        val fps: Int,
        val tex: QualityLevel,
        val shadow: QualityLevel,
        val aa: QualityLevel,
        val effects: QualityLevel,
        val mode: GameModePreference
    )
}
