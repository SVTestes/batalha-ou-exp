package com.batalhaouexp.app.ocr

import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import com.batalhaouexp.app.overlay.OverlayService

/** Tela invisível que só pede ao Android a permissão de capturar a tela e devolve para a bolinha. */
class CapturaActivity : ComponentActivity() {
    private val pedir = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        val i = Intent(this, OverlayService::class.java).setAction(OverlayService.ACAO_PROJECAO)
        val dados = r.data
        if (r.resultCode == RESULT_OK && dados != null) {
            i.putExtra(OverlayService.EXTRA_CODIGO, r.resultCode).putExtra(OverlayService.EXTRA_DADOS, dados)
        }
        startService(i)
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            val mpm = getSystemService(MediaProjectionManager::class.java)
            pedir.launch(mpm.createScreenCaptureIntent())
        }
    }
}
