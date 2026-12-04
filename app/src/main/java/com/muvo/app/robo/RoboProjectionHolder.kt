package com.muvo.app.robo

import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager

/** Consentimento explícito de compartilhar tela (fluxo tipo Gemini). */
object RoboProjectionHolder {
    @Volatile private var resultCode: Int = 0
    @Volatile private var data: Intent? = null
    @Volatile var projection: MediaProjection? = null
        private set

    fun store(resultCode: Int, data: Intent) {
        this.resultCode = resultCode
        this.data = Intent(data)
        projection = null
    }

    fun clear() {
        runCatching { projection?.stop() }
        projection = null
        data = null
        resultCode = 0
    }

    fun hasConsent(): Boolean = data != null

    fun obtain(context: Context): MediaProjection? {
        projection?.let { return it }
        val intent = data ?: return null
        val mgr = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        projection = mgr.getMediaProjection(resultCode, intent)
        return projection
    }
}
