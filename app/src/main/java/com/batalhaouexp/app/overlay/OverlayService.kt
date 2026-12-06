package com.batalhaouexp.app.overlay

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.projection.MediaProjectionManager
import android.graphics.PixelFormat
import android.os.Build
import android.provider.Settings
import android.util.DisplayMetrics
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.TextToolbar
import androidx.compose.ui.platform.TextToolbarStatus
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.IntentCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.batalhaouexp.app.R
import com.batalhaouexp.app.app
import com.batalhaouexp.app.ocr.CapturaActivity
import com.batalhaouexp.app.ocr.CapturaDeTela
import com.batalhaouexp.app.ocr.LocalizadorDeNomes
import com.batalhaouexp.app.ocr.Ocr
import com.batalhaouexp.app.ui.PainelEstado
import com.batalhaouexp.app.ui.PainelFlutuante
import com.batalhaouexp.app.ui.Tema
import kotlinx.coroutines.launch
import kotlin.math.hypot
import kotlin.math.max

/**
 * Serviço em primeiro plano com a bolinha flutuante (TYPE_APPLICATION_OVERLAY).
 *
 * - Bolinha: janela pequena NÃO focável, para não bloquear toques no jogo.
 * - Painel: janela focável (sem FLAG_NOT_FOCUSABLE) só enquanto aberto, para o
 *   teclado aparecer. Ao fechar a janela é removida e o jogo volta a receber tudo.
 */
class OverlayService : LifecycleService(), SavedStateRegistryOwner {
    private val controladorEstado = SavedStateRegistryController.create(this)
    override val savedStateRegistry: SavedStateRegistry get() = controladorEstado.savedStateRegistry

    private lateinit var wm: WindowManager
    private var bolinha: BolinhaView? = null
    private lateinit var pBolinha: WindowManager.LayoutParams
    private var lixeira: LixeiraView? = null
    private var painel: View? = null
    private var animacao: ValueAnimator? = null
    private val estado = PainelEstado()
    /** Hora em que o painel fechou por toque fora (evita reabrir no mesmo toque na bolinha). */
    private var fechouPorToqueFora = 0L

    // Fase 2: ler a tela
    private var captura: CapturaDeTela? = null
    private var podeCapturar = false
    private var lendo = false

    override fun onCreate() {
        controladorEstado.performAttach()
        controladorEstado.performRestore(null)
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        estado.compacto = getSharedPreferences("painel", Context.MODE_PRIVATE).getBoolean("compacto", false)
        criarCanal()
        lifecycleScope.launch { app.atualizador.abriuTelaDoSistema.collect { fecharPainel() } }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        val dadosCaptura = if (intent?.action == ACAO_PROJECAO) {
            IntentCompat.getParcelableExtra(intent, EXTRA_DADOS, Intent::class.java)
        } else null
        if (dadosCaptura != null) podeCapturar = true
        // Sempre chamar startForeground primeiro (exigência do Android).
        // Com a permissão de captura, o serviço precisa também do tipo "mediaProjection".
        iniciarPrimeiroPlano()
        if (!Settings.canDrawOverlays(this) || intent?.action == ACAO_PARAR) {
            stopSelf()
            return START_NOT_STICKY
        }
        mostrarBolinha()
        when (intent?.action) {
            ACAO_ALTERNAR -> alternarPainel()
            ACAO_PROJECAO -> receberPermissaoDeCaptura(intent.getIntExtra(EXTRA_CODIGO, 0), dadosCaptura)
        }
        return START_STICKY
    }

    private fun iniciarPrimeiroPlano() {
        var tipo = 0
        if (Build.VERSION.SDK_INT >= 34) tipo = tipo or ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        if (podeCapturar && Build.VERSION.SDK_INT >= 29) tipo = tipo or ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
        ServiceCompat.startForeground(this, NOTIFICACAO_ID, notificacao(), tipo)
    }

    // ---------- Fase 2: ler a tela ----------

    /** Botão 📷 ou segurar a bolinha. */
    private fun lerTela() {
        if (lendo) return
        val c = captura
        if (c == null || !c.ativa) {
            // Pede a permissão do Android; depois volta em ACAO_PROJECAO e lê a tela.
            fecharPainel()
            runCatching {
                startActivity(Intent(this, CapturaActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            return
        }
        lendo = true
        fecharPainel()
        bolinha?.visibility = View.INVISIBLE
        lifecycleScope.launch {
            try {
                val foto = c.capturar()
                bolinha?.visibility = View.VISIBLE
                if (foto == null) {
                    estado.abrirCom("")
                    estado.aviso = "Não consegui capturar a tela. Tente de novo ou digite o nome."
                } else {
                    val achado = LocalizadorDeNomes.encontrar(Ocr.linhas(foto), app.repo.lista.value)
                    foto.recycle()
                    if (achado == null) {
                        estado.abrirCom("")
                        estado.aviso = "Não achei o nome na tela. Digite para buscar."
                    } else {
                        estado.abrirCom(achado.nome)
                        estado.aviso = if (achado.peloDoce) "Pelo doce: família de ${achado.nome} (o nome na tela parece apelido)." else null
                    }
                    // Achou: mostra o resultado sem abrir o teclado.
                    abrirPainel(focar = achado == null)
                    return@launch
                }
                abrirPainel()
            } finally {
                bolinha?.visibility = View.VISIBLE
                lendo = false
            }
        }
    }

    private fun receberPermissaoDeCaptura(codigo: Int, dados: Intent?) {
        if (dados == null) {
            estado.abrirCom("")
            estado.aviso = "Sem permissão para ler a tela. Digite o nome para buscar."
            abrirPainel()
            return
        }
        captura?.parar()
        captura = try {
            val mpm = getSystemService(MediaProjectionManager::class.java)
            val projecao = mpm.getMediaProjection(codigo, dados)
            projecao?.let {
                CapturaDeTela(this, it) {
                    lifecycleScope.launch {
                        captura = null
                        podeCapturar = false
                        runCatching { iniciarPrimeiroPlano() }
                    }
                }
            }
        } catch (e: Exception) {
            null
        }
        if (captura?.ativa == true) {
            lerTela()
        } else {
            estado.abrirCom("")
            estado.aviso = "Não consegui ligar a leitura da tela. Digite o nome para buscar."
            abrirPainel()
        }
    }

    override fun onDestroy() {
        animacao?.cancel()
        captura?.parar()
        captura = null
        fecharPainel()
        esconderLixeira()
        bolinha?.let { runCatching { wm.removeViewImmediate(it) } }
        bolinha = null
        super.onDestroy()
    }

    // ---------- Notificação ----------

    private fun criarCanal() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CANAL, "Bolinha flutuante", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Aviso fixo enquanto a bolinha está ligada"
                setShowBadge(false)
            }
        )
    }

    private fun intentServico(acao: String, codigo: Int) = PendingIntent.getService(
        this, codigo, Intent(this, OverlayService::class.java).setAction(acao),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun notificacao() = NotificationCompat.Builder(this, CANAL)
        .setSmallIcon(R.drawable.ic_notificacao)
        .setContentTitle("Batalha ou Exp")
        .setContentText("Bolinha ligada. Toque aqui para buscar.")
        .setOngoing(true)
        .setPriority(NotificationCompat.PRIORITY_LOW)
        .setContentIntent(intentServico(ACAO_ALTERNAR, 1))
        .addAction(0, "Fechar bolinha", intentServico(ACAO_PARAR, 2))
        .build()

    // ---------- Bolinha ----------

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun tamanhoTela(): Pair<Int, Int> =
        if (Build.VERSION.SDK_INT >= 30) {
            wm.currentWindowMetrics.bounds.let { it.width() to it.height() }
        } else {
            val m = DisplayMetrics()
            @Suppress("DEPRECATION")
            wm.defaultDisplay.getRealMetrics(m)
            m.widthPixels to m.heightPixels
        }

    private fun mostrarBolinha() {
        if (bolinha != null) return
        val tam = dp(56)
        val (w, h) = tamanhoTela()
        val prefs = getSharedPreferences("bolinha", Context.MODE_PRIVATE)
        pBolinha = WindowManager.LayoutParams(
            tam, tam,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = prefs.getInt("x", w - tam).coerceIn(0, max(0, w - tam))
            y = prefs.getInt("y", h / 3).coerceIn(0, max(0, h - tam))
        }
        val v = BolinhaView(this)
        v.setOnTouchListener(ArrastarBolinha())
        try {
            wm.addView(v, pBolinha)
            bolinha = v
        } catch (e: Exception) {
            stopSelf()
        }
    }

    private fun atualizarBolinha() {
        bolinha?.let { if (it.isAttachedToWindow) wm.updateViewLayout(it, pBolinha) }
    }

    private fun grudarNaBorda() {
        val b = bolinha ?: return
        val (w, h) = tamanhoTela()
        val tam = b.width.takeIf { it > 0 } ?: dp(56)
        val alvo = if (pBolinha.x + tam / 2 < w / 2) 0 else w - tam
        pBolinha.y = pBolinha.y.coerceIn(0, max(0, h - tam - dp(48)))
        animacao?.cancel()
        animacao = ValueAnimator.ofInt(pBolinha.x, alvo).apply {
            duration = 220
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                pBolinha.x = it.animatedValue as Int
                atualizarBolinha()
            }
            start()
        }
        getSharedPreferences("bolinha", Context.MODE_PRIVATE).edit()
            .putInt("x", alvo).putInt("y", pBolinha.y).apply()
    }

    private fun mostrarLixeira() {
        if (lixeira != null) return
        val tam = dp(68)
        val p = WindowManager.LayoutParams(
            tam, tam,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            y = dp(56)
        }
        val v = LixeiraView(this)
        runCatching { wm.addView(v, p); lixeira = v }
    }

    private fun esconderLixeira() {
        lixeira?.let { runCatching { wm.removeViewImmediate(it) } }
        lixeira = null
    }

    private fun pertoDaLixeira(): Boolean {
        val l = lixeira ?: return false
        val b = bolinha ?: return false
        if (!l.isAttachedToWindow) return false
        val a = IntArray(2).also { l.getLocationOnScreen(it) }
        val c = IntArray(2).also { b.getLocationOnScreen(it) }
        val dx = (a[0] + l.width / 2f) - (c[0] + b.width / 2f)
        val dy = (a[1] + l.height / 2f) - (c[1] + b.height / 2f)
        return hypot(dx, dy) < dp(80)
    }

    private inner class ArrastarBolinha : View.OnTouchListener {
        private var x0 = 0
        private var y0 = 0
        private var rx = 0f
        private var ry = 0f
        private var arrastando = false
        private var segurou = false
        private val folga = ViewConfiguration.get(this@OverlayService).scaledTouchSlop
        private val tempoSegurar = ViewConfiguration.getLongPressTimeout().toLong()
        private val aoSegurar = Runnable {
            segurou = true
            bolinha?.isPressed = false
            bolinha?.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
            lerTela()
        }

        @SuppressLint("ClickableViewAccessibility")
        override fun onTouch(v: View, e: MotionEvent): Boolean {
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    animacao?.cancel()
                    x0 = pBolinha.x; y0 = pBolinha.y
                    rx = e.rawX; ry = e.rawY
                    arrastando = false
                    segurou = false
                    v.isPressed = true
                    v.postDelayed(aoSegurar, tempoSegurar)
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = e.rawX - rx
                    val dy = e.rawY - ry
                    if (!arrastando && hypot(dx, dy) > folga) {
                        arrastando = true
                        v.removeCallbacks(aoSegurar)
                        v.isPressed = false
                        if (painel != null) fecharPainel()
                        mostrarLixeira()
                    }
                    if (arrastando) {
                        pBolinha.x = x0 + dx.toInt()
                        pBolinha.y = y0 + dy.toInt()
                        atualizarBolinha()
                        lixeira?.ativa = pertoDaLixeira()
                    }
                }
                MotionEvent.ACTION_UP -> {
                    v.isPressed = false
                    v.removeCallbacks(aoSegurar)
                    if (segurou) {
                        // já leu a tela ao segurar
                    } else if (!arrastando) {
                        if (System.currentTimeMillis() - fechouPorToqueFora > 400) alternarPainel()
                    } else {
                        val fechar = pertoDaLixeira()
                        esconderLixeira()
                        if (fechar) stopSelf() else grudarNaBorda()
                    }
                }
                MotionEvent.ACTION_CANCEL -> {
                    v.isPressed = false
                    v.removeCallbacks(aoSegurar)
                    if (arrastando) {
                        esconderLixeira()
                        grudarNaBorda()
                    }
                }
            }
            return true
        }
    }

    // ---------- Painel ----------

    private fun alternarPainel() {
        if (painel != null) fecharPainel() else abrirPainel()
    }

    private fun abrirPainel(focar: Boolean = true) {
        if (painel != null) return
        val raiz = RaizPainel(
            this,
            onVoltar = { if (!estado.voltar()) fecharPainel() },
            onToqueFora = {
                fechouPorToqueFora = System.currentTimeMillis()
                fecharPainel()
            },
        )
        raiz.setViewTreeLifecycleOwner(this)
        raiz.setViewTreeSavedStateRegistryOwner(this)
        val alturaMax = (tamanhoTela().second * 0.6f / resources.displayMetrics.density).dp
        val compose = ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent {
                // Sem barra de copiar/colar flutuante: ela não funciona bem fora de uma Activity.
                CompositionLocalProvider(LocalTextToolbar provides SemBarraDeTexto) {
                    Tema { PainelFlutuante(estado, alturaMax, ::fecharPainel, ::mudarModo, ::lerTela) }
                }
            }
        }
        raiz.addView(compose, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        val p = parametrosPainel(estado.compacto)
        try {
            wm.addView(raiz, p)
            painel = raiz
        } catch (e: Exception) {
            return
        }
        if (focar) estado.pedidoDeFoco++
        lifecycleScope.launch { app.repo.sincronizar() }
        lifecycleScope.launch { app.atualizador.verificar(forcar = false) }
    }

    /**
     * Normal: tela inteira, bloqueia o jogo (tocar no fundo escuro fecha).
     * Compacto: só a faixa do topo; toques fora vão para o jogo e fecham o painel.
     * Nos dois casos a janela é focável, para o teclado aparecer.
     */
    private fun parametrosPainel(compacto: Boolean) = WindowManager.LayoutParams(
        WindowManager.LayoutParams.MATCH_PARENT,
        if (compacto) WindowManager.LayoutParams.WRAP_CONTENT else WindowManager.LayoutParams.MATCH_PARENT,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        if (compacto) {
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
        } else 0,
        PixelFormat.TRANSLUCENT,
    ).apply {
        gravity = Gravity.TOP or Gravity.START
        softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE or
            WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE
    }

    private fun mudarModo(compacto: Boolean) {
        estado.compacto = compacto
        getSharedPreferences("painel", Context.MODE_PRIVATE).edit().putBoolean("compacto", compacto).apply()
        painel?.let { runCatching { wm.updateViewLayout(it, parametrosPainel(compacto)) } }
        estado.pedidoDeFoco++
    }

    private fun fecharPainel() {
        painel?.let { runCatching { wm.removeViewImmediate(it) } }
        painel = null
        if (estado.tela != com.batalhaouexp.app.ui.Tela.BUSCA) estado.voltar()
    }

    private object SemBarraDeTexto : TextToolbar {
        override val status: TextToolbarStatus get() = TextToolbarStatus.Hidden
        override fun hide() {}
        override fun showMenu(
            rect: Rect,
            onCopyRequested: (() -> Unit)?,
            onPasteRequested: (() -> Unit)?,
            onCutRequested: (() -> Unit)?,
            onSelectAllRequested: (() -> Unit)?,
        ) {}
    }

    companion object {
        const val ACAO_ALTERNAR = "alternar"
        const val ACAO_PARAR = "parar"
        const val ACAO_PROJECAO = "projecao"
        const val EXTRA_CODIGO = "codigo"
        const val EXTRA_DADOS = "dados"
        private const val CANAL = "bolinha"
        private const val NOTIFICACAO_ID = 1
    }
}
