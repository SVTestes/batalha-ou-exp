package com.batalhaouexp.app.data

import org.json.JSONArray
import org.json.JSONObject

/** Uma linha do data/pokemon.json. */
data class Pokemon(
    val dex: Double,
    val nome: String,
    val status: String?,
    val familiaDe: String?,
    val tipo1: String?,
    val tipo2: String?,
    val totalBase: Int?,
    val evolucao: String?,
    /** Modalidades em que é útil (grande, ultra, mestra, reides, max). null = JSON antigo, sem o campo. */
    val usos: List<String>? = null,
    /** Explicação curta (posição no ranking, para quem evoluir etc.). */
    val nota: String? = null,
    /** Modalidades em que a versão Sombrosa é útil. null = JSON sem o campo (usa usos). */
    val usosSombroso: List<String>? = null,
)

/** Pokémon já com o status efetivo (depois de aplicar as alterações locais). */
data class PokemonView(
    val pokemon: Pokemon,
    /** "Batalha", "Exp" ou null (sem marcação). */
    val status: String?,
    /** De quem o status foi herdado, se for herdado. */
    val via: String?,
    /** O status foi trocado pelo usuário neste aparelho. */
    val alterado: Boolean,
    /** Pokémon adicionado pelo usuário neste aparelho. */
    val novo: Boolean,
    /** O status saiu das batalhas escolhidas pelo usuário (campo usos). */
    val porModos: Boolean = false,
    /** Status da versão Sombrosa (mesmas regras, com usos_sombroso). */
    val statusSombroso: String? = status,
    /** Esta vista é a da versão Sombrosa. */
    val sombroso: Boolean = false,
) {
    val usos: List<String> get() = pokemon.usos ?: emptyList()

    /** A mesma entrada vista como Sombrosa: status e usos da versão Sombrosa. */
    fun comoSombroso(): PokemonView = if (sombroso) this else copy(
        pokemon = pokemon.copy(usos = pokemon.usosSombroso ?: pokemon.usos),
        status = statusSombroso,
        sombroso = true,
    )

    val nome: String get() = pokemon.nome
    val chave: String = Busca.normalizar(pokemon.nome)
    val chaveBase: String = Busca.normalizar(pokemon.nome.substringBefore(" ("))
}

class DadosPokemon(val versao: Int, val atualizadoEm: String?, val lista: List<Pokemon>)

object PokemonJson {
    fun ler(texto: String): DadosPokemon {
        val o = JSONObject(texto)
        val arr = o.getJSONArray("pokemon")
        val lista = ArrayList<Pokemon>(arr.length())
        for (i in 0 until arr.length()) lista.add(pokemonDe(arr.getJSONObject(i)))
        return DadosPokemon(o.optInt("versao", 0), o.texto("atualizado_em"), lista)
    }

    fun pokemonDe(j: JSONObject) = Pokemon(
        dex = j.optDouble("dex", 0.0),
        nome = j.getString("nome"),
        status = j.texto("status"),
        familiaDe = j.texto("familia_de"),
        tipo1 = j.texto("tipo1"),
        tipo2 = j.texto("tipo2"),
        totalBase = if (j.isNull("total_base")) null else j.optInt("total_base"),
        evolucao = j.texto("evolucao"),
        usos = j.optJSONArray("usos")?.let { a -> (0 until a.length()).map { a.getString(it) } },
        nota = j.texto("nota"),
        usosSombroso = j.optJSONArray("usos_sombroso")?.let { a -> (0 until a.length()).map { a.getString(it) } },
    )
}

/** String do JSON, tratando ausente, null e vazio como null. */
fun JSONObject.texto(chave: String): String? =
    if (isNull(chave)) null else optString(chave).ifBlank { null }

fun JSONArray.objetos(): List<JSONObject> = (0 until length()).map { getJSONObject(it) }
