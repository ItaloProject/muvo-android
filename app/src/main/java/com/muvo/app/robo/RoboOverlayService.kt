package com.muvo.app.robo

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import android.view.WindowManager
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.muvo.app.MainActivity
import com.muvo.app.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel

/**
 * ROBO estilo Gemini: compartilhamento de tela + orbe flutuante dinâmico e animado.
 *
 * Usa TYPE_ACCESSIBILITY_OVERLAY quando RoboAccessibilityService está ativo (permanece visível
 * sobre Nubank, Itaú, Inter etc.) e cai automaticamente para TYPE_APPLICATION_OVERLAY caso contrário.
 */
class RoboOverlayService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mainHandler = Handler(Looper.getMainLooper())
    private var floatingOrb: RoboFloatingOrb? = null
    private var currentWindowType: Int = 0
    private var capturer: RoboScreenCapturer? = null
    private var sharing = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        Log.i(TAG, "onCreate")
        try {
            ensureChannel()
            startAsForeground()
            RoboPrefs.setActive(this, true)
            RoboPipActivity.dismiss()

            RoboCaptureBridge.onPanelChanged = { visible ->
                mainHandler.post { floatingOrb?.setPanelVisible(visible) }
            }
            RoboAccessibilityService.onConnectionChanged = {
                mainHandler.post { attachOrUpgradeOrb() }
            }

            maybeStartCapture()
            attachOrUpgradeOrb()
        } catch (t: Throwable) {
            Log.e(TAG, "onCreate failed", t)
            floatingOrb?.destroy()
            floatingOrb = null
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
                floatingOrb?.setSharing(sharing)
                updateNotification(statusText())
            }
            ACTION_SHOW_BUBBLE -> {
                attachOrUpgradeOrb()
                floatingOrb?.setPanelVisible(false)
            }
        }
        return START_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        floatingOrb?.onConfigurationChanged()
    }

    override fun onDestroy() {
        RoboAccessibilityService.onConnectionChanged = null
        scope.cancel()
        floatingOrb?.destroy()
        floatingOrb = null
        RoboPipActivity.dismiss()
        releaseCapture()
        RoboCaptureBridge.clearChat()
        RoboCaptureBridge.clear()
        RoboProjectionHolder.clear()
        RoboPrefs.setActive(this, false)
        super.onDestroy()
    }

    private fun attachOrUpgradeOrb() {
        val a11y = RoboAccessibilityService.instance
        val desiredType = if (a11y != null) {
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
        } else {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        }
        if (floatingOrb != null && currentWindowType == desiredType) {
            floatingOrb?.setSharing(sharing)
            return
        }
        floatingOrb?.destroy()
        floatingOrb = null
        val wm = a11y?.overlayWindowManager() ?: (getSystemService(WINDOW_SERVICE) as WindowManager)
        val orb = RoboFloatingOrb(
            context = this,
            windowManager = wm,
            windowType = desiredType,
            onOpenChat = { openPanel(autoListen = false) },
            onOpenVoice = { openPanel(autoListen = true) },
            onCloseRobo = { stopSelf() },
        )
        orb.setSharing(sharing)
        if (orb.attach()) {
            floatingOrb = orb
            currentWindowType = desiredType
            if (RoboCaptureBridge.panelVisible) orb.setPanelVisible(true)
            Log.i(TAG, "orb attached using layer=${if (a11y != null) "ACCESSIBILITY_OVERLAY" else "APPLICATION_OVERLAY"}")
        }
    }

    private fun openPanel(autoListen: Boolean) {
        val anchor = floatingOrb?.anchorState()
        startActivity(
            RoboPanelActivity.intent(
                context = this,
                autoListen = autoListen,
                anchorYPx = anchor?.first ?: -1,
                dockedRight = anchor?.second ?: true,
            ),
        )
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
                        floatingOrb?.setSharing(false)
                        downgradeForegroundType()
                        updateNotification(statusText())
                    }
                }
                it.start()
            }
            sharing = true
            RoboCaptureBridge.sharing = true
            RoboCaptureBridge.frameProvider = { limit -> capturer?.frameBefore(limit) }
            floatingOrb?.setSharing(true)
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
            floatingOrb?.setSharing(false)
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

        /** Fluxo Gemini: diálogo do sistema → orbe flutuante com visão da tela. */
        fun startModernFlow(context: Context) {
            context.startActivity(RoboShareActivity.intent(context))
        }
    }
}
