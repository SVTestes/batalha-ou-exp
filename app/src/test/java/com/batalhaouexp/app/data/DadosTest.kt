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
        assertEquals(1234, dados.lista.size)
        assertEquals(1234, semEdicoes.size)
    }

    @Test fun semEdicoesSegueOsUsos() {
        // Com todas as batalhas marcadas: normal segue usos, Sombroso segue usos_sombroso,
        // e o status do JSON (para apps antigos) é Batalha se qualquer um dos dois servir.
        val porNome = dados.lista.associateBy { it.nome }
        semEdicoes.forEach {
            val p = porNome.getValue(it.nome)
            assertEquals(it.nome, if (p.usos!!.isNotEmpty()) "Batalha" else "Exp", it.status)
            assertEquals(it.nome, if (p.usosSombroso!!.isNotEmpty()) "Batalha" else "Exp", it.statusSombroso)
            val algum = it.status == "Batalha" || it.statusSombroso == "Batalha"
            assertEquals(it.nome, p.status, if (algum) "Batalha" else "Exp")
        }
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

    @Test fun edicaoTemPrioridade() {
        val l = Mesclar.aplicar(dados.lista, Edicoes(status = mapOf("Bulbasaur" to "Exp")), setOf("max"))
        assertEquals("Exp", st("Bulbasaur", l))
        assertTrue(l.first { it.nome == "Bulbasaur" }.alterado)
        assertEquals("Batalha", st("Ivysaur", l)) // sem cascata: cada um tem seus próprios usos
        val sem = Mesclar.aplicar(dados.lista, Edicoes(status = mapOf("Ivysaur" to SEM_MARCACAO)))
        assertNull(st("Ivysaur", sem))
    }

    @Test fun vereditoPelasBatalhasEscolhidas() {
        val c = dados.lista.first { it.nome == "Corviknight" }
        assertTrue("ultra" in c.usos!!)
        assertEquals("Batalha", st("Corviknight", Mesclar.aplicar(dados.lista, Edicoes(), setOf("ultra"))))
        val soMestra = Mesclar.aplicar(dados.lista, Edicoes(), setOf("mestra"))
        assertEquals("Exp", st("Corviknight", soMestra))
        assertTrue(soMestra.first { it.nome == "Corviknight" }.porModos)
        assertEquals("Batalha", st("Rookidee", Mesclar.aplicar(dados.lista, Edicoes(), setOf("ultra"))))
        assertEquals("Exp", st("Slaking", semEdicoes))
        assertEquals("Batalha", st("Vigoroth", semEdicoes))
        Mesclar.aplicar(dados.lista, Edicoes(), emptySet()).forEach { assertEquals(it.nome, "Exp", it.status) }
    }

    @Test fun versaoSombrosa() {
        val soMestra = Mesclar.aplicar(dados.lista, Edicoes(), setOf("mestra"))
        val h = soMestra.first { it.nome == "Hydreigon" }
        assertEquals("Exp", h.status)                       // normal: fora do top 50 da Mestra
        assertEquals("Batalha", h.statusSombroso)           // Sombroso: dentro
        assertEquals("Batalha", h.comoSombroso().status)
        assertTrue("mestra" in h.comoSombroso().usos)
        val soMax = Mesclar.aplicar(dados.lista, Edicoes(), setOf("max"))
        assertEquals("Batalha", st("Gengar", soMax))
        assertEquals("Exp", soMax.first { it.nome == "Gengar" }.statusSombroso) // Sombroso não faz Dinamax
    }

    @Test fun jsonAntigoSemUsosUsaStatus() {
        val antigo = dados.lista.map { it.copy(usos = null, status = if (it.nome == "Slaking") "Batalha" else it.status) }
        assertEquals("Batalha", st("Slaking", Mesclar.aplicar(antigo, Edicoes(), emptySet())))
    }

    @Test fun todosTemUsosENota() {
        dados.lista.forEach {
            assertTrue(it.nome, it.usos != null && it.nota != null)
            it.usos!!.forEach { u -> assertTrue("$u em ${it.nome}", u in Modos.TODOS) }
            val algum = it.usos!!.isNotEmpty() || it.usosSombroso.orEmpty().isNotEmpty()
            assertEquals(it.nome, if (algum) "Batalha" else "Exp", it.status)
        }
        assertEquals("nomes repetidos", dados.lista.size, dados.lista.map { it.nome }.toSet().size)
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
        assertEquals("Haunter", l.first { it.nome == "Gastlyzinho" }.via)
        assertEquals("Batalha", st("Gengar (Mega Z)", l))
        assertEquals("Exp", st("Teste", l))
        assertTrue(l.first { it.nome == "Teste" }.novo)
        assertEquals("Gastlyzinho", primeiro("gastlyzinho", l).nome)
    }
}
