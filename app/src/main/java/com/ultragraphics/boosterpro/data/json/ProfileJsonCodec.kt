package com.ultragraphics.boosterpro.data.json

import com.ultragraphics.boosterpro.data.model.GameModePreference
import com.ultragraphics.boosterpro.data.model.GraphicsPreset
import com.ultragraphics.boosterpro.data.model.GraphicsProfile
import com.ultragraphics.boosterpro.data.model.QualityLevel
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class ExportedProfilePayload(
    val schemaVersion: Int = 1,
    val app: String = "ULTRA GRAPHICS BOOSTER PRO",
    val exportedAt: Long = System.currentTimeMillis(),
    val profile: ExportedProfileDto
)

@Serializable
data class ExportedProfileDto(
    val name: String,
    val packageName: String? = null,
    val preset: String,
    val resolutionScalePercent: Int,
    val recommendedResolution: String,
    val targetFps: Int,
    val textureQuality: String,
    val shadowQuality: String,
    val antiAliasing: String,
    val effectsQuality: String,
    val gameModePreference: String = GameModePreference.PERFORMANCE.name,
    val adpfHintEnabled: Boolean = true,
    val notes: String = ""
)

sealed class JsonImportResult {
    data class Success(val profile: GraphicsProfile, val warnings: List<String> = emptyList()) : JsonImportResult()
    data class Failure(val reason: String) : JsonImportResult()
}

object ProfileJsonCodec {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun exportProfile(profile: GraphicsProfile): String {
        val payload = ExportedProfilePayload(
            profile = ExportedProfileDto(
                name = profile.name,
                packageName = profile.packageName,
                preset = profile.preset.name,
                resolutionScalePercent = profile.resolutionScalePercent.coerceIn(50, 100),
                recommendedResolution = profile.recommendedResolution,
                targetFps = profile.targetFps,
                textureQuality = profile.textureQuality.name,
                shadowQuality = profile.shadowQuality.name,
                antiAliasing = profile.antiAliasing.name,
                effectsQuality = profile.effectsQuality.name,
                gameModePreference = profile.gameModePreference.name,
                adpfHintEnabled = profile.adpfHintEnabled,
                notes = profile.notes
            )
        )
        return json.encodeToString(payload)
    }

    fun importProfile(rawJson: String): JsonImportResult {
        if (rawJson.isBlank()) {
            return JsonImportResult.Failure("File is empty.")
        }
        return try {
            val dto = try {
                json.decodeFromString<ExportedProfilePayload>(rawJson).profile
            } catch (_: Exception) {
                json.decodeFromString<ExportedProfileDto>(rawJson)
            }

            if (dto.name.isBlank()) {
                return JsonImportResult.Failure("Profile name is missing.")
            }

            val warnings = mutableListOf<String>()
            val preset = parseEnum(dto.preset, GraphicsPreset.CUSTOM) {
                warnings.add("Unknown preset '${dto.preset}', defaulted to CUSTOM.")
            }
            val scale = dto.resolutionScalePercent.coerceIn(50, 100).also {
                if (it != dto.resolutionScalePercent) {
                    warnings.add("Render scale clamped from ${dto.resolutionScalePercent}% to $it%.")
                }
            }
            val allowedFps = listOf(30, 45, 60, 90, 120)
            val fps = if (dto.targetFps in allowedFps) {
                dto.targetFps
            } else {
                val nearest = allowedFps.minByOrNull { kotlin.math.abs(it - dto.targetFps) } ?: 60
                warnings.add("Target FPS ${dto.targetFps} adjusted to supported value $nearest.")
                nearest
            }

            val texture = parseEnum(dto.textureQuality, QualityLevel.MEDIUM) {
                warnings.add("Unknown textureQuality '${dto.textureQuality}', defaulted to MEDIUM.")
            }
            val shadow = parseEnum(dto.shadowQuality, QualityLevel.LOW) {
                warnings.add("Unknown shadowQuality '${dto.shadowQuality}', defaulted to LOW.")
            }
            val aa = parseEnum(dto.antiAliasing, QualityLevel.LOW) {
                warnings.add("Unknown antiAliasing '${dto.antiAliasing}', defaulted to LOW.")
            }
            val effects = parseEnum(dto.effectsQuality, QualityLevel.MEDIUM) {
                warnings.add("Unknown effectsQuality '${dto.effectsQuality}', defaulted to MEDIUM.")
            }
            val gameMode = parseEnum(dto.gameModePreference, GameModePreference.PERFORMANCE) {
                warnings.add("Unknown gameModePreference '${dto.gameModePreference}', defaulted to PERFORMANCE.")
            }

            val now = System.currentTimeMillis()
            val profile = GraphicsProfile(
                id = 0,
                name = dto.name.trim().take(80),
                packageName = dto.packageName?.takeIf { it.isNotBlank() },
                preset = preset,
                resolutionScalePercent = scale,
                recommendedResolution = dto.recommendedResolution.ifBlank { "1920x1200" },
                targetFps = fps,
                textureQuality = texture,
                shadowQuality = shadow,
                antiAliasing = aa,
                effectsQuality = effects,
                gameModePreference = gameMode,
                adpfHintEnabled = dto.adpfHintEnabled,
                notes = dto.notes.take(1000),
                isDefault = false,
                createdAt = now,
                updatedAt = now
            )
            JsonImportResult.Success(profile, warnings)
        } catch (e: Exception) {
            JsonImportResult.Failure("Failed to parse JSON: ${e.message ?: "invalid syntax"}")
        }
    }

    private inline fun <reified T : Enum<T>> parseEnum(
        raw: String,
        fallback: T,
        onFallback: () -> Unit
    ): T {
        return try {
            enumValueOf<T>(raw.trim().uppercase())
        } catch (_: Exception) {
            onFallback()
            fallback
        }
    }
}
