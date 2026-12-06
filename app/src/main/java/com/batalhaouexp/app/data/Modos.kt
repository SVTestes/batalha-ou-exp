package com.batalhaouexp.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Modalidades de batalha do Pokémon GO que o usuário pode escolher. */
object Modos {
    val TODOS = listOf("grande", "ultra", "mestra", "reides", "max")

    val NOME = mapOf(
        "grande" to "Grande Liga",
        "ultra" to "Ultra Liga",
        "mestra" to "Liga Mestra",
        "reides" to "Reides",
        "max" to "Batalhas Max",
    )

    val CURTO = mapOf(
        "grande" to "Grande",
        "ultra" to "Ultra",
        "mestra" to "Mestra",
        "reides" to "Reides",
        "max" to "Max",
    )

    val DESCRICAO = mapOf(
        "grande" to "PvP até 1500 PC",
        "ultra" to "PvP até 2500 PC",
        "mestra" to "PvP sem limite de PC",
        "reides" to "Reides, Equipe Rocket e ginásios",
        "max" to "Dinamax e Gigantamax",
    )

    fun nomes(lista: Collection<String>, curto: Boolean = false): String =
        TODOS.filter { it in lista }.joinToString(if (curto) " · " else ", ") { (if (curto) CURTO else NOME)[it] ?: it }
}

/** Batalhas escolhidas pelo usuário. Padrão: todas. */
class ModosStore(context: Context) {
    private val prefs = context.getSharedPreferences("preferencias", Context.MODE_PRIVATE)
    private val _modos = MutableStateFlow(
        prefs.getStringSet("modos", null)?.toSet() ?: Modos.TODOS.toSet()
    )
    val modos: StateFlow<Set<String>> = _modos

    fun alternar(modo: String) {
        val novo = if (modo in _modos.value) _modos.value - modo else _modos.value + modo
        prefs.edit().putStringSet("modos", novo).apply()
        _modos.value = novo
    }
}
