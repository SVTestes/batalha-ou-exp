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
}
