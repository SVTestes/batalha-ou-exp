package com.batalhaouexp.app.ocr

import com.batalhaouexp.app.data.Edicoes
import com.batalhaouexp.app.data.Mesclar
import com.batalhaouexp.app.data.PokemonJson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.File

class LocalizadorDeNomesTest {
    private val lista = Mesclar.aplicar(PokemonJson.ler(File("../data/pokemon.json").readText()).lista, Edicoes())
    private fun achar(vararg linhas: Pair<String, Int>) =
        LocalizadorDeNomes.encontrar(linhas.map { LinhaLida(it.first, it.second) }, lista)

    @Test fun nomeGrandeNaTela() {
        assertEquals(Achado("Gastly", false), achar("CP 1234" to 40, "Gastly" to 80, "HP 50/50" to 25, "GASTLY CANDY" to 22))
    }

    @Test fun nomeComPontuacaoESimbolo() {
        assertEquals("Mr. Mime", achar("Mr. Mime" to 70)!!.nome)
        assertEquals("Nidoran", achar("Nidoran♀" to 70)!!.nome)
        assertEquals("Vulpix", achar("Vulpix" to 70)!!.nome) // forma base; a busca lista também a Alolan
    }

    @Test fun apelidoUsaDoce() {
        assertEquals(Achado("Gastly", true), achar("Fantasminha" to 80, "CP 512" to 40, "GASTLY CANDY" to 22))
        assertEquals(Achado("Bulbasaur", true), achar("Meu bicho" to 80, "Doce de Bulbasaur" to 22))
        assertEquals(Achado("Bulbasaur", true), achar("Xyz" to 80, "BULBASAUR CANDY XL" to 22))
    }

    @Test fun erroDeLeituraDeUmaLetra() {
        assertEquals("Charmander", achar("Charrnander" to 80, "CP 10" to 30)!!.nome)
    }

    @Test fun nadaEncontrado() {
        assertNull(achar("CP 1234" to 40, "Poder" to 30, "Stardust" to 20))
        assertNull(achar())
    }

    @Test fun bolsaComVariosNomes() {
        val linhas = listOf(
            LinhaLida("CP 1520", 30), LinhaLida("Gastly", 30, 10, 100, 120, 130),
            LinhaLida("CP 980", 30), LinhaLida("Slaking", 30, 400, 100, 520, 130),
            LinhaLida("Corviknigt", 30, 700, 100, 820, 130), // 1 letra faltando
            LinhaLida("Fantasminha", 30, 10, 400, 140, 430), // apelido: fica de fora
            LinhaLida("POKÉMON", 40),
        )
        val achados = LocalizadorDeNomes.encontrarTodos(linhas, lista)
        assertEquals(listOf("Gastly", "Slaking", "Corviknight"), achados.map { it.pokemon.nome })
        assertEquals(listOf("Batalha", "Exp", "Batalha"), achados.map { it.pokemon.status })
        assertEquals(400, achados[1].linha.esq)
    }

    @Test fun apelidoComIvEEquipe() {
        val linhas = listOf(
            LinhaLida("PC4062", 30), LinhaLida("1Kyogre84", 30), LinhaLida("₁Eternatus⁷³", 30),
            LinhaLida("1Tyranita100", 30), LinhaLida("1Metagros100", 30), LinhaLida("Porygon2", 30),
        )
        assertEquals(
            listOf("Kyogre", "Eternatus", "Tyranitar", "Metagross", "Porygon2"),
            LocalizadorDeNomes.encontrarTodos(linhas, lista).map { it.pokemon.nome },
        )
        assertEquals("Gastly", achar("1Gastly98" to 80, "CP 512" to 40)!!.nome)
    }

    @Test fun doisNomesNaMesmaLinha() {
        val g = LinhaLida("1Groudon100", 30, 40, 900, 250, 940)
        val m = LinhaLida("1Mewtwo84", 30, 330, 900, 510, 940)
        val junta = LinhaLida("1Groudon100 1Mewtwo84", 30, 40, 900, 510, 940, listOf(g, m))
        val mrMime = LinhaLida("Mr. Mime", 30, 0, 0, 100, 30, listOf(LinhaLida("Mr.", 30), LinhaLida("Mime", 30)))
        val achados = LocalizadorDeNomes.encontrarTodos(listOf(junta, mrMime), lista)
        assertEquals(listOf("Groudon", "Mewtwo", "Mr. Mime"), achados.map { it.pokemon.nome })
        assertEquals(330, achados[1].linha.esq)
    }
}
