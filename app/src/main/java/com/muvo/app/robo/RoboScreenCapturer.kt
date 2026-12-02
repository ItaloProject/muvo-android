package com.muvo.app.robo

import android.content.Context
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.Image
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.os.Handler
import android.os.HandlerThread
import android.os.SystemClock
import android.util.DisplayMetrics
import android.view.WindowManager
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Mantém o último quadro da tela compartilhada (MediaProjection).
 *
 * O VirtualDisplay só emite quadro quando a tela muda. Se o usuário parar numa tela estática, um
 * `acquireLatestImage` posterior volta vazio. Por isso o quadro é guardado a cada chegada, e a leitura
 * pede ao cache, nunca ao ImageReader.
 */
class RoboScreenCapturer(
    private val context: Context,
    private val projection: MediaProjection,
) {
    private class Frame(val bitmap: Bitmap, val at: Long)

    private val thread = HandlerThread("muvo-share-capture").also { it.start() }
    private val handler = Handler(thread.looper)
    private var reader: ImageReader? = null
    private var display: VirtualDisplay? = null
    private var width = 0
    private var height = 0

    private val lock = Any()
    private var scratch: Bitmap? = null
    private var scratchAt = 0L
    private val ring = ArrayDeque<Frame>()
    private var lastRingAt = 0L
    private var loggedFirstFrame = false

    var onStopped: (() -> Unit)? = null

    private val callback = object : MediaProjection.Callback() {
        override fun onStop() {
            handler.post {
                runCatching { display?.release() }
                runCatching { reader?.close() }
                display = null
                reader = null
                onStopped?.invoke()
            }
        }
    }

    fun start() {
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        (context.getSystemService(Context.WINDOW_SERVICE) as WindowManager)
            .defaultDisplay.getRealMetrics(metrics)
        // Resolução alta o bastante para o OCR ler números pequenos de app de banco.
        val maxSide = 1280
        val scale = maxSide / max(metrics.widthPixels, metrics.heightPixels).toFloat()
        width = (metrics.widthPixels * scale).roundToInt().coerceAtLeast(360)
        height = (metrics.heightPixels * scale).roundToInt().coerceAtLeast(640)

        // Obrigatório no Android 14+ antes de createVirtualDisplay.
        projection.registerCallback(callback, handler)

        val imageReader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 3)
        imageReader.setOnImageAvailableListener({ r -> onImage(r) }, handler)
        reader = imageReader
        display = projection.createVirtualDisplay(
            "muvo-share",
            width,
            height,
            metrics.densityDpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            imageReader.surface,
            null,
            handler,
        )
    }

    private fun onImage(r: ImageReader) {
        val image = runCatching { r.acquireLatestImage() }.getOrNull() ?: return
        try {
            // Com o painel aberto os quadros seriam do próprio painel: descarta para o fluxo seguir.
            if (RoboCaptureBridge.panelVisible) return
            runCatching { store(image) }
        } finally {
            image.close()
        }
    }

    private fun store(image: Image) {
        val plane = image.planes[0]
        val pixelStride = plane.pixelStride
        val padded = plane.rowStride / pixelStride
        synchronized(lock) {
            var bmp = scratch
            if (bmp == null || bmp.width != padded || bmp.height != height) {
                bmp?.recycle()
                bmp = Bitmap.createBitmap(padded, height, Bitmap.Config.ARGB_8888)
                scratch = bmp
            }
            plane.buffer.rewind()
            bmp.copyPixelsFromBuffer(plane.buffer)
            val now = SystemClock.elapsedRealtime()
            scratchAt = now
            if (!loggedFirstFrame) {
                loggedFirstFrame = true
                android.util.Log.i("RoboCapturer", "first frame captured ${width}x${height}")
            }
            // Histórico curto: permite voltar a um quadro anterior à abertura do painel.
            if (now - lastRingAt >= RING_STEP_MS) {
                lastRingAt = now
                ring.addLast(Frame(Bitmap.createBitmap(bmp, 0, 0, width, height), now))
                while (ring.size > RING_SIZE) ring.removeFirst().bitmap.recycle()
            }
        }
    }

    /** Quadro mais recente com no máximo `limit` (relógio elapsedRealtime). Devolve uma cópia. */
    fun frameBefore(limit: Long): Bitmap? = synchronized(lock) {
        val current = scratch
        if (current != null && scratchAt in 1..limit) {
            return Bitmap.createBitmap(current, 0, 0, width, height)
        }
        val pick = ring.lastOrNull { it.at <= limit } ?: ring.lastOrNull()
        if (pick != null) return pick.bitmap.copy(Bitmap.Config.ARGB_8888, false)
        if (current != null && scratchAt > 0L) {
            return Bitmap.createBitmap(current, 0, 0, width, height)
        }
        null
    }

    fun release() {
        onStopped = null
        runCatching { display?.release() }
        runCatching { reader?.setOnImageAvailableListener(null, null) }
        runCatching { reader?.close() }
        runCatching { projection.unregisterCallback(callback) }
        display = null
        reader = null
        synchronized(lock) {
            scratch?.recycle()
            scratch = null
            ring.forEach { it.bitmap.recycle() }
            ring.clear()
        }
        thread.quitSafely()
    }

    private companion object {
        const val RING_STEP_MS = 150L
        const val RING_SIZE = 5
    }
}
