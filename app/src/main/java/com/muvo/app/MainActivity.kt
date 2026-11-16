package com.muvo.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.muvo.app.plataforma.PlataformaAndroid

/** O app Android é só esta casca: o resto (telas, rede, cálculos) vive no módulo `shared`. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        PlataformaAndroid.iniciar(applicationContext)
        PlataformaAndroid.configurarGoogle(BuildConfig.GOOGLE_WEB_CLIENT_ID)
        PlataformaAndroid.definirAtividade(this)
        setContent { MuvoRoot() }
    }

    override fun onDestroy() {
        PlataformaAndroid.definirAtividade(null)
        super.onDestroy()
    }
}
