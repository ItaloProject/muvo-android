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
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * ROBO estilo Gemini: compartilhamento de tela + orbe flutuante dinâmico (visual antigo).
 *
 * O orbe (`RoboFloatingOrb`, TYPE_APPLICATION_OVERLAY) é o visual padrão em todos os apps.
 * Sobre bancos como o Nubank — que ocultam overlays comuns (HIDE_NON_SYSTEM_OVERLAY_WINDOWS)
 * sem usar AccessibilityService (zero alertas de antifraude) — o serviço troca
 * automaticamente para o PiP (`RoboPipActivity`), que permanece visível sobre o banco,
 * e volta ao orbe ao sair do banco.
 *
 * Em segundo plano, o serviço mantém a visão em tempo real: a cada poucos segundos lê a
 * tela com OCR e atualiza `RoboCaptureBridge.latestReading` / `bankMode`, para o orbe e o
 * painel sempre saberem o que está na tela. O modo Live (voz contínua + resposta falada)
 * roda no painel em primeiro plano.
 */
class RoboOverlayService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mainHandler = Handler(Looper.getMainLooper())
    private var floatingOrb: RoboFloatingOrb? = null
    private var capturer: RoboScreenCapturer? = null
    private var sharing = false
    private var visionJob: Job? = null
    private var bankHits = 0
    private var clearHits = 0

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
                mainHandler.post {
                    if (visible) {
                        RoboPipActivity.dismiss()
                    } else {
                        floatingOrb?.setPanelVisible(false)
                    }
                }
            }
            RoboCaptureBridge.onLiveChanged = { active, _ ->
                mainHandler.post { floatingOrb?.setLive(active) }
            }

            maybeStartCapture()
            attachOrb()
            startVisionLoop()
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
            ACTION_STOP_SPEECH -> RoboVoice.stop()
            ACTION_OPEN -> openApp(withInsight = false)
            ACTION_OPEN_INSIGHT -> openApp(withInsight = true)
            ACTION_LISTEN -> openPanel(autoListen = true, live = true)
            ACTION_OPEN_PANEL -> openPanel(autoListen = false, live = false)
            ACTION_REFRESH_SHARE -> {
                maybeStartCapture()
                floatingOrb?.setSharing(sharing)
                RoboPipActivity.updateSharing(sharing)
                updateNotification(statusText())
            }
            ACTION_SHOW_BUBBLE -> {
                attachOrb()
                floatingOrb?.setPanelVisible(false)
                if (RoboCaptureBridge.bankMode) {
                    floatingOrb?.setPipHidden(true)
                    ensurePipVisible()
                } else {
                    floatingOrb?.setPipHidden(false)
                    RoboPipActivity.dismiss()
                }
            }
            else -> {
                // Novo consentimento de tela com o serviço já em pé: inicia a captura agora.
                maybeStartCapture()
                attachOrb()
                floatingOrb?.setSharing(sharing)
                RoboPipActivity.updateSharing(sharing)
                updateNotification(statusText())
            }
        }
        return START_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        floatingOrb?.onConfigurationChanged()
    }

    override fun onDestroy() {
        scope.cancel()
        mainHandler.removeCallbacksAndMessages(null)
        floatingOrb?.destroy()
        floatingOrb = null
        RoboPipActivity.dismiss()
        releaseCapture()
        RoboVoice.release()
        RoboCaptureBridge.clearChat()
        RoboCaptureBridge.clear()
        RoboProjectionHolder.clear()
        RoboPrefs.setActive(this, false)
        super.onDestroy()
    }

    private fun ensurePipVisible() {
        if (RoboCaptureBridge.panelVisible || RoboPipActivity.isAlive()) return
        runCatching { startActivity(RoboPipActivity.intent(this)) }
    }

    private fun attachOrb() {
        if (floatingOrb != null) {
            floatingOrb?.setSharing(sharing)
            floatingOrb?.setLive(RoboCaptureBridge.liveActive)
            return
        }
        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val orb = RoboFloatingOrb(
            context = this,
            windowManager = wm,
            windowType = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            onOpenChat = { openPanel(autoListen = false, live = false) },
            onOpenVoice = { openPanel(autoListen = true, live = true) },
            onCloseRobo = { stopSelf() },
        )
        orb.setSharing(sharing)
        orb.setLive(RoboCaptureBridge.liveActive)
        if (orb.attach()) {
            floatingOrb = orb
            if (RoboCaptureBridge.panelVisible) orb.setPanelVisible(true)
            if (RoboCaptureBridge.bankMode) orb.setPipHidden(true)
        }
    }

    private fun openPanel(autoListen: Boolean, live: Boolean) {
        val anchor = floatingOrb?.anchorState()
        startActivity(
            RoboPanelActivity.intent(
                context = this,
                autoListen = autoListen,
                live = live,
                anchorYPx = anchor?.first ?: -1,
                dockedRight = anchor?.second ?: true,
            ),
        )
    }

    /**
     * Visão em tempo real + detecção de banco: com o painel fechado, lê a tela a cada
     * poucos segundos, atualiza a última leitura e troca orbe ↔ PiP conforme o app em foco.
     * Exige 2 leituras seguidas para trocar (sem piscar entre os dois visuais).
     */
    private fun startVisionLoop() {
        visionJob?.cancel()
        visionJob = scope.launch {
            var first = true
            while (isActive) {
                delay(if (first) 1_200L else VISION_INTERVAL_MS)
                first = false
                if (!sharing || RoboCaptureBridge.panelVisible) continue
                val frame = RoboCaptureBridge.frame() ?: continue
                val reading = withContext(Dispatchers.IO) {
                    runCatching { RoboScreenReader.read(frame) }.getOrNull()
                }
                frame.recycle()
                if (reading == null) continue
                // Sempre salva a leitura atual (inclusive em telas do Muvo, para enxergar valores).
                RoboCaptureBridge.setLatestReading(reading)
                // Telas do próprio Muvo mencionam "Nubank" no cartão do ROBO: não entra em modo banco/PiP.
                val isMuvoScreen = reading.lines.any { RoboScreenReader.norm(it).contains("muvo") }
                if (reading.bank != null && !isMuvoScreen) {
                    RoboPrefs.setLastBank(this@RoboOverlayService, reading.bank)
                    bankHits += 1
                    clearHits = 0
                    if (bankHits >= BANK_HITS_TO_SWITCH && !RoboCaptureBridge.bankMode) {
                        RoboCaptureBridge.setBankMode(true)
                        floatingOrb?.setPipHidden(true)
                        ensurePipVisible()
                    }
                } else {
                    clearHits += 1
                    bankHits = 0
                    if (clearHits >= CLEAR_HITS_TO_SWITCH && RoboCaptureBridge.bankMode) {
                        RoboCaptureBridge.setBankMode(false)
                        RoboPipActivity.dismiss()
                        floatingOrb?.setPipHidden(false)
                    }
                }
            }
        }
    }

    private fun maybeStartCapture() {
        if (capturer != null) return
        val projection = RoboProjectionHolder.obtain(this) ?: return
        try {
            capturer = RoboScreenCapturer(this, projection).also {
                it.onStopped = {
                    mainHandler.post {
                        Log.w(TAG, "screen share projection stopped by system")
                        sharing = false
                        capturer = null
                        RoboCaptureBridge.clearCapture()
                        floatingOrb?.setSharing(false)
                        RoboPipActivity.updateSharing(false)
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
            RoboPipActivity.updateSharing(true)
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
        RoboCaptureBridge.clearCapture()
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
            RoboPanelActivity.intent(this, autoListen = false, live = false),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val listen = PendingIntent.getActivity(
            this,
            5,
            RoboPanelActivity.intent(this, autoListen = true, live = true),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val stop = PendingIntent.getService(
            this,
            2,
            Intent(this, RoboOverlayService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val calar = PendingIntent.getService(
            this,
            6,
            Intent(this, RoboOverlayService::class.java).setAction(ACTION_STOP_SPEECH),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(getString(R.string.robo_notif_title))
            .setContentText(content)
            .setStyle(NotificationCompat.BigTextStyle().bigText(content))
            .setOngoing(true)
            .setContentIntent(panel)
            .addAction(0, "Calar", calar)
            .addAction(0, "Live", listen)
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
        private const val VISION_INTERVAL_MS = 4_000L
        private const val BANK_HITS_TO_SWITCH = 2
        private const val CLEAR_HITS_TO_SWITCH = 2
        const val CHANNEL_ID = "muvo_robo"
        const val NOTIF_ID = 7701
        const val ACTION_STOP = "com.muvo.app.robo.STOP"
        const val ACTION_STOP_SPEECH = "com.muvo.app.robo.STOP_SPEECH"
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
