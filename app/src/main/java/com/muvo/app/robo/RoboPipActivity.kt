package com.muvo.app.robo

import android.animation.ValueAnimator
import android.app.Activity
import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import android.text.TextUtils
import android.util.Rational
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.view.animation.LinearInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.muvo.app.R
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

/**
 * Orbe Muvo em Picture-in-Picture (PiP): permanece visível sobre bancos como o Nubank
 * sem usar AccessibilityService (zero alertas de antifraude) e sem ser ocultado por
 * HIDE_NON_SYSTEM_OVERLAY_WINDOWS. Ao tocar, abre o chat compacto ancorado na mesma posição.
 */
class RoboPipActivity : Activity() {

    private var started = false
    private var openingPanel = false
    private var dismissedProgrammatically = false
    private var receiverRegistered = false

    private lateinit var backdropView: PipOrbBackdropView
    private lateinit var badgeView: TextView
    private lateinit var subtitleView: TextView

    private val pipActionReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                ACTION_PIP_OPEN -> expandToPanel(autoListen = false, live = false)
                ACTION_PIP_LISTEN -> expandToPanel(autoListen = true, live = true)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        current = this
        registerPipActions()
        val density = resources.displayMetrics.density

        backdropView = PipOrbBackdropView(this).apply {
            setSharing(RoboCaptureBridge.sharing)
        }

        val avatar = ImageView(this).apply {
            setImageResource(R.drawable.muvo_bot)
            scaleType = ImageView.ScaleType.CENTER_CROP
            clipToOutline = true
            outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(view: View, outline: Outline) {
                    outline.setOval(0, 0, view.width, view.height)
                }
            }
            contentDescription = "Abrir Muvo ROBO"
        }

        val title = TextView(this).apply {
            text = "Muvo"
            setTextColor(Color.parseColor("#FAFAFA"))
            setTypeface(Typeface.DEFAULT_BOLD)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            includeFontPadding = false
        }

        badgeView = TextView(this).apply {
            setTypeface(Typeface.DEFAULT_BOLD)
            maxLines = 1
            includeFontPadding = false
            gravity = Gravity.CENTER
        }

        val titleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(title)
            addView(
                badgeView,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                ).apply {
                    marginStart = (6 * density).toInt()
                },
            )
        }

        subtitleView = TextView(this).apply {
            text = "Chat · Voz"
            setTextColor(Color.parseColor("#CBD5E1"))
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            includeFontPadding = false
        }

        val textColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            addView(titleRow)
            addView(
                subtitleView,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                ).apply {
                    topMargin = (2 * density).toInt()
                },
            )
        }

        val root = object : FrameLayout(this) {
            override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
                super.onSizeChanged(w, h, oldw, oldh)
                if (w <= 0 || h <= 0) return

                val orbZone = (h * 0.78f).coerceAtMost(w * 0.42f)
                val leftPad = (w * 0.06f).coerceAtLeast(8f * density)
                val orbCx = leftPad + orbZone * 0.5f
                val orbCy = h * 0.5f
                backdropView.updateOrbCenter(orbCx, orbCy, orbZone * 0.5f)

                val avatarSide = (orbZone * 0.66f).toInt().coerceAtLeast((22 * density).toInt())
                val avatarLp = avatar.layoutParams as LayoutParams
                val avatarLeft = (orbCx - avatarSide / 2f).toInt()
                val avatarTop = (orbCy - avatarSide / 2f).toInt()
                if (avatarLp.width != avatarSide || avatarLp.leftMargin != avatarLeft || avatarLp.topMargin != avatarTop) {
                    avatarLp.width = avatarSide
                    avatarLp.height = avatarSide
                    avatarLp.leftMargin = avatarLeft
                    avatarLp.topMargin = avatarTop
                    avatar.layoutParams = avatarLp
                }

                val textStart = (leftPad + orbZone + (w * 0.04f).coerceAtLeast(6f * density)).toInt()
                val rightPad = (w * 0.06f).coerceAtLeast(8f * density).toInt()
                val textLp = textColumn.layoutParams as LayoutParams
                if (textLp.leftMargin != textStart || textLp.rightMargin != rightPad) {
                    textLp.leftMargin = textStart
                    textLp.rightMargin = rightPad
                    textColumn.layoutParams = textLp
                }

                title.setTextSize(TypedValue.COMPLEX_UNIT_PX, (h * 0.24f).coerceIn(11f * density, 20f * density))
                badgeView.setTextSize(TypedValue.COMPLEX_UNIT_PX, (h * 0.115f).coerceIn(7.5f * density, 11f * density))
                val bhPad = (h * 0.065f).toInt().coerceIn((4 * density).toInt(), (8 * density).toInt())
                val bvPad = (h * 0.025f).toInt().coerceIn((1 * density).toInt(), (3 * density).toInt())
                badgeView.setPadding(bhPad, bvPad, bhPad, bvPad)
                subtitleView.setTextSize(TypedValue.COMPLEX_UNIT_PX, (h * 0.155f).coerceIn(9f * density, 14f * density))
            }
        }.apply {
            addView(
                backdropView,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                ),
            )
            addView(
                avatar,
                FrameLayout.LayoutParams(
                    (36 * density).toInt(),
                    (36 * density).toInt(),
                    Gravity.TOP or Gravity.START,
                ),
            )
            addView(
                textColumn,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    Gravity.CENTER_VERTICAL,
                ),
            )
            setOnClickListener { expandToPanel(autoListen = false, live = false) }
            setOnLongClickListener {
                expandToPanel(autoListen = true, live = true)
                true
            }
        }

        applySharingVisual(RoboCaptureBridge.sharing)

        setContentView(
            root,
            ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT),
        )
        enterPipIfPossible()
    }

    override fun onStart() {
        super.onStart()
        started = true
        backdropView.startAnimationLoop()
    }

    override fun onStop() {
        started = false
        backdropView.stopAnimationLoop()
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        openingPanel = false
        dismissedProgrammatically = false
        applySharingVisual(RoboCaptureBridge.sharing)
        enterPipIfPossible()
    }

    override fun onResume() {
        super.onResume()
        applySharingVisual(RoboCaptureBridge.sharing)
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
                expandToPanel(autoListen = false, live = false)
            } else {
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

    private fun applySharingVisual(sharing: Boolean) {
        backdropView.setSharing(sharing)
        val density = resources.displayMetrics.density
        if (sharing) {
            badgeView.text = "AO VIVO"
            badgeView.setTextColor(Color.parseColor("#86EFAC"))
            badgeView.background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 999f
                setColor(Color.parseColor("#244ADE80"))
                setStroke((0.8f * density).toInt().coerceAtLeast(1), Color.parseColor("#664ADE80"))
            }
            subtitleView.text = "Chat · Voz"
        } else {
            badgeView.text = "ROBO"
            badgeView.setTextColor(Color.parseColor("#DDD6FE"))
            badgeView.background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 999f
                setColor(Color.parseColor("#28A78BFA"))
                setStroke((0.8f * density).toInt().coerceAtLeast(1), Color.parseColor("#66A78BFA"))
            }
            subtitleView.text = "Toque para abrir"
        }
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

    private fun currentAnchor(): Pair<Int, Boolean> {
        return try {
            if (Build.VERSION.SDK_INT >= 30) {
                val maxBounds = windowManager.maximumWindowMetrics.bounds
                val curBounds = windowManager.currentWindowMetrics.bounds
                val dockedRight = curBounds.centerX() >= maxBounds.centerX()
                curBounds.centerY() to dockedRight
            } else {
                val loc = IntArray(2)
                window.decorView.getLocationOnScreen(loc)
                val centerY = loc[1] + window.decorView.height / 2
                centerY to true
            }
        } catch (_: Throwable) {
            -1 to true
        }
    }

    private fun expandToPanel(autoListen: Boolean, live: Boolean) {
        if (openingPanel) return
        openingPanel = true
        val (anchorY, dockedRight) = currentAnchor()
        startActivity(
            RoboPanelActivity.intent(
                context = this,
                autoListen = autoListen,
                live = live,
                anchorYPx = anchorY,
                dockedRight = dockedRight,
            ),
        )
        finishAndRemoveTask()
    }

    private fun enterPipIfPossible() {
        if (Build.VERSION.SDK_INT < 26) return
        if (isInPictureInPictureMode || openingPanel || dismissedProgrammatically || isFinishing) return
        try {
            // Broadcast interno recebido pela Activity visível em PiP evita bloqueio BAL no Android 15.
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
                    "Chat",
                    "Abrir chat do Muvo",
                    open,
                ),
                RemoteAction(
                    Icon.createWithResource(this, R.drawable.ic_pip_mic),
                    "Live",
                    "Modo Live: conversa contínua por voz",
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
                // Proporção horizontal mais fina suportada pelo Android (2.39:1).
                .setAspectRatio(Rational(239, 100))
                .setActions(actions)
            if (Build.VERSION.SDK_INT >= 31) {
                builder.setSeamlessResizeEnabled(true)
            }
            enterPictureInPictureMode(builder.build())
        } catch (_: Throwable) {
            // Sem PiP: notificação e painel continuam funcionando.
        }
    }

    override fun onDestroy() {
        backdropView.stopAnimationLoop()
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

    /**
     * Fundo obsidian + anel iridescente rotativo + halo pulsante do orbe Muvo,
     * sem alocações por quadro.
     */
    private class PipOrbBackdropView(context: Context) : View(context) {
        private val density = context.resources.displayMetrics.density
        private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F0F1A")
            style = Paint.Style.FILL
        }
        private val ambientPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0B0B12")
            style = Paint.Style.FILL
        }
        private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
        }
        private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
        }
        private val dotCutoutPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F0F1A")
            style = Paint.Style.FILL
        }
        private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }

        private val ringColors = intArrayOf(
            Color.parseColor("#A78BFA"),
            Color.parseColor("#38BDF8"),
            Color.parseColor("#4ADE80"),
            Color.parseColor("#C084FC"),
            Color.parseColor("#A78BFA"),
        )
        private val borderColors = intArrayOf(
            Color.parseColor("#88A78BFA"),
            Color.parseColor("#5538BDF8"),
            Color.parseColor("#444ADE80"),
            Color.parseColor("#77C084FC"),
            Color.parseColor("#88A78BFA"),
        )

        private var ringShader: SweepGradient? = null
        private var borderShader: SweepGradient? = null
        private val ringMatrix = Matrix()
        private val borderMatrix = Matrix()
        private val borderRect = RectF()

        private var orbCx = 0f
        private var orbCy = 0f
        private var orbRadius = 0f
        private var phase = 0f
        private var sharing = false
        private var animator: ValueAnimator? = null

        fun setSharing(active: Boolean) {
            if (sharing == active) return
            sharing = active
            invalidate()
        }

        fun updateOrbCenter(cx: Float, cy: Float, radius: Float) {
            orbCx = cx
            orbCy = cy
            orbRadius = radius
            rebuildShaders()
            invalidate()
        }

        override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
            super.onSizeChanged(w, h, oldw, oldh)
            val stroke = (1.5f * density).coerceAtLeast(1.5f)
            borderPaint.strokeWidth = stroke
            borderRect.set(stroke / 2f, stroke / 2f, w - stroke / 2f, h - stroke / 2f)
            borderShader = SweepGradient(w / 2f, h / 2f, borderColors, null)
            borderPaint.shader = borderShader
            rebuildShaders()
        }

        private fun rebuildShaders() {
            if (orbRadius <= 0f || width <= 0 || height <= 0) return
            ringPaint.strokeWidth = (orbRadius * 0.11f).coerceIn(1.8f * density, 3.2f * density)
            ringShader = SweepGradient(orbCx, orbCy, ringColors, null)
            ringPaint.shader = ringShader

            val ambientR = (min(width, height) * 1.1f).coerceAtLeast(orbRadius * 2.2f)
            ambientPaint.shader = RadialGradient(
                orbCx,
                orbCy,
                ambientR,
                intArrayOf(Color.parseColor("#36A78BFA"), Color.parseColor("#1438BDF8"), Color.TRANSPARENT),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP,
            )

            haloPaint.shader = RadialGradient(
                orbCx,
                orbCy,
                orbRadius * 1.15f,
                intArrayOf(Color.parseColor("#66A78BFA"), Color.parseColor("#2438BDF8"), Color.TRANSPARENT),
                floatArrayOf(0.45f, 0.78f, 1f),
                Shader.TileMode.CLAMP,
            )
        }

        fun startAnimationLoop() {
            if (animator?.isRunning == true) return
            animator?.cancel()
            animator = ValueAnimator.ofFloat(0f, 1f).apply {
                duration = 3_600L
                repeatCount = ValueAnimator.INFINITE
                interpolator = LinearInterpolator()
                addUpdateListener {
                    phase = it.animatedValue as Float
                    invalidate()
                }
                start()
            }
        }

        fun stopAnimationLoop() {
            animator?.cancel()
            animator = null
        }

        override fun onDraw(canvas: Canvas) {
            val w = width.toFloat()
            val h = height.toFloat()
            if (w <= 0f || h <= 0f) return

            canvas.drawRect(0f, 0f, w, h, bgPaint)
            if (orbRadius > 0f) {
                canvas.drawRect(0f, 0f, w, h, ambientPaint)

                val pulse = (0.5f + 0.5f * sin(phase * 2.0 * PI * 2.0)).toFloat()
                haloPaint.alpha = (165 + 75 * pulse).toInt().coerceIn(0, 255)
                canvas.drawCircle(orbCx, orbCy, orbRadius * (1.02f + 0.08f * pulse), haloPaint)

                val coreR = orbRadius * 0.80f
                canvas.drawCircle(orbCx, orbCy, coreR, corePaint)

                ringShader?.let { shader ->
                    ringMatrix.setRotate(phase * 360f, orbCx, orbCy)
                    shader.setLocalMatrix(ringMatrix)
                    canvas.drawCircle(orbCx, orbCy, coreR - ringPaint.strokeWidth * 0.5f, ringPaint)
                }

                // Ponto de status ao vivo no canto inferior direito do orbe.
                val dotDist = coreR * 0.74f
                val dx = orbCx + dotDist
                val dy = orbCy + dotDist
                val dotR = (orbRadius * 0.16f).coerceIn(2.6f * density, 4.5f * density)
                canvas.drawCircle(dx, dy, dotR * 1.45f, dotCutoutPaint)
                dotPaint.color = if (sharing) Color.parseColor("#4ADE80") else Color.parseColor("#FB923C")
                canvas.drawCircle(dx, dy, dotR, dotPaint)
            }

            borderShader?.let { shader ->
                borderMatrix.setRotate(-phase * 360f, w / 2f, h / 2f)
                shader.setLocalMatrix(borderMatrix)
                val cornerR = (16f * density).coerceAtMost(min(w, h) * 0.25f)
                canvas.drawRoundRect(borderRect, cornerR, cornerR, borderPaint)
            }
        }
    }

    companion object {
        private const val ACTION_PIP_OPEN = "com.muvo.app.robo.PIP_OPEN"
        private const val ACTION_PIP_LISTEN = "com.muvo.app.robo.PIP_LISTEN"

        @Volatile private var current: RoboPipActivity? = null

        fun isAlive(): Boolean = current?.let { !it.isFinishing && !it.isDestroyed } == true

        fun updateSharing(sharing: Boolean) {
            current?.let { act ->
                act.runOnUiThread {
                    if (!act.isFinishing && !act.isDestroyed) act.applySharingVisual(sharing)
                }
            }
        }

        /** Fecha o PiP sem encerrar o ROBO (ex.: ao abrir o painel ou encerrar o serviço). */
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
