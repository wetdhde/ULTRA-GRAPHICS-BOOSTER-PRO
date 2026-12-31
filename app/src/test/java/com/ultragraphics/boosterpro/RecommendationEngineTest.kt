package com.ultragraphics.boosterpro

import com.ultragraphics.boosterpro.data.model.DeviceHardwareInfo
import com.ultragraphics.boosterpro.data.model.GameInfo
import com.ultragraphics.boosterpro.data.model.GpuTier
import com.ultragraphics.boosterpro.data.model.GraphicsPreset
import com.ultragraphics.boosterpro.data.model.QualityLevel
import com.ultragraphics.boosterpro.data.model.WarningSeverity
import com.ultragraphics.boosterpro.data.system.RecommendationEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecommendationEngineTest {

    private fun redmiPad2(
        maxHz: Float = 90f,
        thermalStatus: Int = 0
    ) = DeviceHardwareInfo(
        gpuVendor = "ARM",
        gpuRenderer = "Mali-G57 MC2",
        openglEsVersion = "OpenGL ES 3.2",
        glslVersion = "OpenGL ES GLSL ES 3.20",
        glExtensionsCount = 95,
        vulkanSupported = true,
        vulkanVersionName = "1.3.204",
        vulkanFeatureLevel = 1,
        gpuTier = GpuTier.MIDRANGE,
        cpuModel = "MediaTek Helio G100",
        cpuCores = 8,
        cpuAbi = "arm64-v8a",
        cpuMaxFreqMhz = 2200,
        ramTotalMb = 8192,
        ramAvailableMb = 4500,
        ramUsedPercent = 45,
        displayWidthPx = 2560,
        displayHeightPx = 1600,
        displayDensityDpi = 274,
        currentRefreshRateHz = maxHz,
        supportedRefreshRatesHz = listOf(60f, maxHz).distinct(),
        androidVersionName = "Android 16 (API 36)",
        sdkInt = 36,
        manufacturer = "Xiaomi",
        model = "Redmi Pad 2",
        brand = "Redmi",
        hardware = "mt6789",
        thermalStatus = thermalStatus,
        thermalStatusLabel = if (thermalStatus >= 2) "Moderate" else "Nominal",
        batteryTempCelsius = 34.0f,
        gameModeApiSupported = true,
        adpfSupported = true,
        isRedmiPad2Match = true,
        deviceSummary = "Xiaomi Redmi Pad 2 • Mali-G57 MC2"
    )

    @Test
    fun classifyGpuTier_detectsMaliG57AsMidrange() {
        val tier = RecommendationEngine.classifyGpuTier("Mali-G57 MC2", 8192L)
        assertEquals(GpuTier.MIDRANGE, tier)
    }

    @Test
    fun classifyGpuTier_detectsFlagshipAdreno() {
        val tier = RecommendationEngine.classifyGpuTier("Adreno (TM) 750", 12288L)
        assertEquals(GpuTier.FLAGSHIP, tier)
    }

    @Test
    fun classifyGpuTier_detectsEntryLowRam() {
        val tier = RecommendationEngine.classifyGpuTier("Mali-G57 MC2", 2048L)
        assertEquals(GpuTier.ENTRY, tier)
    }

    @Test
    fun calculateScaledResolution_scalesEvenDimensions() {
        assertEquals("1920x1200", RecommendationEngine.calculateScaledResolution(2560, 1600, 75))
        assertEquals("2560x1600", RecommendationEngine.calculateScaledResolution(2560, 1600, 100))
        assertEquals("1280x800", RecommendationEngine.calculateScaledResolution(2560, 1600, 50))
    }

    @Test
    fun buildPresetProfile_mediumForRedmiPad2UsesReasonableScale() {
        val profile = RecommendationEngine.buildPresetProfile(redmiPad2(), GraphicsPreset.MEDIUM)
        assertEquals(75, profile.resolutionScalePercent)
        assertEquals("1920x1200", profile.recommendedResolution)
        assertEquals(60, profile.targetFps)
        assertEquals(QualityLevel.MEDIUM, profile.textureQuality)
    }

    @Test
    fun validateProfile_warnsWhenFpsExceedsDisplayRefreshRate() {
        val device = redmiPad2(maxHz = 60f)
        val profile = RecommendationEngine.buildPresetProfile(device, GraphicsPreset.HIGH)
            .copy(targetFps = 120)
        val warnings = RecommendationEngine.validateProfile(profile, device)
        assertTrue(warnings.any { it.field == "targetFps" && it.severity == WarningSeverity.WARNING })
    }

    @Test
    fun validateProfile_warnsCriticallyForUltraAtNative2560x1600OnMidrange() {
        val device = redmiPad2(maxHz = 90f)
        val profile = RecommendationEngine.buildPresetProfile(device, GraphicsPreset.ULTRA)
            .copy(resolutionScalePercent = 100, shadowQuality = QualityLevel.ULTRA)
        val warnings = RecommendationEngine.validateProfile(profile, device)
        assertTrue(warnings.any { it.field == "resolutionScalePercent" && it.severity == WarningSeverity.CRITICAL })
    }

    @Test
    fun validateProfile_flagsUnsupportedGameFpsCap() {
        val device = redmiPad2(maxHz = 120f)
        val freeFire = GameInfo(
            packageName = "com.dts.freefireth",
            appName = "Free Fire",
            versionName = "1.0",
            versionCode = 1L,
            categoryLabel = "Battle Royale",
            isKnownGame = true,
            maxSupportedFpsHint = 60,
            supportsUltraTextures = false,
            supportsHighShadows = true
        )
        val profile = RecommendationEngine.buildPresetProfile(device, GraphicsPreset.ULTRA, freeFire)
            .copy(targetFps = 120, textureQuality = QualityLevel.ULTRA)
        val warnings = RecommendationEngine.validateProfile(profile, device, freeFire)
        assertTrue(warnings.any { it.field == "targetFps" })
        assertTrue(warnings.any { it.field == "textureQuality" })
    }

    @Test
    fun validateProfile_flagsElevatedThermalState() {
        val device = redmiPad2(maxHz = 90f, thermalStatus = 3)
        val profile = RecommendationEngine.buildPresetProfile(device, GraphicsPreset.ULTRA)
        val warnings = RecommendationEngine.validateProfile(profile, device)
        assertTrue(warnings.any { it.field == "thermal" && it.severity == WarningSeverity.CRITICAL })
    }
}
