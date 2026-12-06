package com.questiontimer.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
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
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.questiontimer.app.MainActivity
import com.questiontimer.app.QuestionTimerApp
import com.questiontimer.app.R
import com.questiontimer.app.model.ThemeMode
import com.questiontimer.app.model.TimerStatus
import com.questiontimer.app.util.TimeFormatter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.abs

class FloatingTimerService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var windowManager: WindowManager
    private lateinit var notificationManager: NotificationManager
    private lateinit var app: QuestionTimerApp

    private var overlayView: LinearLayout? = null
    private var statusDotView: View? = null
    private var timeTextView: TextView? = null
    private var actionBadgeView: TextView? = null
    private var layoutParams: WindowManager.LayoutParams? = null

    private var currentThemeMode: ThemeMode = ThemeMode.SYSTEM
    private var isCurrentlyRunning: Boolean = false
    private var lastSavedMessageUntilMs: Long = 0L
    private var lastSavedText: String = ""

    override fun onCreate() {
        super.onCreate()
        app = application as QuestionTimerApp
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_HIDE -> {
                serviceScope.launch {
                    app.preferencesManager.setFloatingEnabled(false)
                    stopSelf()
                }
                return START_NOT_STICKY
            }
        }

        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }

        val notification = buildNotification(isRunning = app.timerEngine.timerStatus.value is TimerStatus.Running)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        if (overlayView == null) {
            setupOverlay()
            observeState()
        }

        return START_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        renderOverlay(app.timerEngine.timerStatus.value)
    }

    override fun onDestroy() {
        removeOverlay()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun setupOverlay() {
        val density = resources.displayMetrics.density
        fun dp(value: Int): Int = (value * density).toInt()

        val container = object : LinearLayout(this) {
            override fun dispatchTouchEvent(ev: MotionEvent?): Boolean {
                if (ev?.actionMasked == MotionEvent.ACTION_OUTSIDE && isCurrentlyRunning) {
                    app.timerEngine.onExternalTapDetected()
                    return false
                }
                return super.dispatchTouchEvent(ev)
            }
        }.apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(8), dp(12), dp(8))
            elevation = dp(8).toFloat()
        }

        val dot = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(9), dp(9)).apply {
                marginEnd = dp(8)
            }
        }

        val timerText = TextView(this).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            typeface = Typeface.create("monospace", Typeface.BOLD)
            includeFontPadding = false
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                marginEnd = dp(10)
            }
        }

        val badgeText = TextView(this).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setPadding(dp(10), dp(4), dp(10), dp(4))
            includeFontPadding = false
        }

        container.addView(dot)
        container.addView(timerText)
        container.addView(badgeText)

        statusDotView = dot
        timeTextView = timerText
        actionBadgeView = badgeText
        overlayView = container

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            baseOverlayFlags(watchOutside = false),
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 32
            y = 280
        }
        layoutParams = params

        serviceScope.launch {
            val savedPos = app.preferencesManager.overlayPosition.first()
            params.x = savedPos.first
            params.y = savedPos.second
            if (container.isAttachedToWindow) {
                clampToScreen(params)
                windowManager.updateViewLayout(container, params)
            }
        }

        attachTouchHandling(container, params)

        windowManager.addView(container, params)
        renderOverlay(app.timerEngine.timerStatus.value)
    }

    private fun attachTouchHandling(container: LinearLayout, params: WindowManager.LayoutParams) {
        val touchSlop = ViewConfiguration.get(this).scaledTouchSlop
        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        var isDragging = false

        container.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_OUTSIDE -> {
                    if (isCurrentlyRunning) {
                        app.timerEngine.onExternalTapDetected()
                    }
                    false
                }

                MotionEvent.ACTION_DOWN -> {
                    app.timerEngine.markFloatingButtonInteraction()
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    isDragging = false
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    app.timerEngine.markFloatingButtonInteraction()
                    val dx = (event.rawX - initialTouchX).toInt()
                    val dy = (event.rawY - initialTouchY).toInt()
                    if (!isDragging && (abs(dx) > touchSlop || abs(dy) > touchSlop)) {
                        isDragging = true
                    }
                    if (isDragging) {
                        params.x = initialX + dx
                        params.y = initialY + dy
                        clampToScreen(params)
                        windowManager.updateViewLayout(container, params)
                    }
                    true
                }

                MotionEvent.ACTION_UP -> {
                    app.timerEngine.markFloatingButtonInteraction()
                    if (isDragging) {
                        isDragging = false
                        serviceScope.launch {
                            app.preferencesManager.saveOverlayPosition(params.x, params.y)
                        }
                    } else {
                        handlePillTap()
                    }
                    true
                }

                MotionEvent.ACTION_CANCEL -> {
                    isDragging = false
                    true
                }

                else -> false
            }
        }
    }

    private fun handlePillTap() {
        when (app.timerEngine.timerStatus.value) {
            is TimerStatus.Idle -> app.timerEngine.startTimer()
            is TimerStatus.Running -> app.timerEngine.stopTimerFromButton()
        }
    }

    private fun clampToScreen(params: WindowManager.LayoutParams) {
        val metrics = resources.displayMetrics
        val viewWidth = overlayView?.width?.takeIf { it > 0 } ?: 320
        val viewHeight = overlayView?.height?.takeIf { it > 0 } ?: 120
        params.x = params.x.coerceIn(0, (metrics.widthPixels - viewWidth).coerceAtLeast(0))
        params.y = params.y.coerceIn(0, (metrics.heightPixels - viewHeight).coerceAtLeast(0))
    }

    private fun observeState() {
        serviceScope.launch {
            combine(
                app.timerEngine.timerStatus,
                app.preferencesManager.themeMode
            ) { status, theme ->
                status to theme
            }.collect { (status, theme) ->
                currentThemeMode = theme
                val running = status is TimerStatus.Running
                if (running != isCurrentlyRunning) {
                    isCurrentlyRunning = running
                    updateOutsideTouchFlag(running)
                    notificationManager.notify(NOTIFICATION_ID, buildNotification(running))
                }
                renderOverlay(status)
            }
        }

        serviceScope.launch {
            app.timerEngine.lastCompletedSession.collect { summary ->
                lastSavedText = TimeFormatter.formatDurationReadable(summary.durationMs)
                lastSavedMessageUntilMs = System.currentTimeMillis() + 2000L
                renderOverlay(app.timerEngine.timerStatus.value)
                kotlinx.coroutines.delay(2100L)
                renderOverlay(app.timerEngine.timerStatus.value)
            }
        }

        serviceScope.launch {
            var firstEmit = true
            app.preferencesManager.overlayResetToken.collect {
                if (firstEmit) {
                    firstEmit = false
                    return@collect
                }
                val params = layoutParams ?: return@collect
                val view = overlayView ?: return@collect
                val pos = app.preferencesManager.overlayPosition.first()
                params.x = pos.first
                params.y = pos.second
                if (view.isAttachedToWindow) {
                    clampToScreen(params)
                    windowManager.updateViewLayout(view, params)
                }
            }
        }
    }

    private fun updateOutsideTouchFlag(running: Boolean) {
        val view = overlayView ?: return
        val params = layoutParams ?: return
        params.flags = baseOverlayFlags(watchOutside = running)
        if (view.isAttachedToWindow) {
            windowManager.updateViewLayout(view, params)
        }
    }

    private fun baseOverlayFlags(watchOutside: Boolean): Int {
        var flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        if (watchOutside) {
            flags = flags or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
        }
        return flags
    }

    private fun isDarkThemeActive(): Boolean {
        return when (currentThemeMode) {
            ThemeMode.DARK -> true
            ThemeMode.LIGHT -> false
            ThemeMode.SYSTEM -> {
                val nightMask = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
                nightMask == Configuration.UI_MODE_NIGHT_YES
            }
        }
    }

    private fun renderOverlay(status: TimerStatus) {
        val container = overlayView ?: return
        val dot = statusDotView ?: return
        val timeTv = timeTextView ?: return
        val badgeTv = actionBadgeView ?: return

        val dark = isDarkThemeActive()
        val density = resources.displayMetrics.density

        val bgColor = if (dark) Color.parseColor("#EE111827") else Color.parseColor("#F5FFFFFF")
        val borderColor = if (status is TimerStatus.Running) {
            Color.parseColor("#EF4444")
        } else if (dark) {
            Color.parseColor("#334155")
        } else {
            Color.parseColor("#CBD5E1")
        }
        val textColor = if (dark) Color.parseColor("#F8FAFC") else Color.parseColor("#0F172A")

        container.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 28f * density
            setColor(bgColor)
            setStroke((1.5f * density).toInt(), borderColor)
        }

        val dotColor = when (status) {
            is TimerStatus.Running -> Color.parseColor("#EF4444")
            is TimerStatus.Idle -> Color.parseColor("#2563EB")
        }
        dot.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(dotColor)
        }

        timeTv.setTextColor(textColor)

        when (status) {
            is TimerStatus.Running -> {
                timeTv.text = TimeFormatter.formatStopwatch(status.elapsedMs)
                badgeTv.text = "STOP"
                badgeTv.setTextColor(Color.WHITE)
                badgeTv.background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = 16f * density
                    setColor(Color.parseColor("#DC2626"))
                }
            }

            is TimerStatus.Idle -> {
                val showSaved = System.currentTimeMillis() < lastSavedMessageUntilMs && lastSavedText.isNotEmpty()
                timeTv.text = if (showSaved) "Saved $lastSavedText" else "00:00.0"
                badgeTv.text = "START"
                badgeTv.setTextColor(Color.WHITE)
                badgeTv.background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = 16f * density
                    setColor(Color.parseColor("#2563EB"))
                }
            }
        }
    }

    private fun removeOverlay() {
        overlayView?.let { view ->
            if (view.isAttachedToWindow) {
                runCatching { windowManager.removeViewImmediate(view) }
            }
        }
        overlayView = null
        statusDotView = null
        timeTextView = null
        actionBadgeView = null
        layoutParams = null
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.notification_channel_description)
            setShowBadge(false)
        }
        notificationManager.createNotificationChannel(channel)
    }

    private fun buildNotification(isRunning: Boolean): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val hideIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, FloatingTimerService::class.java).apply { action = ACTION_HIDE },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (isRunning) "Question Timer running" else "Floating Question Timer ready"
        val body = if (isRunning) {
            "Tap anywhere on your question or STOP to record."
        } else {
            "Tap START on the floating pill when solving a question."
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_timer_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setSilent(true)
            .addAction(0, "Hide Pill", hideIntent)
            .build()
    }

    companion object {
        const val CHANNEL_ID = "floating_timer_channel"
        const val NOTIFICATION_ID = 1001
        const val ACTION_START = "com.questiontimer.app.ACTION_START_OVERLAY"
        const val ACTION_HIDE = "com.questiontimer.app.ACTION_HIDE_OVERLAY"

        fun startOverlayService(context: Context) {
            val intent = Intent(context, FloatingTimerService::class.java).apply {
                action = ACTION_START
            }
            context.startForegroundService(intent)
        }

        fun stopOverlayService(context: Context) {
            context.stopService(Intent(context, FloatingTimerService::class.java))
        }
    }
}
