package com.batalhaouexp.app.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import com.batalhaouexp.app.BuildConfig
import com.batalhaouexp.app.data.PokemonRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class VersaoRemota(val versionCode: Int, val versionName: String, val apkUrl: String, val notas: String)

sealed interface EstadoAtualizacao {
    data object Nada : EstadoAtualizacao
    data class Disponivel(val versao: VersaoRemota) : EstadoAtualizacao
    data class Baixando(val versao: VersaoRemota, val progresso: Float) : EstadoAtualizacao
    data class Erro(val versao: VersaoRemota, val mensagem: String) : EstadoAtualizacao
    /** O usuário precisa permitir "Instalar apps desconhecidos" e tocar em Atualizar de novo. */
    data class PrecisaPermissao(val versao: VersaoRemota) : EstadoAtualizacao
}

/** Consulta a última Release do GitHub e instala o APK novo. */
class Atualizador(private val context: Context) {
    private val prefs = context.getSharedPreferences("atualizacao", Context.MODE_PRIVATE)
    private val mutex = Mutex()
    private val _estado = MutableStateFlow<EstadoAtualizacao>(EstadoAtualizacao.Nada)
    val estado: StateFlow<EstadoAtualizacao> = _estado
    private val _abriuTelaDoSistema = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    /** Avisa a bolinha para fechar o painel, senão ele cobre o instalador. */
    val abriuTelaDoSistema: SharedFlow<Unit> = _abriuTelaDoSistema

    /** Ao abrir o app: forcar = true. Ao abrir o painel: no máximo 1 vez por hora. */
    suspend fun verificar(forcar: Boolean) = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (_estado.value is EstadoAtualizacao.Baixando) return@withLock
            val agora = System.currentTimeMillis()
            if (!forcar && agora - prefs.getLong("ultima", 0L) < PokemonRepository.UMA_HORA) return@withLock
            try {
                val j = JSONObject(PokemonRepository.baixarTexto(URL_VERSAO))
                prefs.edit().putLong("ultima", agora).apply()
                val v = VersaoRemota(
                    versionCode = j.getInt("versionCode"),
                    versionName = j.optString("versionName"),
                    apkUrl = j.getString("apkUrl"),
                    notas = j.optString("notas"),
                )
                _estado.value = if (v.versionCode > BuildConfig.VERSION_CODE) EstadoAtualizacao.Disponivel(v) else EstadoAtualizacao.Nada
            } catch (e: Exception) {
                // Sem internet ou sem Release ainda: tenta de novo depois.
            }
        }
    }

    /** Baixa o APK e abre o instalador do Android. */
    suspend fun baixarEInstalar() {
        val v = when (val e = _estado.value) {
            is EstadoAtualizacao.Disponivel -> e.versao
            is EstadoAtualizacao.Erro -> e.versao
            is EstadoAtualizacao.PrecisaPermissao -> e.versao
            else -> return
        }
        if (!context.packageManager.canRequestPackageInstalls()) {
            _estado.value = EstadoAtualizacao.PrecisaPermissao(v)
            abrir(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
            )
            return
        }
        _estado.value = EstadoAtualizacao.Baixando(v, 0f)
        try {
            val apk = withContext(Dispatchers.IO) { baixar(v) }
            _estado.value = EstadoAtualizacao.Disponivel(v)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.arquivos", apk)
            abrir(
                Intent(Intent.ACTION_VIEW)
                    .setDataAndType(uri, "application/vnd.android.package-archive")
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            )
        } catch (e: Exception) {
            _estado.value = EstadoAtualizacao.Erro(v, "Não deu para baixar. Confira a internet e tente de novo.")
        }
    }

    private fun abrir(intent: Intent) {
        _abriuTelaDoSistema.tryEmit(Unit)
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private fun baixar(v: VersaoRemota): File {
        val pasta = File(context.cacheDir, "atualizacoes").apply { mkdirs() }
        pasta.listFiles()?.forEach { it.delete() }
        val destino = File(pasta, "batalha-ou-exp-${v.versionCode}.apk")
        val con = URL(v.apkUrl).openConnection() as HttpURLConnection
        con.connectTimeout = 15_000
        con.readTimeout = 30_000
        con.instanceFollowRedirects = true
        try {
            if (con.responseCode != 200) error("HTTP ${con.responseCode}")
            val total = con.contentLengthLong
            con.inputStream.use { entrada ->
                destino.outputStream().use { saida ->
                    val buf = ByteArray(64 * 1024)
                    var lidos = 0L
                    while (true) {
                        val n = entrada.read(buf)
                        if (n < 0) break
                        saida.write(buf, 0, n)
                        lidos += n
                        if (total > 0) _estado.value = EstadoAtualizacao.Baixando(v, lidos.toFloat() / total)
                    }
                }
            }
        } finally {
            con.disconnect()
        }
        return destino
    }

    companion object {
        val URL_VERSAO = "https://github.com/${BuildConfig.REPOSITORIO}/releases/latest/download/version.json"
    }
}
