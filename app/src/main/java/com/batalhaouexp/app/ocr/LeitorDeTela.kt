package com.batalhaouexp.app.ocr

import com.batalhaouexp.app.data.Busca
import com.batalhaouexp.app.data.PokemonView

/*
 * FASE 2 (ainda não implementada): botão "ler tela" na bolinha.
 *
 * Plano:
 * 1. Uma implementação de [FonteDeTextoDaTela] captura um quadro com MediaProjection
 *    (o Android pede consentimento a cada sessão) e roda OCR no aparelho com
 *    ML Kit Text Recognition (versão empacotada, offline).
 * 2. [LocalizadorDeNomes] procura nomes de Pokémon no texto.
 * 3. O serviço chama PainelEstado.abrirCom(nome) para mostrar o resultado.
 * Pokémon com apelido mostram o apelido: nesse caso, cair na busca manual.
 */

/** Fonte do texto que está na tela. Implementar na fase 2. */
interface FonteDeTextoDaTela {
    /** Retorna o texto reconhecido na tela, ou null se o usuário negar / falhar. */
    suspend fun lerTexto(): String?
}

/** Encontra o nome de Pokémon mais provável dentro de um texto reconhecido. */
object LocalizadorDeNomes {
    fun encontrar(texto: String, lista: List<PokemonView>): PokemonView? {
        val porChave = lista.groupBy { it.chaveBase }
        val palavras = texto.split(Regex("\\s+")).map(Busca::normalizar).filter { it.length >= 3 }
        // Tenta pares de palavras primeiro (ex.: "Mr. Mime"), depois palavras soltas.
        val candidatos = palavras.zipWithNext { a, b -> a + b } + palavras
        for (c in candidatos) porChave[c]?.firstOrNull()?.let { return it }
        return null
    }
}
