package com.ultragraphics.boosterpro.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import com.ultragraphics.boosterpro.MainActivity
import com.ultragraphics.boosterpro.R
import com.ultragraphics.boosterpro.UltraGraphicsApp
import com.ultragraphics.boosterpro.data.system.FormatUtils
import com.ultragraphics.boosterpro.data.system.PerformanceMonitor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * User-approved foreground overlay HUD service.
 * Displays live Choreographer UI frame pacing, RAM usage, battery temperature,
 * thermal warning badge, and gaming session timer using WindowManager.
 */
class FloatingOverlayService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var windowManager: WindowManager? = null
    private var overlayView: View? = null
    private var monitorJob: Job? = null
    private var sessionStartMs: Long = 0L

    private var fpsText: TextView? = null
    private var statsText: TextView? = null
    private var timerText: TextView? = null
    private var badgeDot: View? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        if (!Settings.canDrawOverlays(this)) {
            _isRunning.value = false
            stopSelf()
            return START_NOT_STICKY
        }

        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        if (overlayView == null) {
            sessionStartMs = System.currentTimeMillis()
            attachOverlay()
            startTelemetry()
            _isRunning.value = true
        }
        return START_STICKY
    }

    override fun onDestroy() {
        monitorJob?.cancel()
        removeOverlay()
        _isRunning.value = false
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun attachOverlay() {
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(8), dp(12), dp(8))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(14).toFloat()
                setColor(Color.parseColor("#DC070A12"))
                setStroke(dp(1), Color.parseColor("#00D4FF"))
            }
            elevation = dp(8).toFloat()
        }

        val dot = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(8), dp(8)).apply {
                marginEnd = dp(8)
            }
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#00E676"))
            }
        }
        badgeDot = dot

        val textColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val fps = TextView(this).apply {
            text = "-- FPS"
            setTextColor(Color.parseColor("#00D4FF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        fpsText = fps

        val stats = TextView(this).apply {
            text = "RAM -- • --°C"
            setTextColor(Color.parseColor("#DCE3F2"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
            typeface = Typeface.MONOSPACE
        }
        statsText = stats

        val timer = TextView(this).apply {
            text = "00:00"
            setTextColor(Color.parseColor("#FF2A5F"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
            typeface = Typeface.MONOSPACE
        }
        timerText = timer

        textColumn.addView(fps)
        textColumn.addView(stats)
        textColumn.addView(timer)

        val closeBtn = TextView(this).apply {
            text = "✕"
            setTextColor(Color.parseColor("#FF2A5F"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setPadding(dp(10), dp(4), dp(2), dp(4))
            setOnClickListener { stopSelf() }
        }

        container.addView(dot)
        container.addView(textColumn)
        container.addView(closeBtn)

        val layoutType = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            layoutType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(18)
            y = dp(90)
        }

        // Smooth drag gesture
        container.setOnTouchListener(object : View.OnTouchListener {
            private var startX = 0
            private var startY = 0
            private var touchX = 0f
            private var touchY = 0f

            override fun onTouch(v: View, event: MotionEvent): Boolean {
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        startX = params.x
                        startY = params.y
                        touchX = event.rawX
                        touchY = event.rawY
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        params.x = startX + (event.rawX - touchX).toInt()
                        params.y = startY + (event.rawY - touchY).toInt()
                        try {
                            windowManager?.updateViewLayout(container, params)
                        } catch (_: Exception) {
                            // Ignored if detached
                        }
                        return true
                    }
                }
                return false
            }
        })

        overlayView = container
        try {
            windowManager?.addView(container, params)
        } catch (_: Exception) {
            overlayView = null
            stopSelf()
        }
    }

    private fun startTelemetry() {
        val app = application as UltraGraphicsApp
        val monitor = PerformanceMonitor(this)

        monitorJob?.cancel()
        monitorJob = serviceScope.launch {
            app.settingsDataStore.settingsFlow.collectLatest { settings ->
                overlayView?.alpha = settings.overlayOpacity
                fpsText?.visibility = if (settings.overlayShowFps) View.VISIBLE else View.GONE
                statsText?.visibility =
                    if (settings.overlayShowRam || settings.overlayShowTemp) View.VISIBLE else View.GONE
                timerText?.visibility = if (settings.overlayShowTimer) View.VISIBLE else View.GONE

                monitor.observeMetrics(
                    intervalMs = 1000L,
                    thermalWarningEnabled = settings.thermalWarningEnabled,
                    thermalThresholdC = settings.thermalWarningThresholdC
                ).collectLatest { sample ->
                    fpsText?.text = "${sample.uiFps.toInt()} FPS  ${sample.thermalStatusLabel.uppercase()}"
                    val parts = mutableListOf<String>()
                    if (settings.overlayShowRam) parts.add("RAM ${sample.ramUsedPercent}%")
                    if (settings.overlayShowTemp) parts.add(FormatUtils.formatTemp(sample.batteryTempCelsius))
                    statsText?.text = parts.joinToString(" • ")

                    val elapsedSec = ((System.currentTimeMillis() - sessionStartMs) / 1000L).coerceAtLeast(0L)
                    timerText?.text = FormatUtils.formatDuration(elapsedSec)

                    val dotColor = if (sample.isThermalWarning) "#FF2A5F" else "#00E676"
                    (badgeDot?.background as? GradientDrawable)?.setColor(Color.parseColor(dotColor))
                    val borderColor = if (sample.isThermalWarning) "#FF2A5F" else "#00D4FF"
                    (overlayView?.background as? GradientDrawable)?.setStroke(dp(1), Color.parseColor(borderColor))
                }
            }
        }
    }

    private fun removeOverlay() {
        overlayView?.let {
            try {
                windowManager?.removeView(it)
            } catch (_: Exception) {
                // Already removed
            }
        }
        overlayView = null
    }

    private fun createNotificationChannel() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.notification_channel_desc)
            setShowBadge(false)
        }
        nm.createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, FloatingOverlayService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(getString(R.string.notification_overlay_title))
            .setContentText(getString(R.string.notification_overlay_text))
            .setContentIntent(openIntent)
            .setOngoing(true)
            .addAction(0, getString(R.string.notification_stop), stopIntent)
            .build()
    }

    private fun dp(value: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        value.toFloat(),
        resources.displayMetrics
    ).toInt()

    companion object {
        const val CHANNEL_ID = "ugb_overlay_channel"
        const val NOTIFICATION_ID = 4201
        const val ACTION_STOP = "com.ultragraphics.boosterpro.STOP_OVERLAY"

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        fun start(context: Context): Boolean {
            if (!Settings.canDrawOverlays(context)) return false
            val intent = Intent(context, FloatingOverlayService::class.java)
            context.startForegroundService(intent)
            return true
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, FloatingOverlayService::class.java))
        }
    }
}
