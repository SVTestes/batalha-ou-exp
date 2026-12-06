package com.batalhaouexp.app.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.batalhaouexp.app.app
import com.batalhaouexp.app.overlay.OverlayService
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    /** Muda a cada onResume para reler o estado das permissões. */
    private var retorno by mutableIntStateOf(0)
    private val estado = PainelEstado()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            Tema {
                TelaInicial(retorno, estado, onIniciar = ::iniciarBolinha)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        retorno++
        lifecycleScope.launch { app.atualizador.verificar(forcar = true) }
        lifecycleScope.launch { app.repo.sincronizar() }
    }

    private fun iniciarBolinha() {
        ContextCompat.startForegroundService(this, Intent(this, OverlayService::class.java))
        moveTaskToBack(true)
    }
}

private fun temOverlay(ctx: Context) = Settings.canDrawOverlays(ctx)
private fun temNotificacao(ctx: Context) = Build.VERSION.SDK_INT < 33 ||
    ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
private fun temInstalar(ctx: Context) = ctx.packageManager.canRequestPackageInstalls()

@Composable
private fun TelaInicial(retorno: Int, estado: PainelEstado, onIniciar: () -> Unit) {
    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences("app", Context.MODE_PRIVATE) }
    var configurado by remember { mutableStateOf(prefs.getBoolean("configurado", false)) }
    var pedidos by remember { mutableIntStateOf(0) }
    val overlay = remember(retorno) { temOverlay(ctx) }
    val notif = remember(retorno, pedidos) { temNotificacao(ctx) }
    val instalar = remember(retorno) { temInstalar(ctx) }
    var verPermissoes by remember { mutableStateOf(false) }

    if (!configurado || !overlay || verPermissoes) {
        BackHandler(enabled = verPermissoes && configurado && overlay) { verPermissoes = false }
        TelaPermissoes(overlay, notif, instalar, { pedidos++ }) {
            prefs.edit().putBoolean("configurado", true).apply()
            configurado = true
            verPermissoes = false
        }
    } else {
        BackHandler(enabled = estado.tela != Tela.BUSCA) { estado.voltar() }
        Painel(
            estado, onFechar = null,
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .imePadding(),
        ) {
            val c = LocalCores.current
            Column(Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                Button(
                    onClick = onIniciar,
                    colors = ButtonDefaults.buttonColors(containerColor = c.vermelho, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Abrir bolinha flutuante", fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 4.dp)) }
                if (!notif || !instalar) {
                    Text(
                        "Falta permitir: " + listOfNotNull(
                            "notificações".takeIf { !notif },
                            "instalar atualizações".takeIf { !instalar },
                        ).joinToString(" e ") + ". Toque aqui para ver.",
                        color = c.mudo, fontSize = 13.sp,
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { verPermissoes = true },
                    )
                }
            }
        }
    }
}

@Composable
private fun TelaPermissoes(
    overlay: Boolean,
    notif: Boolean,
    instalar: Boolean,
    onPedidoNotificacao: () -> Unit,
    onPronto: () -> Unit,
) {
    val ctx = LocalContext.current
    val c = LocalCores.current
    val pedirNotif = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { onPedidoNotificacao() }
    Column(Modifier.fillMaxSize().background(c.fundo)) {
        Cabecalho("Batalha ou Exp", null, null)
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Bem-vindo!", fontWeight = FontWeight.Bold, fontSize = 24.sp, color = c.tinta)
            Text(
                "Uma bolinha vai ficar por cima do Pokémon GO. Toque nela, digite o nome do Pokémon e veja na hora " +
                    "se ele deve ser evoluído pra batalha (verde) ou só pra exp (amarelo).",
                color = c.tinta,
            )
            Text("Para funcionar, permita estas 3 coisas:", color = c.mudo)
            ItemPermissao(
                "1. Sobrepor a outros apps",
                "Deixa a bolinha aparecer por cima do jogo. Na tela que abrir, ative a chave do Batalha ou Exp e volte.",
                overlay,
            ) {
                ctx.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${ctx.packageName}")))
            }
            ItemPermissao(
                "2. Notificações",
                "O Android exige um aviso fixo enquanto a bolinha está ligada. Toque em Permitir.",
                notif,
            ) {
                if (Build.VERSION.SDK_INT >= 33) pedirNotif.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            ItemPermissao(
                "3. Instalar apps desconhecidos",
                "Para o app conseguir se atualizar sozinho. Na tela que abrir, ative \"Permitir desta fonte\" e volte.",
                instalar,
            ) {
                ctx.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${ctx.packageName}")))
            }
            Spacer(Modifier.size(4.dp))
            Button(
                onClick = onPronto,
                enabled = overlay,
                colors = ButtonDefaults.buttonColors(containerColor = c.vermelho, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth(),
            ) { Text(if (overlay) "Continuar" else "Permita o item 1 para continuar", modifier = Modifier.padding(vertical = 4.dp)) }
        }
    }
}

@Composable
private fun ItemPermissao(titulo: String, descricao: String, ok: Boolean, onPermitir: () -> Unit) {
    val c = LocalCores.current
    val forma = RoundedCornerShape(14.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(forma)
            .background(c.cartao)
            .border(1.dp, if (ok) c.batalha else c.linha, forma)
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(titulo, fontWeight = FontWeight.Bold, color = c.tinta, modifier = Modifier.weight(1f))
            if (ok) Text("✓ Permitido", color = c.batalha, fontWeight = FontWeight.Bold)
        }
        Text(descricao, color = c.mudo, fontSize = 14.sp, modifier = Modifier.padding(top = 4.dp))
        if (!ok) {
            Button(
                onClick = onPermitir,
                colors = ButtonDefaults.buttonColors(containerColor = c.batalha, contentColor = Color.White),
                modifier = Modifier.padding(top = 8.dp),
            ) { Text("Permitir") }
        }
    }
}
