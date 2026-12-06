package com.batalhaouexp.app.data

import java.text.Normalizer
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** Mesma busca do referencia/prototipo-web.html: tolerante a erro de digitação. */
object Busca {
    private val acentos = Regex("\\p{Mn}+")
    private val naoAlfanumerico = Regex("[^a-z0-9]")

    /** Ignora acentos, maiúsculas, espaços e pontuação. */
    fun normalizar(s: String): String =
        Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD)
            .replace(acentos, "")
            .replace(naoAlfanumerico, "")

    fun levenshtein(a: String, b: String): Int {
        if (abs(a.length - b.length) > 2) return 9
        var anterior = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            val atual = IntArray(b.length + 1)
            atual[0] = i
            for (j in 1..b.length) {
                val custo = if (a[i - 1] == b[j - 1]) 0 else 1
                atual[j] = min(min(anterior[j] + 1, atual[j - 1] + 1), anterior[j - 1] + custo)
            }
            anterior = atual
        }
        return anterior[b.length]
    }

    private fun pontuar(p: PokemonView, k: String): Int {
        if (p.chaveBase == k) return if (p.chave == k) 0 else 1
        if (p.chaveBase.startsWith(k)) return 2
        if (p.chave.contains(k)) return 3
        if (k.length >= 4) {
            val d = levenshtein(k, p.chaveBase.take(max(k.length, p.chaveBase.length)))
            if (d <= 2) return 4 + d
            val d2 = levenshtein(k, p.chaveBase.take(k.length))
            if (d2 <= 1) return 6 + d2
        }
        return 99
    }

    fun buscar(texto: String, lista: List<PokemonView>, limite: Int = 12): List<PokemonView> {
        val k = normalizar(texto)
        if (k.isEmpty()) return emptyList()
        return lista.asSequence()
            .map { pontuar(it, k) to it }
            .filter { it.first < 99 }
            .sortedWith(compareBy<Pair<Int, PokemonView>> { it.first }.thenBy { it.second.pokemon.dex })
            .take(limite)
            .map { it.second }
            .toList()
    }
}
