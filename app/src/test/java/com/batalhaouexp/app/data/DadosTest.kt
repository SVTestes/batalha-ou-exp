package com.batalhaouexp.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class DadosTest {
    private val dados = PokemonJson.ler(File("../data/pokemon.json").readText())
    private val semEdicoes = Mesclar.aplicar(dados.lista, Edicoes())

    private fun primeiro(t: String, l: List<PokemonView> = semEdicoes) = Busca.buscar(t, l).first()
    private fun st(nome: String, l: List<PokemonView>) = l.first { it.nome == nome }.status

    @Test fun carregaTudo() {
        assertEquals(1214, dados.lista.size)
        assertEquals(1214, semEdicoes.size)
    }

    @Test fun semEdicoesMantemStatusDoJson() {
        val porNome = dados.lista.associateBy { it.nome }
        semEdicoes.forEach { assertEquals(it.nome, porNome[it.nome]!!.status, it.status) }
    }

    @Test fun buscaIgualAoPrototipo() {
        assertEquals("Gastly", primeiro("gastly").nome)
        assertEquals("Batalha", primeiro("gastly").status)
        assertEquals("Gastly", primeiro("gastyl").nome)       // erro de digitação
        assertEquals("Gastly", primeiro("  GÁSTLY ").nome)     // acento, maiúscula, espaço
        assertEquals("Farfetch'd", primeiro("farfetchd").nome) // pontuação
        assertEquals("Venusaur (Mega)", primeiro("venusaur mega").nome)
        assertTrue(Busca.buscar("", semEdicoes).isEmpty())
        assertTrue(Busca.buscar("bulb", semEdicoes).size <= 12)
    }

    @Test fun editarFormaInicialMudaAFamilia() {
        val l = Mesclar.aplicar(dados.lista, Edicoes(status = mapOf("Bulbasaur" to "Exp")))
        assertEquals("Exp", st("Bulbasaur", l))
        assertEquals("Exp", st("Ivysaur", l))
        assertEquals("Exp", st("Venusaur (Mega)", l))
        assertTrue(l.first { it.nome == "Bulbasaur" }.alterado)
        val sem = Mesclar.aplicar(dados.lista, Edicoes(status = mapOf("Ivysaur" to SEM_MARCACAO)))
        assertNull(st("Ivysaur", sem))
        assertEquals("Batalha", st("Venusaur", sem))
    }

    @Test fun adicionarPokemonHerda() {
        val ed = Edicoes(
            novos = listOf(
                NovoPokemon("Gastlyzinho", 2000, "Ghost", null, HERDAR, "Haunter"),
                NovoPokemon("Gengar (Mega Z)", 94, "Ghost", null, HERDAR, null),
                NovoPokemon("Teste", 2001, "Fire", null, "Exp", null),
            )
        )
        val l = Mesclar.aplicar(dados.lista, ed)
        assertEquals("Batalha", st("Gastlyzinho", l))
        assertEquals("Gastly", l.first { it.nome == "Gastlyzinho" }.via)
        assertEquals("Batalha", st("Gengar (Mega Z)", l))
        assertEquals("Exp", st("Teste", l))
        assertTrue(l.first { it.nome == "Teste" }.novo)
        assertEquals("Gastlyzinho", primeiro("gastlyzinho", l).nome)
    }
}
