package com.batalhaouexp.app.ocr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.Image
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.util.DisplayMetrics
import android.view.WindowManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.min

/**
 * Espelha a tela num ImageReader enquanto a permissão de captura estiver ativa
 * (o Android pede consentimento uma vez por vez que a bolinha é ligada).
 * Os quadros são descartados, exceto quando [capturar] pede um.
 */
class CapturaDeTela(context: Context, private val projecao: MediaProjection, onParou: () -> Unit) {
    private val thread = HandlerThread("captura-tela").apply { start() }
    private val handler = Handler(thread.looper)
    private val leitor: ImageReader
    private val display: VirtualDisplay?

    @Volatile var ativa = true
        private set
    @Volatile private var esperando = false
    @Volatile private var candidato: Bitmap? = null
    @Volatile private var ultimaConversao = 0L

    init {
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val (larguraReal, alturaReal) = if (Build.VERSION.SDK_INT >= 30) {
            wm.currentWindowMetrics.bounds.let { it.width() to it.height() }
        } else {
            val m = DisplayMetrics()
            @Suppress("DEPRECATION")
            wm.defaultDisplay.getRealMetrics(m)
            m.widthPixels to m.heightPixels
        }
        // Até 1080 de largura basta para ler o nome e economiza memória.
        val escala = min(1f, 1080f / larguraReal)
        val largura = (larguraReal * escala).toInt()
        val altura = (alturaReal * escala).toInt()
        val dpi = (context.resources.displayMetrics.densityDpi * escala).toInt()

        leitor = ImageReader.newInstance(largura, altura, PixelFormat.RGBA_8888, 2)
        leitor.setOnImageAvailableListener({ r ->
            val img = try { r.acquireLatestImage() } catch (e: Exception) { null } ?: return@setOnImageAvailableListener
            try {
                val agora = System.currentTimeMillis()
                if (esperando && agora - ultimaConversao > 60) {
                    candidato = paraBitmap(img)
                    ultimaConversao = agora
                }
            } catch (e: Exception) {
                // quadro inválido: ignora
            } finally {
                img.close()
            }
        }, handler)

        // No Android 14+ o callback precisa ser registrado antes de criar o display.
        projecao.registerCallback(object : MediaProjection.Callback() {
            override fun onStop() {
                ativa = false
                liberar()
                onParou()
            }
        }, handler)

        display = try {
            projecao.createVirtualDisplay(
                "batalha-ou-exp", largura, altura, dpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, leitor.surface, null, handler,
            )
        } catch (e: Exception) {
            ativa = false
            null
        }
    }

    /** Tira uma foto da tela. Esconda a bolinha e o painel antes de chamar. */
    suspend fun capturar(): Bitmap? {
        if (!ativa) return null
        candidato = null
        ultimaConversao = 0L
        esperando = true
        try {
            delay(350) // tempo para a bolinha/painel sumirem da tela
            return candidato ?: withTimeoutOrNull(1500) {
                while (candidato == null) delay(50)
                candidato
            }
        } finally {
            esperando = false
            candidato = null
        }
    }

    fun parar() {
        runCatching { projecao.stop() }
        liberar()
    }

    private fun liberar() {
        runCatching { display?.release() }
        runCatching { leitor.close() }
        thread.quitSafely()
    }

    private fun paraBitmap(img: Image): Bitmap {
        val plano = img.planes[0]
        val passoPixel = plano.pixelStride
        val sobra = plano.rowStride - passoPixel * img.width
        val bmp = Bitmap.createBitmap(img.width + sobra / passoPixel, img.height, Bitmap.Config.ARGB_8888)
        bmp.copyPixelsFromBuffer(plano.buffer)
        return if (sobra == 0) bmp else Bitmap.createBitmap(bmp, 0, 0, img.width, img.height)
    }
}
