package com.ultragraphics.boosterpro.data.system

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.display.DisplayManager
import android.opengl.GLES20
import android.os.BatteryManager
import android.os.Build
import android.os.PerformanceHintManager
import android.os.PowerManager
import android.util.DisplayMetrics
import android.view.Display
import android.view.WindowManager
import com.ultragraphics.boosterpro.data.model.DeviceHardwareInfo
import java.io.File
import javax.microedition.khronos.egl.EGL10
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.egl.EGLContext
import javax.microedition.khronos.egl.EGLDisplay
import javax.microedition.khronos.egl.EGLSurface

/**
 * Queries real hardware, GPU, OpenGL ES, Vulkan, CPU, RAM, display,
 * thermal, and Android gaming API capabilities without spoofing values.
 */
class GpuAnalyzer(private val context: Context) {

    private data class GlDetails(
        val vendor: String,
        val renderer: String,
        val version: String,
        val glslVersion: String,
        val extensionsCount: Int
    )

    @Volatile
    private var cachedGlDetails: GlDetails? = null

    fun analyze(): DeviceHardwareInfo {
        val gl = cachedGlDetails ?: queryOpenGlInfo().also { cachedGlDetails = it }
        val pm = context.packageManager

        val vulkanSupported = pm.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_VERSION)
        val vulkanVersionRaw = getFeatureVersion(pm, PackageManager.FEATURE_VULKAN_HARDWARE_VERSION)
        val vulkanVersionName = formatVulkanVersion(vulkanSupported, vulkanVersionRaw)
        val vulkanLevel = getFeatureVersion(pm, PackageManager.FEATURE_VULKAN_HARDWARE_LEVEL)

        val ramInfo = ActivityManager.MemoryInfo()
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        am?.getMemoryInfo(ramInfo)
        val ramTotalMb = ramInfo.totalMem / (1024L * 1024L)
        val ramAvailMb = ramInfo.availMem / (1024L * 1024L)
        val ramUsedPct = if (ramTotalMb > 0) {
            (((ramTotalMb - ramAvailMb).toFloat() / ramTotalMb.toFloat()) * 100f).toInt().coerceIn(0, 100)
        } else 0

        val (widthPx, heightPx, densityDpi, currentHz, supportedHz) = queryDisplayInfo()
        val (cpuModel, cpuMaxFreqMhz) = queryCpuInfo()
        val cpuCores = Runtime.getRuntime().availableProcessors()
        val cpuAbi = Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown"

        val thermalStatus = queryThermalStatus()
        val thermalLabel = FormatUtils.thermalStatusLabel(thermalStatus)
        val batteryTemp = queryBatteryTempCelsius()

        val gameModeApi = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        val adpfSupported = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val phm = context.getSystemService(PerformanceHintManager::class.java)
            phm != null && phm.preferredUpdateRateNanos > 0L
        } else false

        val gpuTier = RecommendationEngine.classifyGpuTier(gl.renderer, ramTotalMb)

        val isRedmiPad2Match = isRedmiPad2Hardware(
            model = Build.MODEL,
            hardware = Build.HARDWARE,
            renderer = gl.renderer,
            widthPx = widthPx,
            heightPx = heightPx
        )

        val androidVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"

        return DeviceHardwareInfo(
            gpuVendor = gl.vendor,
            gpuRenderer = gl.renderer,
            openglEsVersion = gl.version,
            glslVersion = gl.glslVersion,
            glExtensionsCount = gl.extensionsCount,
            vulkanSupported = vulkanSupported,
            vulkanVersionName = vulkanVersionName,
            vulkanFeatureLevel = if (vulkanSupported) vulkanLevel else -1,
            gpuTier = gpuTier,
            cpuModel = cpuModel,
            cpuCores = cpuCores,
            cpuAbi = cpuAbi,
            cpuMaxFreqMhz = cpuMaxFreqMhz,
            ramTotalMb = ramTotalMb,
            ramAvailableMb = ramAvailMb,
            ramUsedPercent = ramUsedPct,
            displayWidthPx = widthPx,
            displayHeightPx = heightPx,
            displayDensityDpi = densityDpi,
            currentRefreshRateHz = currentHz,
            supportedRefreshRatesHz = supportedHz,
            androidVersionName = androidVersion,
            sdkInt = Build.VERSION.SDK_INT,
            manufacturer = Build.MANUFACTURER,
            model = Build.MODEL,
            brand = Build.BRAND,
            hardware = Build.HARDWARE,
            thermalStatus = thermalStatus,
            thermalStatusLabel = thermalLabel,
            batteryTempCelsius = batteryTemp,
            gameModeApiSupported = gameModeApi,
            adpfSupported = adpfSupported,
            isRedmiPad2Match = isRedmiPad2Match,
            deviceSummary = "${Build.MANUFACTURER} ${Build.MODEL} • ${gl.renderer}"
        )
    }

    fun queryThermalStatus(): Int {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return 0
        return pm.currentThermalStatus
    }

    fun queryBatteryTempCelsius(): Float {
        return try {
            val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val tenths = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1
            if (tenths > 0) tenths / 10f else 0f
        } catch (_: Exception) {
            0f
        }
    }

    private fun queryOpenGlInfo(): GlDetails {
        val fallbackConfigEs = try {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            "OpenGL ES ${am?.deviceConfigurationInfo?.glEsVersion ?: "3.0"}"
        } catch (_: Exception) {
            "OpenGL ES 3.0"
        }

        val egl = EGLContext.getEGL() as? EGL10 ?: return GlDetails(
            vendor = "Unavailable",
            renderer = "Unavailable",
            version = fallbackConfigEs,
            glslVersion = "Unavailable",
            extensionsCount = 0
        )

        var display: EGLDisplay? = null
        var eglContext: EGLContext? = null
        var surface: EGLSurface? = null
        return try {
            display = egl.eglGetDisplay(EGL10.EGL_DEFAULT_DISPLAY)
            val version = IntArray(2)
            if (display == EGL10.EGL_NO_DISPLAY || !egl.eglInitialize(display, version)) {
                return GlDetails("Unavailable", "Unavailable", fallbackConfigEs, "Unavailable", 0)
            }

            val configAttribs = intArrayOf(
                EGL10.EGL_RENDERABLE_TYPE, 4, // EGL_OPENGL_ES2_BIT
                EGL10.EGL_SURFACE_TYPE, EGL10.EGL_PBUFFER_BIT,
                EGL10.EGL_RED_SIZE, 8,
                EGL10.EGL_GREEN_SIZE, 8,
                EGL10.EGL_BLUE_SIZE, 8,
                EGL10.EGL_NONE
            )
            val configs = arrayOfNulls<EGLConfig>(1)
            val numConfig = IntArray(1)
            if (!egl.eglChooseConfig(display, configAttribs, configs, 1, numConfig) || numConfig[0] == null) {
                return GlDetails("Unavailable", "Unavailable", fallbackConfigEs, "Unavailable", 0)
            }

            val ctxAttribs = intArrayOf(0x3098, 3, EGL10.EGL_NONE) // try ES 3
            eglContext = egl.eglCreateContext(display, configs[0], EGL10.EGL_NO_CONTEXT, ctxAttribs)
            if (eglContext == null || eglContext == EGL10.EGL_NO_CONTEXT) {
                val ctx2 = intArrayOf(0x3098, 2, EGL10.EGL_NONE)
                eglContext = egl.eglCreateContext(display, configs[0], EGL10.EGL_NO_CONTEXT, ctx2)
            }

            val surfaceAttribs = intArrayOf(EGL10.EGL_WIDTH, 1, EGL10.EGL_HEIGHT, 1, EGL10.EGL_NONE)
            surface = egl.eglCreatePbufferSurface(display, configs[0], surfaceAttribs)

            if (eglContext == null || eglContext == EGL10.EGL_NO_CONTEXT ||
                surface == null || surface == EGL10.EGL_NO_SURFACE ||
                !egl.eglMakeCurrent(display, surface, surface, eglContext)
            ) {
                return GlDetails("Unavailable", "Unavailable", fallbackConfigEs, "Unavailable", 0)
            }

            val vendor = GLES20.glGetString(GLES20.GL_VENDOR)?.takeIf { it.isNotBlank() } ?: "Unknown"
            val renderer = GLES20.glGetString(GLES20.GL_RENDERER)?.takeIf { it.isNotBlank() } ?: "Unknown"
            val glVersion = GLES20.glGetString(GLES20.GL_VERSION)?.takeIf { it.isNotBlank() } ?: fallbackConfigEs
            val glsl = GLES20.glGetString(GLES20.GL_SHADING_LANGUAGE_VERSION)?.takeIf { it.isNotBlank() } ?: "Unknown"
            val extStr = GLES20.glGetString(GLES20.GL_EXTENSIONS).orEmpty()
            val extCount = extStr.split(" ").count { it.isNotBlank() }

            GlDetails(vendor, renderer, glVersion, glsl, extCount)
        } catch (_: Throwable) {
            GlDetails("Unavailable", "Unavailable", fallbackConfigEs, "Unavailable", 0)
        } finally {
            try {
                if (display != null && display != EGL10.EGL_NO_DISPLAY) {
                    egl.eglMakeCurrent(display, EGL10.EGL_NO_SURFACE, EGL10.EGL_NO_SURFACE, EGL10.EGL_NO_CONTEXT)
                    if (surface != null && surface != EGL10.EGL_NO_SURFACE) {
                        egl.eglDestroySurface(display, surface)
                    }
                    if (eglContext != null && eglContext != EGL10.EGL_NO_CONTEXT) {
                        egl.eglDestroyContext(display, eglContext)
                    }
                    egl.eglTerminate(display)
                }
            } catch (_: Throwable) {
                // Safe cleanup
            }
        }
    }

    private data class DisplayInfoTuple(
        val widthPx: Int,
        val heightPx: Int,
        val densityDpi: Int,
        val currentHz: Float,
        val supportedHz: List<Float>
    )

    @Suppress("DEPRECATION")
    private fun queryDisplayInfo(): DisplayInfoTuple {
        val dm = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
        val display: Display? = dm?.getDisplay(Display.DEFAULT_DISPLAY)
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager

        val currentHz = display?.refreshRate ?: 60f
        val supportedHz = display?.supportedModes
            ?.map { it.refreshRate }
            ?.distinctBy { (it * 10f).toInt() }
            ?.sorted()
            ?.takeIf { it.isNotEmpty() }
            ?: listOf(currentHz)

        val densityDpi = context.resources.displayMetrics.densityDpi

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && wm != null) {
            val bounds = wm.maximumWindowMetrics.bounds
            val w = maxOf(bounds.width(), bounds.height())
            val h = minOf(bounds.width(), bounds.height())
            return DisplayInfoTuple(w, h, densityDpi, currentHz, supportedHz)
        }

        val metrics = DisplayMetrics()
        display?.getRealMetrics(metrics)
        val w = maxOf(metrics.widthPixels, metrics.heightPixels).takeIf { it > 0 } ?: 1920
        val h = minOf(metrics.widthPixels, metrics.heightPixels).takeIf { it > 0 } ?: 1080
        return DisplayInfoTuple(w, h, densityDpi, currentHz, supportedHz)
    }

    private fun queryCpuInfo(): Pair<String, Int> {
        var socName = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val soc = Build.SOC_MODEL
            if (!soc.isNullOrBlank() && soc != Build.UNKNOWN) {
                val mfg = Build.SOC_MANUFACTURER.takeIf { !it.isNullOrBlank() && it != Build.UNKNOWN }
                if (mfg != null) "$mfg $soc" else soc
            } else ""
        } else ""

        if (socName.isBlank()) {
            try {
                File("/proc/cpuinfo").useLines { lines ->
                    for (line in lines) {
                        if (line.startsWith("Hardware", ignoreCase = true) ||
                            line.startsWith("model name", ignoreCase = true)
                        ) {
                            val value = line.substringAfter(":").trim()
                            if (value.isNotBlank()) {
                                socName = value
                                break
                            }
                        }
                    }
                }
            } catch (_: Exception) {
                // Restricted on some devices
            }
        }
        if (socName.isBlank()) socName = Build.HARDWARE.ifBlank { "ARM64 Processor" }

        var maxKhz = 0
        try {
            val cpuDir = File("/sys/devices/system/cpu")
            val dirs = cpuDir.listFiles { f -> f.isDirectory && Regex("cpu\\d+").matches(f.name) }.orEmpty()
            for (d in dirs) {
                val freqFile = File(d, "cpufreq/cpuinfo_max_freq")
                if (freqFile.canRead()) {
                    val v = freqFile.readText().trim().toIntOrNull() ?: 0
                    if (v > maxKhz) maxKhz = v
                }
            }
        } catch (_: Exception) {
            // Optional sysfs read
        }
        return socName to (maxKhz / 1000)
    }

    private fun getFeatureVersion(pm: PackageManager, featureName: String): Int {
        return pm.systemAvailableFeatures
            .firstOrNull { it.name == featureName }
            ?.version ?: 0
    }

    private fun formatVulkanVersion(supported: Boolean, raw: Int): String {
        if (!supported) return "Not Supported"
        if (raw <= 0) return "Supported"
        val major = (raw ushr 22) and 0x7F
        val minor = (raw ushr 12) and 0x3FF
        val patch = raw and 0xFFF
        return "$major.$minor.$patch"
    }

    private fun isRedmiPad2Hardware(
        model: String,
        hardware: String,
        renderer: String,
        widthPx: Int,
        heightPx: Int
    ): Boolean {
        val m = model.lowercase()
        val r = renderer.lowercase()
        val hw = hardware.lowercase()
        return m.contains("redmi pad 2") ||
            (r.contains("mali-g57") && widthPx >= 2500 && heightPx >= 1500 && (hw.contains("mt") || m.contains("pad")))
    }

    fun buildTextReport(info: DeviceHardwareInfo): String = buildString {
        appendLine("=== ULTRA GRAPHICS BOOSTER PRO — Hardware Report ===")
        appendLine("Device: ${info.manufacturer} ${info.model} (${info.brand})")
        appendLine("Android: ${info.androidVersionName}")
        appendLine("GPU Vendor: ${info.gpuVendor}")
        appendLine("GPU Renderer: ${info.gpuRenderer} [Tier: ${info.gpuTier.name}]")
        appendLine("OpenGL ES: ${info.openglEsVersion}")
        appendLine("GLSL: ${info.glslVersion} (${info.glExtensionsCount} extensions)")
        appendLine("Vulkan: ${if (info.vulkanSupported) info.vulkanVersionName + " (Level " + info.vulkanFeatureLevel + ")" else "Not Supported"}")
        appendLine("CPU: ${info.cpuModel} | ${info.cpuCores} cores | ${info.cpuAbi}" + if (info.cpuMaxFreqMhz > 0) " | max ${info.cpuMaxFreqMhz} MHz" else "")
        appendLine("RAM: ${info.ramAvailableMb} MB free / ${info.ramTotalMb} MB total (${info.ramUsedPercent}% used)")
        appendLine("Display: ${info.displayWidthPx}x${info.displayHeightPx} @ ${info.currentRefreshRateHz.toInt()}Hz (Supported: ${info.supportedRefreshRatesHz.joinToString { "${it.toInt()}Hz" }})")
        appendLine("Thermal: ${info.thermalStatusLabel} (level ${info.thermalStatus})")
        appendLine("Battery Temp: ${FormatUtils.formatTemp(info.batteryTempCelsius)}")
        appendLine("Game Mode API: ${if (info.gameModeApiSupported) "Supported" else "Requires API 31+"}")
        appendLine("ADPF Hint API: ${if (info.adpfSupported) "Supported" else "Unavailable"}")
    }
}
