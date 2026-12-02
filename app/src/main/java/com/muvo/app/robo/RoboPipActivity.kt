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
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import android.text.TextUtils
import android.util.Rational
import android.util.TypedValue
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.muvo.app.R

/**
 * Chip PiP horizontal compacto. Toque / ação "Abrir" abre o painel (texto + voz);
 * fechar no "X" encerra o ROBO por completo. Permanece visível mesmo em apps de banco.
 */
class RoboPipActivity : Activity() {

    private var started = false
    private var openingPanel = false
    private var dismissedProgrammatically = false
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
        val stroke = (2f * density).toInt().coerceAtLeast(2)

        val ring = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.parseColor("#0D0D0D"))
            setStroke(stroke, Color.parseColor("#A78BFA"))
        }

        val avatar = ImageView(this).apply {
            setImageResource(R.drawable.muvo_bot)
            scaleType = ImageView.ScaleType.CENTER_CROP
            background = ring
            clipToOutline = true
            outlineProvider = android.view.ViewOutlineProvider.BACKGROUND
            contentDescription = "Abrir Muvo ROBO"
        }

        val title = TextView(this).apply {
            text = "Muvo ROBO"
            setTextColor(Color.parseColor("#FAFAFA"))
            setTypeface(Typeface.DEFAULT_BOLD)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            includeFontPadding = false
        }

        val subtitle = TextView(this).apply {
            text = "Toque para abrir"
            setTextColor(Color.parseColor("#A1A1AA"))
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            includeFontPadding = false
        }

        val textColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            addView(title)
            addView(subtitle)
        }

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            val initialAvatar = (44 * density).toInt()
            addView(avatar, LinearLayout.LayoutParams(initialAvatar, initialAvatar))
            addView(
                textColumn,
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = (10 * density).toInt()
                },
            )
            setOnClickListener { expandToPanel(autoListen = false) }
            setOnLongClickListener {
                expandToPanel(autoListen = true)
                true
            }
        }

        val chipBg = GradientDrawable().apply {
            setColor(Color.parseColor("#0D0D0D"))
            setStroke((1.5f * density).toInt().coerceAtLeast(1), Color.parseColor("#2E2640"))
        }

        val root = object : FrameLayout(this) {
            override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
                super.onSizeChanged(w, h, oldw, oldh)
                if (w <= 0 || h <= 0) return
                val hPad = (w * 0.06f).toInt().coerceAtLeast((8 * density).toInt())
                val vPad = (h * 0.12f).toInt().coerceAtLeast((6 * density).toInt())
                row.setPadding(hPad, vPad, hPad, vPad)

                val avatarSide = (h * 0.64f).toInt()
                    .coerceIn((28 * density).toInt(), (72 * density).toInt())
                val avatarLp = avatar.layoutParams as LinearLayout.LayoutParams
                if (avatarLp.width != avatarSide || avatarLp.height != avatarSide) {
                    avatarLp.width = avatarSide
                    avatarLp.height = avatarSide
                    avatar.layoutParams = avatarLp
                }

                val gap = (w * 0.04f).toInt().coerceIn((6 * density).toInt(), (16 * density).toInt())
                val textLp = textColumn.layoutParams as LinearLayout.LayoutParams
                if (textLp.marginStart != gap) {
                    textLp.marginStart = gap
                    textColumn.layoutParams = textLp
                }

                title.setTextSize(TypedValue.COMPLEX_UNIT_PX, (h * 0.22f).coerceIn(11f * density, 22f * density))
                subtitle.setTextSize(TypedValue.COMPLEX_UNIT_PX, (h * 0.15f).coerceIn(9f * density, 15f * density))
            }
        }.apply {
            background = chipBg
            addView(
                row,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    Gravity.CENTER,
                ),
            )
        }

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
        dismissedProgrammatically = false
        enterPipIfPossible()
    }

    override fun onResume() {
        super.onResume()
        if (!isInPictureInPictureMode && !openingPanel && !dismissedProgrammatically && !isFinishing) {
            enterPipIfPossible()
        }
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
                // Fechou o PiP pelo botão X ou arrastando para dispensar: encerra o ROBO por completo.
                if (!openingPanel && !dismissedProgrammatically) {
                    RoboOverlayService.stop(this)
                }
                finishAndRemoveTask()
            }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (!openingPanel && !dismissedProgrammatically && !isFinishing) enterPipIfPossible()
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
        if (isInPictureInPictureMode || openingPanel || dismissedProgrammatically || isFinishing) return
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
                // Proporção horizontal mais fina suportada pelo Android (2.39:1), evitando o quadrado grande.
                .setAspectRatio(Rational(239, 100))
                .setActions(actions)
            if (Build.VERSION.SDK_INT >= 31) {
                builder.setSeamlessResizeEnabled(true)
            }
            enterPictureInPictureMode(builder.build())
        } catch (_: Throwable) {
            // Sem PiP: ainda assim o painel/notificação funcionam.
        }
    }

    override fun onDestroy() {
        if (receiverRegistered) {
            runCatching { unregisterReceiver(pipActionReceiver) }
            receiverRegistered = false
        }
        if (!isChangingConfigurations && !openingPanel && !dismissedProgrammatically) {
            RoboOverlayService.stop(this)
        }
        if (current === this) current = null
        super.onDestroy()
    }

    companion object {
        private const val ACTION_PIP_OPEN = "com.muvo.app.robo.PIP_OPEN"
        private const val ACTION_PIP_LISTEN = "com.muvo.app.robo.PIP_LISTEN"

        @Volatile private var current: RoboPipActivity? = null

        /** O painel aberto precisa do canto livre: fecha o chip PiP sem encerrar o ROBO. */
        fun dismiss() {
            current?.let {
                it.dismissedProgrammatically = true
                it.runOnUiThread { it.finishAndRemoveTask() }
            }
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
