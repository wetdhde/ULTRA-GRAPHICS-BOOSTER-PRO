package com.ultragraphics.boosterpro.data.system

import android.app.GameManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Build
import com.ultragraphics.boosterpro.data.model.GameInfo
import com.ultragraphics.boosterpro.data.model.GameMetadataEntity
import com.ultragraphics.boosterpro.data.model.GraphicsProfile
import com.ultragraphics.boosterpro.data.model.KnownGameCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Automatically detects ALL installed Android games via PackageManager:
 * 1) ApplicationInfo.category == CATEGORY_GAME (API 26+)
 * 2) Legacy ApplicationInfo.FLAG_IS_GAME
 * 3) Presence in KnownGameCatalog
 */
class GameDetector(private val context: Context) {

    @Suppress("DEPRECATION")
    suspend fun scanInstalledGames(
        metadataMap: Map<String, GameMetadataEntity> = emptyMap(),
        profileByPackage: Map<String, GraphicsProfile> = emptyMap(),
        profileById: Map<Long, GraphicsProfile> = emptyMap()
    ): List<GameInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val selfPkg = context.packageName
        val gameManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(GameManager::class.java)
        } else null

        val apps = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(0L))
            } else {
                pm.getInstalledApplications(0)
            }
        } catch (_: Exception) {
            emptyList()
        }

        apps.asSequence()
            .filter { it.packageName != selfPkg }
            .filter { app -> isGameApplication(app) }
            .mapNotNull { app ->
                val pkg = app.packageName
                val known = KnownGameCatalog.find(pkg)
                val label = try {
                    pm.getApplicationLabel(app).toString().ifBlank { known?.displayName ?: pkg }
                } catch (_: Exception) {
                    known?.displayName ?: pkg
                }

                val (versionName, versionCode) = try {
                    val pInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0L))
                    } else {
                        pm.getPackageInfo(pkg, 0)
                    }
                    val vCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        pInfo.longVersionCode
                    } else {
                        pInfo.versionCode.toLong()
                    }
                    (pInfo.versionName ?: "1.0") to vCode
                } catch (_: Exception) {
                    "1.0" to 1L
                }

                val detectedMode = readGameModeSafely(gameManager, pkg)
                val modeLabel = gameModeLabel(detectedMode)
                val meta = metadataMap[pkg]
                val activeProfile = meta?.activeProfileId?.let { profileById[it] } ?: profileByPackage[pkg]

                GameInfo(
                    packageName = pkg,
                    appName = label,
                    versionName = versionName,
                    versionCode = versionCode,
                    categoryLabel = known?.category ?: "Android Game",
                    isKnownGame = known != null,
                    maxSupportedFpsHint = known?.maxKnownFps ?: 60,
                    supportsUltraTextures = known?.supportsUltraTextures ?: true,
                    supportsHighShadows = known?.supportsHighShadows ?: true,
                    detectedGameMode = detectedMode,
                    gameModeLabel = modeLabel,
                    isFavorite = meta?.isFavorite ?: false,
                    activeProfileId = activeProfile?.id,
                    activeProfileName = activeProfile?.name,
                    lastLaunchedAt = meta?.lastLaunchedAt,
                    launchCount = meta?.launchCount ?: 0,
                    knownNotes = known?.notes ?: ""
                )
            }
            .sortedWith(
                compareByDescending<GameInfo> { it.isFavorite }
                    .thenByDescending { it.isKnownGame }
                    .thenBy { it.appName.lowercase() }
            )
            .toList()
    }

    @Suppress("DEPRECATION")
    private fun isGameApplication(app: ApplicationInfo): Boolean {
        val isCategoryGame = app.category == ApplicationInfo.CATEGORY_GAME
        val isLegacyGame = (app.flags and ApplicationInfo.FLAG_IS_GAME) != 0
        val isCatalogGame = KnownGameCatalog.isKnown(app.packageName)
        return isCategoryGame || isLegacyGame || isCatalogGame
    }

    private fun readGameModeSafely(gameManager: GameManager?, packageName: String): Int? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || gameManager == null) return null
        return try {
            // Note: getGameMode(pkg) requires MANAGE_GAME_MODE on standard devices;
            // we wrap in try/catch and honestly report OS restriction if denied.
            gameManager.gameMode
                .takeIf { packageName == context.packageName }
        } catch (_: Throwable) {
            null
        }
    }

    private fun gameModeLabel(mode: Int?): String {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return "API 31+ Required"
        return when (mode) {
            GameManager.GAME_MODE_PERFORMANCE -> "Performance"
            GameManager.GAME_MODE_BATTERY -> "Battery"
            GameManager.GAME_MODE_STANDARD -> "Standard"
            else -> "OS Managed"
        }
    }

    fun loadAppIcon(packageName: String): Drawable? {
        return try {
            context.packageManager.getApplicationIcon(packageName)
        } catch (_: Exception) {
            null
        }
    }
}
