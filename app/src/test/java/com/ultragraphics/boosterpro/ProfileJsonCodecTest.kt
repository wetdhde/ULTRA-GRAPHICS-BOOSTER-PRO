package com.ultragraphics.boosterpro

import com.ultragraphics.boosterpro.data.json.JsonImportResult
import com.ultragraphics.boosterpro.data.json.ProfileJsonCodec
import com.ultragraphics.boosterpro.data.model.GameModePreference
import com.ultragraphics.boosterpro.data.model.GraphicsPreset
import com.ultragraphics.boosterpro.data.model.GraphicsProfile
import com.ultragraphics.boosterpro.data.model.QualityLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileJsonCodecTest {

    @Test
    fun exportAndImport_roundTripPreservesFields() {
        val original = GraphicsProfile(
            name = "PUBG Smooth 90",
            packageName = "com.tencent.ig",
            preset = GraphicsPreset.CUSTOM,
            resolutionScalePercent = 80,
            recommendedResolution = "2048x1280",
            targetFps = 90,
            textureQuality = QualityLevel.HIGH,
            shadowQuality = QualityLevel.OFF,
            antiAliasing = QualityLevel.LOW,
            effectsQuality = QualityLevel.MEDIUM,
            gameModePreference = GameModePreference.PERFORMANCE,
            adpfHintEnabled = true,
            notes = "Competitive Redmi Pad 2 setup"
        )

        val json = ProfileJsonCodec.exportProfile(original)
        val result = ProfileJsonCodec.importProfile(json)
        assertTrue(result is JsonImportResult.Success)
        val imported = (result as JsonImportResult.Success).profile

        assertEquals(original.name, imported.name)
        assertEquals(original.packageName, imported.packageName)
        assertEquals(original.preset, imported.preset)
        assertEquals(80, imported.resolutionScalePercent)
        assertEquals(90, imported.targetFps)
        assertEquals(QualityLevel.HIGH, imported.textureQuality)
        assertEquals(QualityLevel.OFF, imported.shadowQuality)
        assertEquals(GameModePreference.PERFORMANCE, imported.gameModePreference)
        assertTrue(result.warnings.isEmpty())
    }

    @Test
    fun importProfile_clampsInvalidScaleAndFpsWithWarnings() {
        val raw = """
            {
              "name": "Clamped Test",
              "preset": "EXTREME_FAKE",
              "resolutionScalePercent": 150,
              "recommendedResolution": "2560x1600",
              "targetFps": 240,
              "textureQuality": "ULTRA",
              "shadowQuality": "LOW",
              "antiAliasing": "OFF",
              "effectsQuality": "MEDIUM"
            }
        """.trimIndent()

        val result = ProfileJsonCodec.importProfile(raw)
        assertTrue(result is JsonImportResult.Success)
        val ok = result as JsonImportResult.Success
        assertEquals(100, ok.profile.resolutionScalePercent)
        assertEquals(120, ok.profile.targetFps)
        assertEquals(GraphicsPreset.CUSTOM, ok.profile.preset)
        assertTrue(ok.warnings.size >= 3)
    }

    @Test
    fun importProfile_rejectsMalformedJson() {
        val result = ProfileJsonCodec.importProfile("{ invalid json }")
        assertTrue(result is JsonImportResult.Failure)
    }

    @Test
    fun importProfile_rejectsEmptyString() {
        val result = ProfileJsonCodec.importProfile("   ")
        assertTrue(result is JsonImportResult.Failure)
    }
}
