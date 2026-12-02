package com.muvo.app.robo

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.util.Log
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent

/**
 * Host mínimo de TYPE_ACCESSIBILITY_OVERLAY para manter o orbe flutuante do Muvo visível
 * inclusive sobre apps de banco (Nubank, Itaú, Inter etc.) que aplicam HIDE_NON_SYSTEM_OVERLAY_WINDOWS.
 *
 * Não lê árvore de acessibilidade nem eventos (canRetrieveWindowContent="false").
 */
class RoboAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        Log.i(TAG, "connected — TYPE_ACCESSIBILITY_OVERLAY ready")
        onConnectionChanged?.invoke(true)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        if (instance === this) instance = null
        Log.i(TAG, "unbound")
        onConnectionChanged?.invoke(false)
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        onConnectionChanged?.invoke(false)
        super.onDestroy()
    }

    fun overlayWindowManager(): WindowManager =
        getSystemService(WINDOW_SERVICE) as WindowManager

    companion object {
        private const val TAG = "RoboA11y"

        @Volatile
        var instance: RoboAccessibilityService? = null
            private set

        @Volatile
        var onConnectionChanged: ((connected: Boolean) -> Unit)? = null
    }
}
