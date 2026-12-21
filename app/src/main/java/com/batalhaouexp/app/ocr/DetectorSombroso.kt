package com.batalhaouexp.app.ocr

/**
 * Reconhece Pokémon Sombroso pela cor (o OCR só lê texto). Limites calibrados com prints do jogo:
 * - Bolsa: ícone de chama lilás à esquerda, acima do nome (matiz ~275°, pouco saturado, bem claro).
 *   Sprites roxos (Kyogre shiny, Nidoking, Ambipom) ficam fora: matiz diferente ou mais escuros.
 * - Tela de um Pokémon: chamas roxas vivas no fundo (matiz 245–270°, saturado). O fundo noturno
 *   normal é azul-marinho (matiz ~240°) e fica fora.
 */
object DetectorSombroso {
    const val MINIMO_BOLSA = 0.02f
    const val MINIMO_TELA = 0.08f

    /** Matiz (0–360), saturação e brilho (0–1) de uma cor ARGB. */
    fun hsv(cor: Int): FloatArray {
        val r = (cor shr 16 and 0xFF) / 255f
        val g = (cor shr 8 and 0xFF) / 255f
        val b = (cor and 0xFF) / 255f
        val mx = maxOf(r, g, b)
        val mn = minOf(r, g, b)
        val d = mx - mn
        val h = when {
            d == 0f -> 0f
            mx == r -> (60 * ((g - b) / d) + 360) % 360
            mx == g -> 60 * ((b - r) / d) + 120
            else -> 60 * ((r - g) / d) + 240
        }
        return floatArrayOf(h, if (mx > 0) d / mx else 0f, mx)
    }

    fun eIconeDaBolsa(cor: Int): Boolean {
        val (h, s, v) = hsv(cor)
        return h in 268f..283f && s in 0.15f..0.42f && v >= 0.86f
    }

    fun eChamaDaTela(cor: Int): Boolean {
        val (h, s, v) = hsv(cor)
        return h in 245f..270f && s in 0.45f..0.85f && v in 0.30f..0.80f
    }

    fun fracao(pixels: IntArray, teste: (Int) -> Boolean): Float =
        if (pixels.isEmpty()) 0f else pixels.count(teste).toFloat() / pixels.size

    /** Retângulo (esq, topo, dir, base) onde fica o ícone de chama na bolsa, para um nome lido. */
    fun areaDoIcone(nome: LinhaLida, larguraTela: Int, alturaTela: Int): IntArray? {
        val celula = larguraTela / 3f
        val centro = (nome.esq + nome.dir) / 2f
        val x0 = (centro - 0.42f * celula).toInt().coerceAtLeast(0)
        val x1 = (centro - 0.08f * celula).toInt().coerceAtMost(larguraTela)
        val y0 = (nome.topo - 0.40f * celula).toInt().coerceAtLeast(0)
        val y1 = (nome.topo - 0.02f * celula).toInt().coerceAtMost(alturaTela)
        return if (x1 - x0 < 4 || y1 - y0 < 4) null else intArrayOf(x0, y0, x1, y1)
    }

    /** Faixa do topo da tela de um Pokémon (onde ficam as chamas do fundo). */
    fun areaDaTela(larguraTela: Int, alturaTela: Int) = intArrayOf(0, 0, larguraTela, (alturaTela * 0.30f).toInt())
}
