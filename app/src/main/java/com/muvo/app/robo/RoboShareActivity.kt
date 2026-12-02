package com.muvo.app.robo

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle

/**
 * Igual ao Gemini: pede compartilhamento de tela com o diálogo do sistema.
 * Só depois do "Permitir" sobe o serviço da bolha com visão.
 */
class RoboShareActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val mgr = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        // Android 14+ deixa escolher "Um único app" — o Muvo precisa da tela inteira para ver o banco.
        val captureIntent = if (android.os.Build.VERSION.SDK_INT >= 34) {
            mgr.createScreenCaptureIntent(android.media.projection.MediaProjectionConfig.createConfigForDefaultDisplay())
        } else {
            mgr.createScreenCaptureIntent()
        }
        @Suppress("DEPRECATION")
        startActivityForResult(captureIntent, REQ)
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ) {
            if (resultCode == RESULT_OK && data != null) {
                RoboProjectionHolder.store(resultCode, data)
                RoboOverlayService.start(this)
                if (RoboPermissions.supportsPip(this)) {
                    startActivity(RoboPipActivity.intent(this))
                }
            } else {
                RoboProjectionHolder.clear()
                RoboPrefs.setActive(this, false)
            }
        }
        finish()
    }

    companion object {
        private const val REQ = 5501

        fun intent(context: Context): Intent =
            Intent(context, RoboShareActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}
