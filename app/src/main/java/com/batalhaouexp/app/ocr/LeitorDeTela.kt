package com.batalhaouexp.app.ocr

import com.batalhaouexp.app.data.Busca
import com.batalhaouexp.app.data.PokemonView
import kotlin.math.abs

/** Uma linha de texto reconhecida na tela: altura da letra e posição (pixels da captura). */
data class LinhaLida(
    val texto: String,
    val altura: Int,
    val esq: Int = 0,
    val topo: Int = 0,
    val dir: Int = 0,
    val base: Int = 0,
)

/** Nome a buscar. peloDoce = o nome na tela era um apelido e achamos pela linha do doce. */
data class Achado(val nome: String, val peloDoce: Boolean)

/** Um nome reconhecido numa tela com vários Pokémon (ex.: a bolsa), com onde ele está. */
data class Marcado(val linha: LinhaLida, val pokemon: PokemonView)

/** Encontra o nome do Pokémon nas linhas lidas da tela do Pokémon GO. */
object LocalizadorDeNomes {
    /** A partir de quantos nomes a tela é tratada como lista (bolsa) e não como um Pokémon só. */
    const val MINIMO_PARA_LISTA = 3

    private val palavrasDoDoce = setOf("candy", "xl", "doce", "doces", "de", "dulce", "caramelo", "caramelos")

    fun encontrar(linhas: List<LinhaLida>, lista: List<PokemonView>): Achado? {
        val porBase = HashMap<String, PokemonView>()
        lista.forEach { porBase.putIfAbsent(it.chaveBase, it) }
        fun nomeBase(chave: String): String? = porBase[chave]?.nome?.substringBefore(" (")

        // O nome do Pokémon é o texto grande: procurar das letras maiores para as menores.
        val ordenadas = linhas.filter { it.texto.isNotBlank() }.sortedByDescending { it.altura }

        // 1. Uma linha que é exatamente um nome (ex.: "Gastly", "Mr. Mime", "Nidoran♀").
        for (l in ordenadas) {
            val k = Busca.normalizar(l.texto)
            if (k.length >= 3) nomeBase(k)?.let { return Achado(it, false) }
        }

        // 2. Apelido: usar a linha do doce ("GASTLY CANDY", "Doce de Gastly").
        for (l in ordenadas) {
            val palavras = l.texto.split(Regex("\\s+")).map(Busca::normalizar).filter { it.isNotEmpty() }
            if (palavras.any { it == "candy" || it == "doce" || it == "doces" || it == "caramelo" || it == "caramelos" }) {
                val resto = palavras.filter { it !in palavrasDoDoce }.joinToString("")
                if (resto.length >= 3) nomeBase(resto)?.let { return Achado(it, true) }
            }
        }

        // 3. Erro pequeno de leitura (ex.: "rn" no lugar de "m"), só nas linhas de letra grande.
        //    Até 1 letra em nomes curtos, até 2 em nomes de 8+ letras; fica com o mais parecido.
        val maior = ordenadas.firstOrNull()?.altura ?: return null
        for (l in ordenadas.filter { it.altura >= maior * 0.6 }) {
            val k = Busca.normalizar(l.texto)
            if (k.length < 5) continue
            val melhor = porBase.keys
                .filter { abs(it.length - k.length) <= 2 }
                .map { it to Busca.levenshtein(k, it) }
                .filter { (chave, d) -> d <= (if (chave.length >= 8) 2 else 1) }
                .minByOrNull { it.second }
            if (melhor != null) return Achado(nomeBase(melhor.first)!!, false)
        }
        return null
    }

    /**
     * Todos os nomes de Pokémon na tela (ex.: a bolsa, com vários Pokémon).
     * Cada linha precisa ser um nome sozinho; aceita 1 letra errada (2 em nomes de 8+ letras).
     * Apelidos não são reconhecidos (a bolsa não mostra o doce).
     */
    fun encontrarTodos(linhas: List<LinhaLida>, lista: List<PokemonView>): List<Marcado> {
        val porBase = HashMap<String, PokemonView>()
        lista.forEach { porBase.putIfAbsent(it.chaveBase, it) }
        val porTamanho = porBase.keys.groupBy { it.length }
        return linhas.mapNotNull { l ->
            if (l.texto.any { it.isDigit() }) return@mapNotNull null // "CP 1234", "HP 50/50"
            val k = Busca.normalizar(l.texto)
            if (k.length < 3) return@mapNotNull null
            porBase[k]?.let { return@mapNotNull Marcado(l, it) }
            if (k.length < 5) return@mapNotNull null
            val melhor = (k.length - 2..k.length + 2)
                .flatMap { porTamanho[it] ?: emptyList() }
                .map { it to Busca.levenshtein(k, it) }
                .filter { (chave, d) -> d <= (if (chave.length >= 8) 2 else 1) }
                .minByOrNull { it.second }
            melhor?.let { Marcado(l, porBase.getValue(it.first)) }
        }
    }
}
