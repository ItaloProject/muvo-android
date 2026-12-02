package com.muvo.app.robo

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
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewOutlineProvider
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.muvo.app.MainActivity
import com.muvo.app.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlin.math.abs

/**
 * ROBO estilo Gemini: compartilhamento de tela + bolha.
 * Overlay some em bancos (HIDE_NON_SYSTEM_OVERLAY_WINDOWS); PiP é o fallback visível.
 */
class RoboOverlayService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mainHandler = Handler(Looper.getMainLooper())
    private var windowManager: WindowManager? = null
    private var bubble: View? = null
    private var bubbleParams: WindowManager.LayoutParams? = null
    private var bubbleEverAttached = false
    private var capturer: RoboScreenCapturer? = null
    private var sharing = false

    private val usePipOnly: Boolean
        get() = RoboPermissions.supportsPip(this)

    private val keepAlive = object : Runnable {
        override fun run() {
            if (!usePipOnly) {
                ensureBubbleAttached()
                mainHandler.postDelayed(this, 2_500L)
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        Log.i(TAG, "onCreate")
        try {
            ensureChannel()
            startAsForeground()
            RoboPrefs.setActive(this, true)
            RoboCaptureBridge.onPanelChanged = { visible ->
                mainHandler.post {
                    if (usePipOnly) {
                        if (visible) RoboPipActivity.dismiss() else launchPipBubble()
                    } else {
                        bubble?.visibility = if (visible) View.GONE else View.VISIBLE
                    }
                }
            }
            maybeStartCapture()
            if (usePipOnly) {
                launchPipBubble()
            } else {
                attachBubble()
                mainHandler.postDelayed(keepAlive, 1_500L)
            }
        } catch (t: Throwable) {
            Log.e(TAG, "onCreate failed", t)
            releaseCapture()
            RoboPrefs.setActive(this, false)
            stopSelf()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_OPEN -> openApp(withInsight = false)
            ACTION_OPEN_INSIGHT -> openApp(withInsight = true)
            ACTION_LISTEN -> openPanel(autoListen = true)
            ACTION_OPEN_PANEL -> openPanel(autoListen = false)
            ACTION_REFRESH_SHARE -> {
                maybeStartCapture()
                updateNotification(statusText())
            }
            ACTION_SHOW_BUBBLE -> {
                if (usePipOnly) launchPipBubble() else attachBubble()
            }
        }
        if (!usePipOnly) ensureBubbleAttached()
        return START_STICKY
    }

    override fun onDestroy() {
        mainHandler.removeCallbacks(keepAlive)
        scope.cancel()
        detachBubble()
        RoboPipActivity.dismiss()
        releaseCapture()
        RoboCaptureBridge.clearChat()
        RoboCaptureBridge.clear()
        RoboProjectionHolder.clear()
        RoboPrefs.setActive(this, false)
        super.onDestroy()
    }

    private fun openPanel(autoListen: Boolean) {
        startActivity(RoboPanelActivity.intent(this, autoListen = autoListen))
    }

    private fun launchPipBubble() {
        runCatching {
            startActivity(RoboPipActivity.intent(this))
        }.onFailure { Log.w(TAG, "PiP launch failed", it) }
    }

    private fun maybeStartCapture() {
        if (capturer != null) return
        val projection = RoboProjectionHolder.obtain(this) ?: return
        try {
            capturer = RoboScreenCapturer(this, projection).also {
                it.onStopped = {
                    mainHandler.post {
                        sharing = false
                        capturer = null
                        RoboCaptureBridge.clear()
                        downgradeForegroundType()
                        updateNotification(statusText())
                    }
                }
                it.start()
            }
            sharing = true
            RoboCaptureBridge.sharing = true
            RoboCaptureBridge.frameProvider = { limit -> capturer?.frameBefore(limit) }
            Log.i(TAG, "screen share capture started")
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(
                    NOTIF_ID,
                    buildNotification(statusText()),
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE or
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION,
                )
            } else {
                updateNotification(statusText())
            }
        } catch (t: Throwable) {
            Log.e(TAG, "capture start failed", t)
            releaseCapture()
            Toast.makeText(this, "Não foi possível iniciar a captura da tela.", Toast.LENGTH_LONG).show()
        }
    }

    private fun downgradeForegroundType() {
        if (Build.VERSION.SDK_INT < 34) return
        runCatching {
            startForeground(
                NOTIF_ID,
                buildNotification(statusText()),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        }
    }

    private fun releaseCapture() {
        runCatching { capturer?.release() }
        capturer = null
        sharing = false
        RoboCaptureBridge.clear()
    }

    private fun statusText(): String = when {
        sharing -> getString(R.string.robo_notif_sharing)
        else -> getString(R.string.robo_notif_waiting)
    }

    private fun startAsForeground() {
        val notification = buildNotification(statusText())
        if (Build.VERSION.SDK_INT >= 34) {
            val types = if (RoboProjectionHolder.hasConsent()) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE or
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            } else {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            }
            startForeground(NOTIF_ID, notification, types)
        } else {
            startForeground(NOTIF_ID, notification)
        }
    }

    private fun updateNotification(text: String) {
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIF_ID, buildNotification(text))
    }

    private fun buildNotification(content: String): Notification {
        val open = PendingIntent.getActivity(
            this,
            1,
            Intent(this, MainActivity::class.java)
                .putExtra(EXTRA_OPEN_ROBO, true)
                .putExtra(EXTRA_SHOW_INSIGHT, true),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val panel = PendingIntent.getActivity(
            this,
            3,
            RoboPanelActivity.intent(this, autoListen = false),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val listen = PendingIntent.getActivity(
            this,
            5,
            RoboPanelActivity.intent(this, autoListen = true),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val stop = PendingIntent.getService(
            this,
            2,
            Intent(this, RoboOverlayService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(getString(R.string.robo_notif_title))
            .setContentText(content)
            .setStyle(NotificationCompat.BigTextStyle().bigText(content))
            .setOngoing(true)
            .setContentIntent(panel)
            .addAction(0, "Texto", panel)
            .addAction(0, "Falar", listen)
            .addAction(0, "Encerrar", stop)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT < 26) return
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        // Recria com importância default para o comando continuar acessível no banco.
        runCatching { nm.deleteNotificationChannel(CHANNEL_ID) }
        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                getString(R.string.robo_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply { description = getString(R.string.robo_channel_desc) },
        )
    }

    private fun ensureBubbleAttached() {
        val view = bubble
        if (view == null) {
            attachBubble()
            return
        }
        if (bubbleEverAttached && !view.isAttachedToWindow) {
            detachBubble()
            attachBubble()
            return
        }
        if (!view.isAttachedToWindow) return
        // Mantém dentro da tela (apps fullscreen deslocam coordenadas).
        val params = bubbleParams ?: return
        val dm = resources.displayMetrics
        val size = params.width
        params.x = params.x.coerceIn(0, (dm.widthPixels - size).coerceAtLeast(0))
        params.y = params.y.coerceIn(0, (dm.heightPixels - size).coerceAtLeast(0))
        runCatching { windowManager?.updateViewLayout(view, params) }
    }

    private fun attachBubble() {
        if (bubble != null) return
        if (!RoboPermissions.canDrawOverlay(this)) {
            Log.w(TAG, "overlay permission missing — PiP still available")
            return
        }
        try {
            windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
            val density = resources.displayMetrics.density
            val size = (64 * density).toInt()
            val params = WindowManager.LayoutParams(
                size,
                size,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                    WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
                PixelFormat.TRANSLUCENT,
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                val dm = resources.displayMetrics
                val savedX = RoboPrefs.bubbleX(this@RoboOverlayService)
                val savedY = RoboPrefs.bubbleY(this@RoboOverlayService)
                x = if (savedX >= 0) savedX.coerceIn(0, (dm.widthPixels - size).coerceAtLeast(0)) else dm.widthPixels - size - 36
                y = if (savedY >= 0) savedY.coerceIn(0, (dm.heightPixels - size).coerceAtLeast(0)) else (dm.heightPixels * 0.42f).toInt()
            }

            val frame = FrameLayout(this)
            val bg = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#0D0D0D"))
                setStroke((2 * density).toInt().coerceAtLeast(2), Color.parseColor("#A78BFA"))
            }
            val image = ImageView(this).apply {
                setImageResource(R.drawable.muvo_bot)
                scaleType = ImageView.ScaleType.CENTER_CROP
                background = bg
                outlineProvider = ViewOutlineProvider.BACKGROUND
                clipToOutline = true
                contentDescription = "Muvo ROBO"
                setPadding((4 * density).toInt(), (4 * density).toInt(), (4 * density).toInt(), (4 * density).toInt())
            }
            frame.addView(image, FrameLayout.LayoutParams(size, size))
            frame.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
                override fun onViewAttachedToWindow(v: View) {
                    bubbleEverAttached = true
                }
                override fun onViewDetachedFromWindow(v: View) = Unit
            })
            enableDragAndTap(frame, params)
            bubble = frame
            bubbleParams = params
            bubbleEverAttached = false
            frame.visibility = if (RoboCaptureBridge.panelVisible) View.GONE else View.VISIBLE
            windowManager?.addView(frame, params)
            Log.i(TAG, "overlay bubble attached")
        } catch (t: Throwable) {
            Log.e(TAG, "attachBubble failed", t)
            bubble = null
            bubbleParams = null
        }
    }

    /**
     * Arrastar para qualquer ponto da tela; toque abre o painel.
     * Não há "segurar para falar" aqui: segurar parado para soltar em outro lugar abria o painel sem querer.
     */
    private fun enableDragAndTap(view: View, params: WindowManager.LayoutParams) {
        val slop = android.view.ViewConfiguration.get(this).scaledTouchSlop
        var downX = 0f
        var downY = 0f
        var startX = 0
        var startY = 0
        var dragging = false
        view.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX
                    downY = event.rawY
                    startX = params.x
                    startY = params.y
                    dragging = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - downX).toInt()
                    val dy = (event.rawY - downY).toInt()
                    if (!dragging && (abs(dx) > slop || abs(dy) > slop)) {
                        dragging = true
                        v.animate().scaleX(1.12f).scaleY(1.12f).setDuration(90).start()
                    }
                    if (dragging) {
                        val dm = resources.displayMetrics
                        params.x = (startX + dx).coerceIn(0, (dm.widthPixels - params.width).coerceAtLeast(0))
                        params.y = (startY + dy).coerceIn(0, (dm.heightPixels - params.height).coerceAtLeast(0))
                        bubbleParams = params
                        runCatching { windowManager?.updateViewLayout(v, params) }
                    }
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    v.animate().scaleX(1f).scaleY(1f).setDuration(120).start()
                    if (dragging) {
                        RoboPrefs.setBubblePosition(this, params.x, params.y)
                    } else if (event.actionMasked == MotionEvent.ACTION_UP) {
                        openPanel(autoListen = false)
                    }
                    true
                }
                else -> false
            }
        }
    }
    private fun detachBubble() {
        bubble?.let { runCatching { windowManager?.removeView(it) } }
        bubble = null
        bubbleParams = null
        bubbleEverAttached = false
        windowManager = null
    }

    private fun openApp(withInsight: Boolean) {
        startActivity(
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                .putExtra(EXTRA_OPEN_ROBO, true)
                .putExtra(EXTRA_SHOW_INSIGHT, withInsight),
        )
    }

    companion object {
        private const val TAG = "RoboOverlay"
        const val CHANNEL_ID = "muvo_robo"
        const val NOTIF_ID = 7701
        const val ACTION_STOP = "com.muvo.app.robo.STOP"
        const val ACTION_OPEN = "com.muvo.app.robo.OPEN"
        const val ACTION_OPEN_INSIGHT = "com.muvo.app.robo.OPEN_INSIGHT"
        const val ACTION_LISTEN = "com.muvo.app.robo.LISTEN"
        const val ACTION_OPEN_PANEL = "com.muvo.app.robo.OPEN_PANEL"
        const val ACTION_REFRESH_SHARE = "com.muvo.app.robo.REFRESH_SHARE"
        const val ACTION_SHOW_BUBBLE = "com.muvo.app.robo.SHOW_BUBBLE"
        const val EXTRA_OPEN_ROBO = "open_robo"
        const val EXTRA_SHOW_INSIGHT = "show_robo_insight"

        fun start(context: Context) {
            val intent = Intent(context, RoboOverlayService::class.java)
            if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(intent)
            else context.startService(intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, RoboOverlayService::class.java))
            RoboProjectionHolder.clear()
            RoboPrefs.setActive(context, false)
        }

        /** Fluxo Gemini: diálogo do sistema → bolha com visão da tela. */
        fun startModernFlow(context: Context) {
            context.startActivity(RoboShareActivity.intent(context))
        }
    }
}
