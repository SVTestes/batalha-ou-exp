package com.batalhaouexp.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

const val SEM_MARCACAO = "none"
const val HERDAR = "herdar"

/** Pokémon adicionado pelo usuário no aparelho. status: Batalha | Exp | none | herdar */
data class NovoPokemon(
    val nome: String,
    val dex: Int,
    val tipo1: String?,
    val tipo2: String?,
    val status: String,
    val evoluiDe: String?,
)

/** Alterações locais. Têm prioridade sobre o JSON baixado. */
data class Edicoes(
    /** nome -> Batalha | Exp | none */
    val status: Map<String, String> = emptyMap(),
    val novos: List<NovoPokemon> = emptyList(),
) {
    val total: Int get() = status.size + novos.size
}

class EdicoesStore(context: Context) {
    private val arquivo = File(context.filesDir, "alteracoes.json")
    private val _edicoes = MutableStateFlow(carregar())
    val edicoes: StateFlow<Edicoes> = _edicoes

    private fun carregar(): Edicoes = try {
        if (!arquivo.exists()) Edicoes() else ler(JSONObject(arquivo.readText()))
    } catch (e: Exception) {
        Edicoes()
    }

    @Synchronized
    private fun atualizar(f: (Edicoes) -> Edicoes) {
        val nova = f(_edicoes.value)
        arquivo.writeText(escrever(nova).toString())
        _edicoes.value = nova
    }

    fun definirStatus(nome: String, status: String) = atualizar { it.copy(status = it.status + (nome to status)) }
    fun desfazerStatus(nome: String) = atualizar { it.copy(status = it.status - nome) }
    fun adicionar(novo: NovoPokemon) = atualizar { e -> e.copy(novos = e.novos.filter { it.nome != novo.nome } + novo) }
    fun removerNovo(nome: String) = atualizar { e -> e.copy(novos = e.novos.filter { it.nome != nome }, status = e.status - nome) }

    /** JSON para colar no Claude Code e tornar permanente no repositório. */
    fun exportar(): String {
        val e = _edicoes.value
        val o = JSONObject()
        o.put("instrucao", "Aplicar estas alterações em data/pokemon.json (status: none = sem marcação; herdar = herda da família de evolui_de) e incrementar versao.")
        o.put("alteracoes_status", JSONArray().apply {
            e.status.forEach { (nome, st) -> put(JSONObject().put("nome", nome).put("status", st)) }
        })
        o.put("novos", JSONArray().apply { e.novos.forEach { put(novoJson(it)) } })
        return o.toString(2)
    }

    companion object {
        fun ler(o: JSONObject): Edicoes {
            val st = o.optJSONObject("status")
            val mapa = buildMap { st?.keys()?.forEach { k -> put(k, st.getString(k)) } }
            val novos = o.optJSONArray("novos")?.objetos()?.map {
                NovoPokemon(
                    nome = it.getString("nome"),
                    dex = it.optInt("dex", 0),
                    tipo1 = it.texto("tipo1"),
                    tipo2 = it.texto("tipo2"),
                    status = it.texto("status") ?: HERDAR,
                    evoluiDe = it.texto("evolui_de"),
                )
            } ?: emptyList()
            return Edicoes(mapa, novos)
        }

        fun novoJson(n: NovoPokemon): JSONObject = JSONObject()
            .put("nome", n.nome).put("dex", n.dex)
            .put("tipo1", n.tipo1 ?: JSONObject.NULL).put("tipo2", n.tipo2 ?: JSONObject.NULL)
            .put("status", n.status).put("evolui_de", n.evoluiDe ?: JSONObject.NULL)

        fun escrever(e: Edicoes): JSONObject = JSONObject()
            .put("status", JSONObject().apply { e.status.forEach { (k, v) -> put(k, v) } })
            .put("novos", JSONArray().apply { e.novos.forEach { put(novoJson(it)) } })
    }
}
