package com.batalhaouexp.app.data

import android.content.Context
import com.batalhaouexp.app.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Dados dos Pokémon: embutido no APK (fallback) -> cache local -> baixado do GitHub
 * (branch main, no máximo 1 vez por hora). Alterações locais por cima de tudo.
 */
class PokemonRepository(private val context: Context, scope: CoroutineScope) {
    private val cache = File(context.filesDir, "pokemon.json")
    private val prefs = context.getSharedPreferences("sincronizacao", Context.MODE_PRIVATE)
    private val mutex = Mutex()

    val edicoes = EdicoesStore(context)
    val modos = ModosStore(context)
    private val _dados = MutableStateFlow<DadosPokemon?>(null)
    val dados: StateFlow<DadosPokemon?> = _dados

    val lista: StateFlow<List<PokemonView>> = combine(_dados.filterNotNull(), edicoes.edicoes, modos.modos) { d, e, m ->
        Mesclar.aplicar(d.lista, e, m)
    }.stateIn(scope, SharingStarted.Eagerly, emptyList())

    init {
        scope.launch(Dispatchers.IO) { carregarLocal() }
    }

    private fun carregarLocal() {
        val embutido = context.assets.open("pokemon.json").bufferedReader().use { PokemonJson.ler(it.readText()) }
        val emCache = try {
            if (cache.exists()) PokemonJson.ler(cache.readText()) else null
        } catch (e: Exception) {
            null
        }
        _dados.value = if (emCache != null && emCache.versao >= embutido.versao) emCache else embutido
    }

    /** Baixa o JSON do GitHub se passou 1 hora desde a última vez (ou se forcar). */
    suspend fun sincronizar(forcar: Boolean = false): Boolean = withContext(Dispatchers.IO) {
        mutex.withLock {
            val agora = System.currentTimeMillis()
            if (!forcar && agora - prefs.getLong("ultima", 0L) < UMA_HORA) return@withLock false
            try {
                val texto = baixarTexto(URL_DADOS)
                prefs.edit().putLong("ultima", agora).apply()
                val novo = PokemonJson.ler(texto)
                if (_dados.value == null) carregarLocal()
                val atual = _dados.value?.versao ?: 0
                if (novo.versao > atual) {
                    cache.writeText(texto)
                    _dados.value = novo
                    true
                } else false
            } catch (e: Exception) {
                false
            }
        }
    }

    companion object {
        const val UMA_HORA = 60 * 60 * 1000L
        val URL_DADOS = "https://raw.githubusercontent.com/${BuildConfig.REPOSITORIO}/main/data/pokemon.json"

        fun baixarTexto(url: String): String {
            val con = URL(url).openConnection() as HttpURLConnection
            con.connectTimeout = 10_000
            con.readTimeout = 15_000
            con.instanceFollowRedirects = true
            con.setRequestProperty("Cache-Control", "no-cache")
            try {
                if (con.responseCode != 200) error("HTTP ${con.responseCode}")
                return con.inputStream.bufferedReader().use { it.readText() }
            } finally {
                con.disconnect()
            }
        }
    }
}
