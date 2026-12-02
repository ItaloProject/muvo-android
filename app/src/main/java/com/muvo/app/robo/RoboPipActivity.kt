package com.muvo.app.robo

import android.app.Activity
import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import android.util.Rational
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import com.muvo.app.R

/**
 * Chip PiP circular escuro. Toque / ação "Abrir" abre o painel (texto + voz).
 * Bancos escondem overlay; PiP permanece.
 */
class RoboPipActivity : Activity() {

    private var started = false
    private var openingPanel = false
    private var receiverRegistered = false

    private val pipActionReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                ACTION_PIP_OPEN -> expandToPanel(autoListen = false)
                ACTION_PIP_LISTEN -> expandToPanel(autoListen = true)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        current = this
        registerPipActions()
        val density = resources.displayMetrics.density
        val pad = (12 * density).toInt()
        val stroke = (2.5f * density).toInt().coerceAtLeast(2)

        val root = object : FrameLayout(this) {
            override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
                super.onSizeChanged(w, h, oldw, oldh)
                val side = (minOf(w, h) - pad * 2).coerceAtLeast((48 * density).toInt())
                getChildAt(0)?.let { child ->
                    val lp = child.layoutParams as LayoutParams
                    if (lp.width != side || lp.height != side) {
                        lp.width = side
                        lp.height = side
                        child.layoutParams = lp
                    }
                }
            }
        }.apply {
            setBackgroundColor(Color.parseColor("#0D0D0D"))
        }

        val ring = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.parseColor("#0D0D0D"))
            setStroke(stroke, Color.parseColor("#A78BFA"))
        }

        val image = ImageView(this).apply {
            setImageResource(R.drawable.muvo_bot)
            scaleType = ImageView.ScaleType.CENTER_CROP
            background = ring
            clipToOutline = true
            outlineProvider = android.view.ViewOutlineProvider.BACKGROUND
            contentDescription = "Abrir Muvo ROBO"
            setOnClickListener { expandToPanel(autoListen = false) }
            setOnLongClickListener {
                expandToPanel(autoListen = true)
                true
            }
        }

        val initialSide = (96 * density).toInt()
        root.addView(
            image,
            FrameLayout.LayoutParams(initialSide, initialSide, Gravity.CENTER),
        )
        setContentView(
            root,
            ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT),
        )
        enterPipIfPossible()
    }

    override fun onStart() {
        super.onStart()
        started = true
    }

    override fun onStop() {
        started = false
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        openingPanel = false
        enterPipIfPossible()
    }

    override fun onResume() {
        super.onResume()
        if (!isInPictureInPictureMode && !openingPanel && !isFinishing) enterPipIfPossible()
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration,
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        if (!isInPictureInPictureMode && !isFinishing) {
            if (started) {
                // Expandiu o PiP: abre o painel de texto/voz e encerra a Activity PiP.
                expandToPanel(autoListen = false)
            } else {
                // Fechou o PiP (botão X ou arrastou para dispensar): não reabre o painel.
                finishAndRemoveTask()
            }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (!openingPanel && !isFinishing) enterPipIfPossible()
    }

    private fun registerPipActions() {
        if (receiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(ACTION_PIP_OPEN)
            addAction(ACTION_PIP_LISTEN)
        }
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(pipActionReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(pipActionReceiver, filter)
        }
        receiverRegistered = true
    }

    private fun expandToPanel(autoListen: Boolean) {
        if (openingPanel) return
        openingPanel = true
        startActivity(RoboPanelActivity.intent(this, autoListen = autoListen))
        finishAndRemoveTask()
    }

    private fun enterPipIfPossible() {
        if (Build.VERSION.SDK_INT < 26) return
        if (isInPictureInPictureMode || openingPanel || isFinishing) return
        try {
            // Usa Broadcast interno recebido pela própria Activity visível em PiP
            // para evitar bloqueio BAL (result code 102) de PendingIntent.getActivity no Android 15.
            val open = PendingIntent.getBroadcast(
                this,
                40,
                Intent(ACTION_PIP_OPEN).setPackage(packageName),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val listen = PendingIntent.getBroadcast(
                this,
                41,
                Intent(ACTION_PIP_LISTEN).setPackage(packageName),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val stop = PendingIntent.getService(
                this,
                42,
                Intent(this, RoboOverlayService::class.java).setAction(RoboOverlayService.ACTION_STOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val actions = listOf(
                RemoteAction(
                    Icon.createWithResource(this, R.drawable.ic_pip_chat),
                    "Abrir",
                    "Abrir painel do Muvo",
                    open,
                ),
                RemoteAction(
                    Icon.createWithResource(this, R.drawable.ic_pip_mic),
                    "Falar",
                    "Abrir e ouvir",
                    listen,
                ),
                RemoteAction(
                    Icon.createWithResource(this, R.drawable.ic_pip_close),
                    "Encerrar",
                    "Encerrar ROBO",
                    stop,
                ),
            )
            val builder = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(1, 1))
                .setActions(actions)
            if (Build.VERSION.SDK_INT >= 31) {
                builder.setSeamlessResizeEnabled(true)
            }
            enterPictureInPictureMode(builder.build())
        } catch (_: Throwable) {
            // Sem PiP: ainda assim o overlay/painel funcionam.
        }
    }

    override fun onDestroy() {
        if (receiverRegistered) {
            runCatching { unregisterReceiver(pipActionReceiver) }
            receiverRegistered = false
        }
        if (current === this) current = null
        super.onDestroy()
    }

    companion object {
        private const val ACTION_PIP_OPEN = "com.muvo.app.robo.PIP_OPEN"
        private const val ACTION_PIP_LISTEN = "com.muvo.app.robo.PIP_LISTEN"

        @Volatile private var current: RoboPipActivity? = null

        /** O painel aberto precisa do canto livre: o chip PiP ficava por cima dos botões. */
        fun dismiss() {
            current?.let { it.runOnUiThread { it.finishAndRemoveTask() } }
        }

        fun intent(context: Context): Intent =
            Intent(context, RoboPipActivity::class.java)
                .addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_REORDER_TO_FRONT,
                )
    }
}
