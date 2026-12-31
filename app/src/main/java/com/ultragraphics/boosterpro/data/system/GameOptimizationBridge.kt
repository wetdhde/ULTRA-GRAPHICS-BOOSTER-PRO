package com.ultragraphics.boosterpro.data.system

import android.app.GameManager
import android.app.GameState
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PerformanceHintManager
import android.os.Process
import android.provider.Settings

/**
 * Wraps safe, official Android optimization APIs without root or private APIs.
 */
object GameOptimizationBridge {

    fun reportOwnGameStateLoading(context: Context, isLoading: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            try {
                val gm = context.getSystemService(GameManager::class.java) ?: return
                val mode = if (isLoading) GameState.MODE_CONTENT else GameState.MODE_GAMEPLAY_INTERRUPTIBLE
                gm.setGameState(GameState(isLoading, mode))
            } catch (_: Throwable) {
                // Safe no-op if platform restricts non-game category
            }
        }
    }

    fun runWithAdpfHintSession(
        context: Context,
        targetDurationNanos: Long = 16_666_667L,
        block: (reportActualNanos: (Long) -> Unit) -> Unit
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val phm = context.getSystemService(PerformanceHintManager::class.java)
            val session = try {
                phm?.createHintSession(intArrayOf(Process.myTid()), targetDurationNanos)
            } catch (_: Throwable) {
                null
            }
            try {
                block { actual ->
                    try {
                        session?.reportActualWorkDuration(actual)
                    } catch (_: Throwable) {
                        // Safe no-op
                    }
                }
            } finally {
                try {
                    session?.close()
                } catch (_: Throwable) {
                    // Safe cleanup
                }
            }
        } else {
            block { }
        }
    }

    fun canDrawOverlays(context: Context): Boolean = Settings.canDrawOverlays(context)

    fun openOverlayPermissionSettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        launchSafely(context, intent)
    }

    fun openDisplaySettings(context: Context) {
        launchSafely(context, Intent(Settings.ACTION_DISPLAY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun openDeveloperOptions(context: Context) {
        launchSafely(context, Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun openAppDetails(context: Context, packageName: String) {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:$packageName")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        launchSafely(context, intent)
    }

    fun launchGame(context: Context, packageName: String): Boolean {
        return try {
            val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun launchSafely(context: Context, intent: Intent) {
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            try {
                context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (_: Exception) {
                // Ignored on minimal test devices
            }
        }
    }
}
