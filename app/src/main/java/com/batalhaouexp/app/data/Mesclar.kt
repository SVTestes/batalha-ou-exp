package com.batalhaouexp.app.data

/**
 * Junta os dados do JSON com as alterações locais e calcula o status efetivo.
 *
 * - Alteração do usuário ("Editar") tem prioridade sobre tudo.
 * - Se o Pokémon tem o campo usos: BATALHA se for útil em pelo menos uma das
 *   batalhas escolhidas pelo usuário; senão EXP.
 * - JSON antigo sem usos: usa o status do JSON (e familia_de, se houver).
 * - Pokémon adicionado com "herdar": herda de quem ele evolui; se não informado e
 *   for Mega/Primal, herda da forma base com o mesmo nome.
 */
object Mesclar {
    private const val PROFUNDIDADE_MAX = 8

    fun baseMegaPrimal(nome: String): String? {
        val variante = nome.substringAfter(" (", "").substringBefore(")")
        return if (variante.startsWith("Mega") || variante.startsWith("Primal")) nome.substringBefore(" (") else null
    }

    fun aplicar(base: List<Pokemon>, ed: Edicoes, modos: Set<String> = Modos.TODOS.toSet()): List<PokemonView> {
        val novosPorNome = ed.novos.associateBy { it.nome }
        val todos = base.filter { it.nome !in novosPorNome } + ed.novos.map { n ->
            Pokemon(
                dex = n.dex.toDouble(),
                nome = n.nome,
                status = n.status.takeIf { it == "Batalha" || it == "Exp" },
                familiaDe = null,
                tipo1 = n.tipo1,
                tipo2 = n.tipo2,
                totalBase = null,
                evolucao = null,
            )
        }
        val porNome = HashMap<String, Pokemon>()
        todos.forEach { porNome.putIfAbsent(it.nome, it) }

        fun familia(p: Pokemon, prof: Int = 0): String? {
            val novo = novosPorNome[p.nome] ?: return p.familiaDe
            if (novo.status != HERDAR || prof > PROFUNDIDADE_MAX) return null
            val origem = (novo.evoluiDe ?: baseMegaPrimal(novo.nome))?.let { porNome[it] } ?: return null
            if (origem.nome == p.nome) return null
            return familia(origem, prof + 1) ?: origem.nome
        }

        fun status(p: Pokemon, sombroso: Boolean = false, prof: Int = 0): String? {
            ed.status[p.nome]?.let { return if (it == SEM_MARCACAO) null else it }
            val fam = familia(p)
            if (fam != null && fam != p.nome && prof < PROFUNDIDADE_MAX) {
                porNome[fam]?.let { return status(it, sombroso, prof + 1) }
            }
            val usos = if (sombroso) p.usosSombroso ?: p.usos else p.usos
            usos?.let { u -> return if (u.any { it in modos }) "Batalha" else "Exp" }
            return p.status
        }

        return todos.map { p ->
            val alterado = ed.status.containsKey(p.nome)
            val st = status(p)
            val fam = if (alterado || st == null) null else familia(p)
            PokemonView(
                pokemon = p,
                status = st,
                via = fam,
                alterado = alterado,
                novo = p.nome in novosPorNome,
                porModos = !alterado && fam == null && p.usos != null,
                statusSombroso = status(p, sombroso = true),
            )
        }.sortedBy { it.pokemon.dex }
    }
}
