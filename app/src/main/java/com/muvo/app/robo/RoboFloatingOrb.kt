package com.muvo.app.robo

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowInsets
import android.view.WindowManager
import android.view.animation.AccelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.view.animation.LinearInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.muvo.app.R
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

/**
 * Assistente flutuante dinâmico do Muvo (substitui o PiP retangular estilo player de vídeo).
 *
 * - Orbe compacto (52dp) com anel iridescente contínuo, brilho suave e ponto de status ao vivo.
 * - Arraste fluido com física de mola nas bordas (VelocityTracker + OvershootInterpolator).
 * - Alvo magnético na base da tela ao arrastar ("Solte para encerrar") com feedback háptico.
 * - Toque único expande uma cápsula de vidro flutuante com ações rápidas (Chat, Falar, Encerrar),
 *   mantendo o orbe ancorado no mesmo pixel e recolhendo ao tocar fora.
 * - Recolhe suavemente junto à borda após inatividade para não atrapalhar outros apps.
 */
class RoboFloatingOrb(
    private val context: Context,
    private val windowManager: WindowManager,
    private val windowType: Int,
    private val onOpenChat: () -> Unit,
    private val onOpenVoice: () -> Unit,
    private val onCloseRobo: () -> Unit,
) {
    private val handler = Handler(Looper.getMainLooper())
    private val density = context.resources.displayMetrics.density
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop

    private val orbWindowSize = dp(68)
    private val pillWidth = dp(236)
    private val pillHeight = dp(56)
    private val edgeMargin = dp(6)
    private val tuckOffsetPx = dp(10).toFloat()
    private val magnetRadiusPx = dp(88).toFloat()

    private var rootView: FrameLayout? = null
    private var pillBackground: View? = null
    private var actionsRow: LinearLayout? = null
    private var orbView: OrbAvatarView? = null
    private var btnChat: View? = null
    private var btnVoice: View? = null
    private var btnClose: View? = null
    private var params: WindowManager.LayoutParams? = null

    private var dismissView: DismissZoneView? = null
    private var dismissParams: WindowManager.LayoutParams? = null
    private var dismissShowing = false

    private var attached = false
    private var expanded = false
    private var animatingTransition = false
    private var dockedRight = true
    private var panelHidden = false
    private var pipHidden = false
    private var liveActive = false
    private var sharing = false
    private var destroyed = false

    private var snapAnimator: ValueAnimator? = null

    private val idleTuckRunnable = Runnable { applyIdleTuck(true) }
    private val autoCollapseRunnable = Runnable { if (expanded) collapse() }

    fun attach(): Boolean {
        if (destroyed || attached) return attached
        if (windowType == WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY && !RoboPermissions.canDrawOverlay(context)) {
            Log.w(TAG, "overlay permission missing")
            return false
        }

        val (sw, sh, topInset, bottomInset) = screenMetrics()
        val savedX = RoboPrefs.bubbleX(context)
        val savedY = RoboPrefs.bubbleY(context)
        dockedRight = if (savedX >= 0) (savedX + orbWindowSize / 2) >= sw / 2 else true
        val initialX = if (dockedRight) sw - orbWindowSize - edgeMargin else edgeMargin
        val minY = topInset + dp(12)
        val maxY = (sh - bottomInset - orbWindowSize - dp(16)).coerceAtLeast(minY)
        val initialY = if (savedY >= 0) savedY.coerceIn(minY, maxY) else (sh * 0.42f).toInt().coerceIn(minY, maxY)

        val lp = WindowManager.LayoutParams(
            orbWindowSize,
            orbWindowSize,
            windowType,
            baseFlags(watchOutside = false),
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = initialX
            y = initialY
        }

        val container = object : FrameLayout(context) {
            override fun onTouchEvent(event: MotionEvent): Boolean {
                if (event.actionMasked == MotionEvent.ACTION_OUTSIDE && expanded) {
                    collapse()
                    return true
                }
                return super.onTouchEvent(event)
            }
        }.apply {
            clipChildren = false
            clipToPadding = false
        }

        // Sem elevation na cápsula de fundo: elevation > 0 sobrepunha sombra escura acima dos botões irmãos.
        val pillBg = CapsuleGlassView(context).apply {
            elevation = 0f
            visibility = View.GONE
            alpha = 0f
        }
        container.addView(
            pillBg,
            FrameLayout.LayoutParams(pillWidth - dp(12), pillHeight).apply {
                gravity = Gravity.CENTER_VERTICAL or Gravity.START
                marginStart = dp(6)
            },
        )

        val actions = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            elevation = dp(4).toFloat()
            visibility = View.GONE
            clipChildren = false
            clipToPadding = false
        }

        val chatBtn = buildActionButton(
            iconRes = R.drawable.ic_pip_chat,
            contentDesc = "Abrir chat",
            bgColor = Color.parseColor("#33FFFFFF"),
            strokeColor = Color.parseColor("#66FFFFFF"),
            iconTint = Color.WHITE,
        ) {
            launchAction { onOpenChat() }
        }
        val voiceBtn = buildActionButton(
            iconRes = R.drawable.ic_pip_mic,
            contentDesc = "Falar com o Muvo",
            bgColor = Color.parseColor("#8B5CF6"),
            strokeColor = Color.parseColor("#99DDD6FE"),
            iconTint = Color.WHITE,
        ) {
            launchAction { onOpenVoice() }
        }
        val closeBtn = buildActionButton(
            iconRes = R.drawable.ic_pip_close,
            contentDesc = "Encerrar ROBO",
            bgColor = Color.parseColor("#3BEF4444"),
            strokeColor = Color.parseColor("#7AF87171"),
            iconTint = Color.parseColor("#FECACA"),
        ) {
            dismissWithAnimation()
        }

        btnChat = chatBtn
        btnVoice = voiceBtn
        btnClose = closeBtn
        container.addView(
            actions,
            FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, pillHeight).apply {
                gravity = Gravity.CENTER_VERTICAL or Gravity.START
            },
        )

        val orb = OrbAvatarView(context).apply {
            contentDescription = "Muvo ROBO"
            elevation = dp(6).toFloat()
            setSharing(sharing)
        }
        container.addView(
            orb,
            FrameLayout.LayoutParams(orbWindowSize, orbWindowSize).apply {
                gravity = Gravity.CENTER_VERTICAL or Gravity.START
            },
        )

        setupOrbTouch(orb)

        rootView = container
        pillBackground = pillBg
        actionsRow = actions
        orbView = orb
        params = lp

        layoutForSide()

        return try {
            windowManager.addView(container, lp)
            attached = true
            if (panelHidden || pipHidden) {
                container.visibility = View.GONE
            } else {
                orb.scaleX = 0.4f
                orb.scaleY = 0.4f
                orb.alpha = 0f
                orb.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .alpha(1f)
                    .setDuration(280L)
                    .setInterpolator(OvershootInterpolator(1.2f))
                    .start()
                scheduleIdleTuck()
            }
            Log.i(TAG, "floating orb attached at ($initialX, $initialY), right=$dockedRight")
            true
        } catch (t: Throwable) {
            Log.e(TAG, "attach failed", t)
            cleanupViews()
            false
        }
    }

    fun setSharing(active: Boolean) {
        sharing = active
        orbView?.setSharing(active)
    }

    /** Modo Live ativo: o anel gira mais rápido, como a onda do Gemini Live. */
    fun setLive(active: Boolean) {
        liveActive = active
        orbView?.setLive(active)
    }

    /** Esconde o orbe enquanto o PiP está visível sobre um banco (que oculta overlays comuns). */
    fun setPipHidden(hidden: Boolean) {
        pipHidden = hidden
        val root = rootView ?: return
        if (!attached) return
        if (hidden) {
            cancelTimers()
            hideDismissZone(immediate = true)
            root.visibility = View.GONE
        } else if (!panelHidden) {
            root.visibility = View.VISIBLE
            scheduleIdleTuck()
        }
    }

    /** Posição vertical central (px) e lado ancorado, para o chat abrir exatamente ao lado do orbe. */
    fun anchorState(): Pair<Int, Boolean> {
        val lp = params
        val centerY = if (lp != null) lp.y + orbWindowSize / 2 else (screenMetrics().height * 0.42f).toInt()
        return centerY to dockedRight
    }

    fun setPanelVisible(visible: Boolean) {
        panelHidden = visible
        val root = rootView ?: return
        val orb = orbView ?: return
        if (!attached) return
        if (visible) {
            cancelTimers()
            hideDismissZone(immediate = true)
            if (expanded) collapse(immediate = true)
            orb.animate().cancel()
            orb.animate()
                .scaleX(0.65f)
                .scaleY(0.65f)
                .alpha(0f)
                .setDuration(130L)
                .setInterpolator(AccelerateInterpolator())
                .withEndAction {
                    if (panelHidden) root.visibility = View.GONE
                }
                .start()
        } else {
            if (pipHidden) return
            root.visibility = View.VISIBLE
            orb.animate().cancel()
            orb.translationX = 0f
            orb.scaleX = 0.65f
            orb.scaleY = 0.65f
            orb.alpha = 0f
            orb.animate()
                .scaleX(1f)
                .scaleY(1f)
                .alpha(1f)
                .setDuration(240L)
                .setInterpolator(OvershootInterpolator(1.1f))
                .start()
            scheduleIdleTuck()
        }
    }

    fun onConfigurationChanged() {
        if (!attached || destroyed) return
        if (expanded) collapse(immediate = true)
        hideDismissZone(immediate = true)
        val lp = params ?: return
        val root = rootView ?: return
        val (sw, sh, topInset, bottomInset) = screenMetrics()
        val targetX = if (dockedRight) sw - orbWindowSize - edgeMargin else edgeMargin
        val minY = topInset + dp(12)
        val maxY = (sh - bottomInset - orbWindowSize - dp(16)).coerceAtLeast(minY)
        lp.x = targetX
        lp.y = lp.y.coerceIn(minY, maxY)
        runCatching { windowManager.updateViewLayout(root, lp) }
        RoboPrefs.setBubblePosition(context, lp.x, lp.y)
    }

    fun destroy() {
        if (destroyed) return
        destroyed = true
        cancelTimers()
        snapAnimator?.cancel()
        snapAnimator = null
        hideDismissZone(immediate = true)
        cleanupViews()
    }

    // -----------------------------------------------------------------------------------------
    // Expansão / recolhimento da cápsula de ações
    // -----------------------------------------------------------------------------------------

    private fun expand() {
        if (expanded || animatingTransition || !attached || panelHidden) return
        val root = rootView ?: return
        val lp = params ?: return
        val pill = pillBackground ?: return
        val actions = actionsRow ?: return
        val orb = orbView ?: return

        animatingTransition = true
        expanded = true
        cancelTimers()
        applyIdleTuck(false)

        val (sw, _, _, _) = screenMetrics()
        val delta = pillWidth - orbWindowSize
        lp.width = pillWidth
        lp.flags = baseFlags(watchOutside = true)
        if (dockedRight) {
            lp.x = (lp.x - delta).coerceAtLeast(edgeMargin)
        } else {
            lp.x = lp.x.coerceAtMost((sw - pillWidth - edgeMargin).coerceAtLeast(0))
        }
        layoutForSide()
        runCatching { windowManager.updateViewLayout(root, lp) }

        pill.visibility = View.VISIBLE
        pill.alpha = 0f
        pill.pivotX = if (dockedRight) (pillWidth - dp(12) - orbWindowSize / 2f) else (orbWindowSize / 2f)
        pill.pivotY = pillHeight / 2f
        pill.scaleX = 0.28f
        pill.scaleY = 0.85f
        pill.animate()
            .scaleX(1f)
            .scaleY(1f)
            .alpha(1f)
            .setDuration(220L)
            .setInterpolator(OvershootInterpolator(0.75f))
            .withEndAction { animatingTransition = false }
            .start()

        actions.visibility = View.VISIBLE
        val orderedButtons = orderedActionButtons()
        val slideFrom = if (dockedRight) dp(14).toFloat() else -dp(14).toFloat()
        orderedButtons.forEachIndexed { idx, btn ->
            val cascadeIndex = if (dockedRight) (orderedButtons.lastIndex - idx) else idx
            btn.animate().cancel()
            btn.alpha = 0f
            btn.scaleX = 0.65f
            btn.scaleY = 0.65f
            btn.translationX = slideFrom
            btn.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .translationX(0f)
                .setStartDelay(cascadeIndex * 28L)
                .setDuration(210L)
                .setInterpolator(OvershootInterpolator(1.05f))
                .start()
        }

        orb.animate().cancel()
        orb.animate()
            .scaleX(1.05f)
            .scaleY(1.05f)
            .setDuration(110L)
            .withEndAction {
                orb.animate().scaleX(1f).scaleY(1f).setDuration(130L).start()
            }
            .start()

        handler.postDelayed(autoCollapseRunnable, AUTO_COLLAPSE_MS)
    }

    private fun collapse(immediate: Boolean = false, onDone: (() -> Unit)? = null) {
        if (!expanded) {
            onDone?.invoke()
            return
        }
        val root = rootView ?: return
        val lp = params ?: return
        val pill = pillBackground ?: return
        val actions = actionsRow ?: return

        handler.removeCallbacks(autoCollapseRunnable)
        expanded = false

        val finishCollapse = {
            pill.visibility = View.GONE
            actions.visibility = View.GONE
            val (sw, _, _, _) = screenMetrics()
            lp.width = orbWindowSize
            lp.flags = baseFlags(watchOutside = false)
            lp.x = if (dockedRight) sw - orbWindowSize - edgeMargin else edgeMargin
            layoutForSide()
            if (attached) runCatching { windowManager.updateViewLayout(root, lp) }
            animatingTransition = false
            if (!panelHidden) scheduleIdleTuck()
            onDone?.invoke()
        }

        if (immediate) {
            pill.animate().cancel()
            orderedActionButtons().forEach { it.animate().cancel() }
            finishCollapse()
            return
        }

        animatingTransition = true
        pill.pivotX = if (dockedRight) (pillWidth - dp(12) - orbWindowSize / 2f) else (orbWindowSize / 2f)
        pill.animate().cancel()
        pill.animate()
            .scaleX(0.28f)
            .scaleY(0.85f)
            .alpha(0f)
            .setDuration(150L)
            .setInterpolator(AccelerateInterpolator())
            .withEndAction { finishCollapse() }
            .start()

        orderedActionButtons().forEach { btn ->
            btn.animate().cancel()
            btn.animate()
                .alpha(0f)
                .scaleX(0.65f)
                .scaleY(0.65f)
                .setDuration(110L)
                .start()
        }
    }

    private fun launchAction(action: () -> Unit) {
        orbView?.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
        // Esconde antes de abrir o painel para a captura de tela do banco ficar 100% limpa.
        collapse(immediate = true)
        setPanelVisible(true)
        action()
        handler.postDelayed(
            {
                if (!destroyed && attached && panelHidden && !RoboCaptureBridge.panelVisible) {
                    setPanelVisible(false)
                }
            },
            1_500L,
        )
    }

    private fun dismissWithAnimation() {
        val orb = orbView
        orb?.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
        collapse(immediate = true)
        cancelTimers()
        if (orb == null) {
            onCloseRobo()
            return
        }
        orb.animate().cancel()
        orb.animate()
            .scaleX(0.2f)
            .scaleY(0.2f)
            .alpha(0f)
            .setDuration(160L)
            .setInterpolator(AccelerateInterpolator())
            .withEndAction { onCloseRobo() }
            .start()
    }

    private fun layoutForSide() {
        val orb = orbView ?: return
        val actions = actionsRow ?: return
        val chat = btnChat ?: return
        val voice = btnVoice ?: return
        val close = btnClose ?: return

        val orbLp = orb.layoutParams as FrameLayout.LayoutParams
        val actionsLp = actions.layoutParams as FrameLayout.LayoutParams

        actions.removeAllViews()
        if (expanded) {
            if (dockedRight) {
                orbLp.gravity = Gravity.CENTER_VERTICAL or Gravity.END
                actionsLp.gravity = Gravity.CENTER_VERTICAL or Gravity.START
                actionsLp.marginStart = dp(14)
                actionsLp.marginEnd = 0
                addButtonToRow(actions, close, marginEndDp = 9)
                addButtonToRow(actions, voice, marginEndDp = 9)
                addButtonToRow(actions, chat, marginEndDp = 0)
            } else {
                orbLp.gravity = Gravity.CENTER_VERTICAL or Gravity.START
                actionsLp.gravity = Gravity.CENTER_VERTICAL or Gravity.END
                actionsLp.marginStart = 0
                actionsLp.marginEnd = dp(14)
                addButtonToRow(actions, chat, marginEndDp = 9)
                addButtonToRow(actions, voice, marginEndDp = 9)
                addButtonToRow(actions, close, marginEndDp = 0)
            }
        } else {
            orbLp.gravity = Gravity.CENTER_VERTICAL or Gravity.START
        }
        orb.layoutParams = orbLp
        actions.layoutParams = actionsLp
    }

    private fun orderedActionButtons(): List<View> {
        val actions = actionsRow ?: return emptyList()
        return (0 until actions.childCount).map { actions.getChildAt(it) }
    }

    private fun addButtonToRow(row: LinearLayout, view: View, marginEndDp: Int) {
        val size = dp(42)
        row.addView(
            view,
            LinearLayout.LayoutParams(size, size).apply {
                marginEnd = dp(marginEndDp)
            },
        )
    }

    private fun buildActionButton(
        iconRes: Int,
        contentDesc: String,
        bgColor: Int,
        strokeColor: Int,
        iconTint: Int,
        onClick: () -> Unit,
    ): View {
        val btn = ImageView(context).apply {
            setImageResource(iconRes)
            setColorFilter(iconTint)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            val pad = dp(10)
            setPadding(pad, pad, pad, pad)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(bgColor)
                setStroke(dp(1), strokeColor)
            }
            contentDescription = contentDesc
            isClickable = true
            isFocusable = true
        }
        btn.setOnTouchListener { v, ev ->
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    v.animate().scaleX(0.88f).scaleY(0.88f).setDuration(80L).start()
                }
                MotionEvent.ACTION_UP -> {
                    v.animate().scaleX(1f).scaleY(1f).setDuration(120L).start()
                    v.performClick()
                }
                MotionEvent.ACTION_CANCEL -> {
                    v.animate().scaleX(1f).scaleY(1f).setDuration(120L).start()
                }
            }
            true
        }
        btn.setOnClickListener { onClick() }
        return btn
    }

    // -----------------------------------------------------------------------------------------
    // Arraste, mola nas bordas e alvo magnético de fechamento
    // -----------------------------------------------------------------------------------------

    private fun setupOrbTouch(orb: OrbAvatarView) {
        var downRawX = 0f
        var downRawY = 0f
        var startX = 0
        var startY = 0
        var dragging = false
        var capturedByDismiss = false
        var velocityTracker: VelocityTracker? = null

        orb.setOnTouchListener { v, event ->
            val lp = params ?: return@setOnTouchListener false
            val root = rootView ?: return@setOnTouchListener false

            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    snapAnimator?.cancel()
                    cancelTimers()
                    applyIdleTuck(false)
                    downRawX = event.rawX
                    downRawY = event.rawY
                    startX = lp.x
                    startY = lp.y
                    dragging = false
                    capturedByDismiss = false
                    velocityTracker?.recycle()
                    velocityTracker = VelocityTracker.obtain().also { it.addMovement(event) }
                    v.animate().scaleX(0.92f).scaleY(0.92f).setDuration(80L).start()
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    velocityTracker?.addMovement(event)
                    val dx = event.rawX - downRawX
                    val dy = event.rawY - downRawY

                    if (!dragging && (abs(dx) > touchSlop || abs(dy) > touchSlop)) {
                        if (expanded) {
                            collapse(immediate = true)
                            startX = lp.x
                            startY = lp.y
                            downRawX = event.rawX
                            downRawY = event.rawY
                        }
                        dragging = true
                        v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                        v.animate().scaleX(1.08f).scaleY(1.08f).setDuration(100L).start()
                        showDismissZone()
                    }

                    if (dragging) {
                        val (sw, sh, topInset, _) = screenMetrics()
                        var nextX = (startX + (event.rawX - downRawX).toInt())
                            .coerceIn(-dp(6), (sw - orbWindowSize + dp(6)).coerceAtLeast(0))
                        var nextY = (startY + (event.rawY - downRawY).toInt())
                            .coerceIn(topInset, (sh - orbWindowSize).coerceAtLeast(topInset))

                        val (targetCx, targetCy) = dismissTargetCenter()
                        val orbCx = nextX + orbWindowSize / 2f
                        val orbCy = nextY + orbWindowSize / 2f
                        val dist = hypot((orbCx - targetCx).toDouble(), (orbCy - targetCy).toDouble()).toFloat()
                        val inside = dist < magnetRadiusPx

                        if (inside) {
                            // Atração magnética suave para o centro do X.
                            val pull = 0.42f
                            nextX = (nextX + (targetCx - orbCx) * pull).toInt()
                            nextY = (nextY + (targetCy - orbCy) * pull).toInt()
                            if (!capturedByDismiss) {
                                capturedByDismiss = true
                                v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                v.animate().scaleX(0.86f).scaleY(0.86f).setDuration(110L).start()
                                dismissView?.setCaptured(true)
                            }
                        } else if (capturedByDismiss) {
                            capturedByDismiss = false
                            v.animate().scaleX(1.08f).scaleY(1.08f).setDuration(110L).start()
                            dismissView?.setCaptured(false)
                        }

                        lp.x = nextX
                        lp.y = nextY
                        runCatching { windowManager.updateViewLayout(root, lp) }
                    }
                    true
                }

                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    velocityTracker?.addMovement(event)
                    velocityTracker?.computeCurrentVelocity(1000)
                    val vx = velocityTracker?.xVelocity ?: 0f
                    velocityTracker?.recycle()
                    velocityTracker = null

                    if (dragging) {
                        val shouldDismiss = capturedByDismiss && event.actionMasked == MotionEvent.ACTION_UP
                        hideDismissZone(immediate = false)
                        if (shouldDismiss) {
                            v.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                            v.animate()
                                .scaleX(0.15f)
                                .scaleY(0.15f)
                                .alpha(0f)
                                .setDuration(150L)
                                .setInterpolator(AccelerateInterpolator())
                                .withEndAction { onCloseRobo() }
                                .start()
                        } else {
                            v.animate().scaleX(1f).scaleY(1f).setDuration(140L).start()
                            snapToEdge(vx)
                        }
                    } else {
                        v.animate().scaleX(1f).scaleY(1f).setDuration(120L).start()
                        if (event.actionMasked == MotionEvent.ACTION_UP) {
                            v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                            if (expanded) collapse() else expand()
                        } else {
                            scheduleIdleTuck()
                        }
                    }
                    dragging = false
                    capturedByDismiss = false
                    true
                }

                else -> false
            }
        }
    }

    private fun snapToEdge(vx: Float) {
        val root = rootView ?: return
        val lp = params ?: return
        val (sw, sh, topInset, bottomInset) = screenMetrics()

        val orbCenterX = lp.x + orbWindowSize / 2
        dockedRight = when {
            vx > 700f -> true
            vx < -700f -> false
            else -> orbCenterX >= sw / 2
        }

        val targetX = if (dockedRight) sw - orbWindowSize - edgeMargin else edgeMargin
        val minY = topInset + dp(12)
        val maxY = (sh - bottomInset - orbWindowSize - dp(16)).coerceAtLeast(minY)
        val targetY = lp.y.coerceIn(minY, maxY)

        val fromX = lp.x
        val fromY = lp.y

        snapAnimator?.cancel()
        snapAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 320L
            interpolator = OvershootInterpolator(0.85f)
            addUpdateListener { anim ->
                if (!attached || destroyed) return@addUpdateListener
                val f = anim.animatedValue as Float
                lp.x = (fromX + (targetX - fromX) * f).toInt()
                lp.y = (fromY + (targetY - fromY) * f).toInt()
                runCatching { windowManager.updateViewLayout(root, lp) }
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    if (!attached || destroyed) return
                    RoboPrefs.setBubblePosition(context, targetX, targetY)
                    scheduleIdleTuck()
                }
            })
            start()
        }
    }

    // -----------------------------------------------------------------------------------------
    // Alvo magnético inferior ("Solte para encerrar")
    // -----------------------------------------------------------------------------------------

    private fun showDismissZone() {
        if (dismissShowing || destroyed) return
        val (sw, sh, _, bottomInset) = screenMetrics()
        val width = dp(180)
        val height = dp(104)
        val view = DismissZoneView(context)
        val lp = WindowManager.LayoutParams(
            width,
            height,
            windowType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (sw - width) / 2
            y = (sh - bottomInset - height - dp(14)).coerceAtLeast(0)
        }
        try {
            windowManager.addView(view, lp)
            dismissView = view
            dismissParams = lp
            dismissShowing = true
            view.alpha = 0f
            view.translationY = dp(44).toFloat()
            view.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(220L)
                .setInterpolator(OvershootInterpolator(0.9f))
                .start()
        } catch (t: Throwable) {
            Log.w(TAG, "showDismissZone failed", t)
        }
    }

    private fun hideDismissZone(immediate: Boolean) {
        val view = dismissView ?: return
        dismissShowing = false
        if (immediate) {
            view.animate().cancel()
            runCatching { windowManager.removeView(view) }
            dismissView = null
            dismissParams = null
            return
        }
        view.animate().cancel()
        view.animate()
            .alpha(0f)
            .translationY(dp(36).toFloat())
            .setDuration(160L)
            .setInterpolator(AccelerateInterpolator())
            .withEndAction {
                runCatching { windowManager.removeView(view) }
                if (dismissView === view) {
                    dismissView = null
                    dismissParams = null
                }
            }
            .start()
    }

    private fun dismissTargetCenter(): Pair<Float, Float> {
        val lp = dismissParams
        if (lp != null) {
            return (lp.x + lp.width / 2f) to (lp.y + dp(34).toFloat())
        }
        val (sw, sh, _, bottomInset) = screenMetrics()
        return (sw / 2f) to (sh - bottomInset - dp(84).toFloat())
    }

    // -----------------------------------------------------------------------------------------
    // Recolhimento suave por inatividade
    // -----------------------------------------------------------------------------------------

    private fun scheduleIdleTuck() {
        handler.removeCallbacks(idleTuckRunnable)
        if (!expanded && !panelHidden && attached) {
            handler.postDelayed(idleTuckRunnable, IDLE_TUCK_MS)
        }
    }

    private fun applyIdleTuck(tucked: Boolean) {
        val orb = orbView ?: return
        if (tucked && (expanded || panelHidden)) return
        val targetTx = if (tucked) (if (dockedRight) tuckOffsetPx else -tuckOffsetPx) else 0f
        val targetAlpha = if (tucked) 0.78f else 1f
        orb.animate().cancel()
        orb.animate()
            .translationX(targetTx)
            .alpha(targetAlpha)
            .setDuration(if (tucked) 320L else 120L)
            .setInterpolator(DecelerateInterpolator())
            .start()
    }

    private fun cancelTimers() {
        handler.removeCallbacks(idleTuckRunnable)
        handler.removeCallbacks(autoCollapseRunnable)
    }

    private fun cleanupViews() {
        rootView?.let { runCatching { windowManager.removeView(it) } }
        rootView = null
        pillBackground = null
        actionsRow = null
        orbView = null
        btnChat = null
        btnVoice = null
        btnClose = null
        params = null
        attached = false
        expanded = false
    }

    private fun baseFlags(watchOutside: Boolean): Int {
        var flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED
        if (watchOutside) {
            flags = flags or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
        }
        return flags
    }

    private data class ScreenMetrics(val width: Int, val height: Int, val topInset: Int, val bottomInset: Int)

    private fun screenMetrics(): ScreenMetrics {
        return if (Build.VERSION.SDK_INT >= 30) {
            val metrics = windowManager.currentWindowMetrics
            val bounds = metrics.bounds
            val insets = metrics.windowInsets.getInsetsIgnoringVisibility(WindowInsets.Type.systemBars())
            ScreenMetrics(bounds.width(), bounds.height(), insets.top, insets.bottom)
        } else {
            val dm = context.resources.displayMetrics
            ScreenMetrics(dm.widthPixels, dm.heightPixels, dp(28), dp(48))
        }
    }

    private fun dp(value: Int): Int = (value * density).toInt()

    // -----------------------------------------------------------------------------------------
    // Fundo de vidro escuro com borda gradiente luminosa (sem sombra de elevation sobre botões)
    // -----------------------------------------------------------------------------------------

    private class CapsuleGlassView(context: Context) : View(context) {
        private val density = context.resources.displayMetrics.density
        private val rect = RectF()
        private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F511111B")
            style = Paint.Style.FILL
        }
        private val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }
        private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.25f * density
        }

        override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
            super.onSizeChanged(w, h, oldw, oldh)
            val inset = strokePaint.strokeWidth / 2f
            rect.set(inset, inset, w - inset, h - inset)
            strokePaint.shader = LinearGradient(
                0f,
                0f,
                w.toFloat(),
                h.toFloat(),
                intArrayOf(
                    Color.parseColor("#88A78BFA"),
                    Color.parseColor("#5538BDF8"),
                    Color.parseColor("#664ADE80"),
                    Color.parseColor("#88C084FC"),
                ),
                floatArrayOf(0f, 0.35f, 0.68f, 1f),
                Shader.TileMode.CLAMP,
            )
            sheenPaint.shader = LinearGradient(
                0f,
                0f,
                0f,
                h.toFloat(),
                Color.parseColor("#1CFFFFFF"),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP,
            )
        }

        override fun onDraw(canvas: Canvas) {
            val r = height / 2f
            canvas.drawRoundRect(rect, r, r, fillPaint)
            canvas.drawRoundRect(rect, r, r, sheenPaint)
            canvas.drawRoundRect(rect, r, r, strokePaint)
        }
    }

    // -----------------------------------------------------------------------------------------
    // View customizada do Orbe vivo (anel iridescente girando + halo pulsante + avatar)
    // -----------------------------------------------------------------------------------------

    private class OrbAvatarView(context: Context) : View(context) {
        private val density = context.resources.displayMetrics.density
        private val coreRadius = 26f * density
        private val ringStroke = 2.4f * density

        private var ringAngle = 0f
        private var breathPhase = 0f
        private var sharing = false

        private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F0F14")
            style = Paint.Style.FILL
        }
        private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = ringStroke
        }
        private val rimHighlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f * density
            color = Color.parseColor("#26FFFFFF")
        }
        private val avatarPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        private val badgeCutoutPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F0F14")
            style = Paint.Style.FILL
        }
        private val badgeDotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4ADE80")
            style = Paint.Style.FILL
        }

        private val ringMatrix = Matrix()
        private val glowMatrix = Matrix()
        private var ringShader: SweepGradient? = null
        private var glowShader: RadialGradient? = null
        private var avatarShader: BitmapShader? = null
        private var avatarBitmap: Bitmap? = null
        private val maxHaloRadius = coreRadius + 8f * density

        private val loopAnimator = ValueAnimator.ofFloat(0f, 360f).apply {
            duration = 3_600L
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener { anim ->
                ringAngle = anim.animatedValue as Float
                breathPhase = (sin(Math.toRadians((ringAngle * 2f).toDouble())).toFloat() + 1f) * 0.5f
                invalidate()
            }
        }

        init {
            val raw = BitmapFactory.decodeResource(context.resources, R.drawable.muvo_bot)
            if (raw != null) {
                val target = (coreRadius * 2f).toInt().coerceAtLeast(1)
                val side = min(raw.width, raw.height)
                val cropped = Bitmap.createBitmap(raw, (raw.width - side) / 2, (raw.height - side) / 2, side, side)
                avatarBitmap = Bitmap.createScaledBitmap(cropped, target, target, true)
                if (cropped !== raw) cropped.recycle()
                raw.recycle()
                avatarShader = BitmapShader(avatarBitmap!!, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
                avatarPaint.shader = avatarShader
            }
        }

        fun setSharing(active: Boolean) {
            sharing = active
            invalidate()
        }

        fun setLive(active: Boolean) {
            loopAnimator.duration = if (active) 1_400L else 3_600L
            if (loopAnimator.isRunning) {
                loopAnimator.cancel()
                loopAnimator.start()
            }
        }

        override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
            super.onSizeChanged(w, h, oldw, oldh)
            val cx = w / 2f
            val cy = h / 2f
            ringShader = SweepGradient(
                cx,
                cy,
                intArrayOf(
                    Color.parseColor("#A78BFA"),
                    Color.parseColor("#38BDF8"),
                    Color.parseColor("#4ADE80"),
                    Color.parseColor("#C084FC"),
                    Color.parseColor("#A78BFA"),
                ),
                floatArrayOf(0f, 0.28f, 0.52f, 0.78f, 1f),
            )
            ringPaint.shader = ringShader

            glowShader = RadialGradient(
                cx,
                cy,
                maxHaloRadius,
                intArrayOf(
                    Color.argb(180, 167, 139, 250),
                    Color.argb(80, 56, 189, 248),
                    Color.TRANSPARENT,
                ),
                floatArrayOf(0.55f, 0.80f, 1f),
                Shader.TileMode.CLAMP,
            )
            glowPaint.shader = glowShader

            avatarBitmap?.let { bmp ->
                val avatarR = coreRadius - 3.4f * density
                val scale = (avatarR * 2f) / bmp.width.toFloat()
                val m = Matrix().apply {
                    setScale(scale, scale)
                    postTranslate(cx - avatarR, cy - avatarR)
                }
                avatarShader?.setLocalMatrix(m)
            }
        }

        override fun onAttachedToWindow() {
            super.onAttachedToWindow()
            if (visibility == VISIBLE && !loopAnimator.isRunning) loopAnimator.start()
        }

        override fun onDetachedFromWindow() {
            loopAnimator.cancel()
            super.onDetachedFromWindow()
        }

        override fun onVisibilityChanged(changedView: View, visibility: Int) {
            super.onVisibilityChanged(changedView, visibility)
            if (visibility == VISIBLE && isAttachedToWindow) {
                if (!loopAnimator.isRunning) loopAnimator.start()
            } else {
                loopAnimator.cancel()
            }
        }

        override fun onDraw(canvas: Canvas) {
            val cx = width / 2f
            val cy = height / 2f

            // Halo externo respirando suavemente (zero alocações por frame).
            val haloRadius = coreRadius + (5.5f + 2.5f * breathPhase) * density
            val haloScale = haloRadius / maxHaloRadius
            glowMatrix.setScale(haloScale, haloScale, cx, cy)
            glowShader?.setLocalMatrix(glowMatrix)
            glowPaint.alpha = (115 + (80 * breathPhase).toInt()).coerceIn(0, 255)
            canvas.drawCircle(cx, cy, haloRadius, glowPaint)

            // Núcleo escuro.
            canvas.drawCircle(cx, cy, coreRadius, bgPaint)

            // Avatar circular do Muvo.
            val avatarR = coreRadius - 3.4f * density
            if (avatarShader != null) {
                canvas.drawCircle(cx, cy, avatarR, avatarPaint)
            }

            // Brilho interno sutil na borda do avatar.
            canvas.drawCircle(cx, cy, avatarR, rimHighlightPaint)

            // Anel iridescente giratório.
            ringMatrix.setRotate(ringAngle, cx, cy)
            ringShader?.setLocalMatrix(ringMatrix)
            canvas.drawCircle(cx, cy, coreRadius - ringStroke / 2f, ringPaint)

            // Ponto verde pulsante de tela compartilhada.
            if (sharing) {
                val dotX = cx + coreRadius * 0.68f
                val dotY = cy + coreRadius * 0.68f
                canvas.drawCircle(dotX, dotY, 5.4f * density, badgeCutoutPaint)
                val dotR = (3.3f + 0.55f * breathPhase) * density
                canvas.drawCircle(dotX, dotY, dotR, badgeDotPaint)
            }
        }
    }

    // -----------------------------------------------------------------------------------------
    // View do alvo magnético de fechamento na base da tela
    // -----------------------------------------------------------------------------------------

    private class DismissZoneView(context: Context) : LinearLayout(context) {
        private val density = context.resources.displayMetrics.density
        private val circleBg = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.parseColor("#D914141B"))
            setStroke((1.5f * density).toInt(), Color.parseColor("#55FFFFFF"))
        }
        private val circle: ImageView
        private val label: TextView

        init {
            orientation = VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            clipChildren = false
            clipToPadding = false
            val pad = (6 * density).toInt()
            setPadding(pad, pad, pad, pad)

            val circleSize = (56 * density).toInt()
            circle = ImageView(context).apply {
                setImageResource(R.drawable.ic_pip_close)
                setColorFilter(Color.WHITE)
                scaleType = ImageView.ScaleType.CENTER_INSIDE
                val iconPad = (16 * density).toInt()
                setPadding(iconPad, iconPad, iconPad, iconPad)
                background = circleBg
                elevation = 8f * density
            }
            addView(circle, LayoutParams(circleSize, circleSize))

            label = TextView(context).apply {
                text = "Arraste para encerrar"
                setTextColor(Color.parseColor("#E6FFFFFF"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                setShadowLayer(4f * density, 0f, 1f * density, Color.parseColor("#B3000000"))
            }
            addView(
                label,
                LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
                    topMargin = (8 * density).toInt()
                },
            )
        }

        fun setCaptured(captured: Boolean) {
            if (captured) {
                circleBg.setColor(Color.parseColor("#E6DC2626"))
                circleBg.setStroke((2f * density).toInt(), Color.parseColor("#FFFCA5A5"))
                label.text = "Solte para encerrar"
                circle.animate()
                    .scaleX(1.18f)
                    .scaleY(1.18f)
                    .setDuration(130L)
                    .setInterpolator(OvershootInterpolator(1.2f))
                    .start()
            } else {
                circleBg.setColor(Color.parseColor("#D914141B"))
                circleBg.setStroke((1.5f * density).toInt(), Color.parseColor("#55FFFFFF"))
                label.text = "Arraste para encerrar"
                circle.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(130L)
                    .start()
            }
        }
    }

    companion object {
        private const val TAG = "RoboFloatingOrb"
        private const val IDLE_TUCK_MS = 3_500L
        private const val AUTO_COLLAPSE_MS = 5_000L
    }
}
