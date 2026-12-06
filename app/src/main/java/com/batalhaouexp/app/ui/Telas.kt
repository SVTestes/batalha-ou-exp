package com.batalhaouexp.app.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.batalhaouexp.app.app
import com.batalhaouexp.app.data.Busca
import com.batalhaouexp.app.data.HERDAR
import com.batalhaouexp.app.data.Modos
import com.batalhaouexp.app.data.NovoPokemon
import com.batalhaouexp.app.data.SEM_MARCACAO

@Composable
private fun Corpo(conteudo: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) { conteudo() }
}

@Composable
private fun BotaoStatus(texto: String, cor: Color, corTexto: Color = Color.White, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = cor, contentColor = corTexto),
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
    ) { Text(texto, fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.padding(vertical = 6.dp)) }
}

@Composable
private fun Voltar(estado: PainelEstado) {
    TextButton(onClick = { estado.tela = Tela.BUSCA }) { Text("‹ Voltar", color = LocalCores.current.vermelho) }
}

@Composable
fun TelaEditar(estado: PainelEstado) {
    val app = LocalContext.current.app
    val c = LocalCores.current
    val lista by app.repo.lista.collectAsState()
    val nome = estado.editando
    val p = lista.firstOrNull { it.nome == nome }
    Cabecalho("Editar", null, null)
    Corpo {
        if (p == null) {
            Vazio("Pokémon não encontrado.")
            Voltar(estado)
        } else {
        Text(p.nome, fontWeight = FontWeight.Bold, fontSize = 24.sp, color = c.tinta)
        Text("Agora: ${rotulo(p.status)}. Escolha o novo status:", color = c.mudo)
        val salvar = { st: String ->
            app.repo.edicoes.definirStatus(p.nome, st)
            estado.tela = Tela.BUSCA
        }
        BotaoStatus("BATALHA", c.batalha) { salvar("Batalha") }
        BotaoStatus("EXP", c.exp, c.expTexto) { salvar("Exp") }
        BotaoStatus("SEM MARCAÇÃO", c.nenhum) { salvar(SEM_MARCACAO) }
        Text(
            "Fica salvo só neste aparelho e tem prioridade sobre os dados baixados " +
                "e sobre as batalhas escolhidas.",
            color = c.mudo, fontSize = 13.sp,
        )
        if (p.alterado) {
            OutlinedButton(onClick = { app.repo.edicoes.desfazerStatus(p.nome); estado.tela = Tela.BUSCA }, modifier = Modifier.fillMaxWidth()) {
                Text("Desfazer minha alteração", color = c.tinta)
            }
        }
        if (p.novo) {
            OutlinedButton(onClick = { app.repo.edicoes.removerNovo(p.nome); estado.tela = Tela.BUSCA }, modifier = Modifier.fillMaxWidth()) {
                Text("Remover este Pokémon adicionado", color = c.tinta)
            }
        }
        Voltar(estado)
        }
    }
}

@Composable
private fun Opcao(texto: String, selecionado: Boolean, cor: Color, onClick: () -> Unit) {
    val forma = RoundedCornerShape(999.dp)
    var m = Modifier.clip(forma).clickable(onClick = onClick)
    m = if (selecionado) m.background(cor) else m.border(1.dp, cor, forma)
    Text(
        texto, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
        color = if (selecionado) Color.White else LocalCores.current.tinta,
        modifier = m.padding(horizontal = 12.dp, vertical = 6.dp),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TelaAdicionar(estado: PainelEstado) {
    val app = LocalContext.current.app
    val c = LocalCores.current
    val lista by app.repo.lista.collectAsState()
    var nome by remember { mutableStateOf("") }
    var dex by remember { mutableStateOf("") }
    var tipo1 by remember { mutableStateOf<String?>(null) }
    var tipo2 by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf(HERDAR) }
    var evoluiDe by remember { mutableStateOf("") }
    var erro by remember { mutableStateOf<String?>(null) }

    Cabecalho("Adicionar Pokémon", null, null)
    Corpo {
        OutlinedTextField(nome, { nome = it; erro = null }, label = { Text("Nome (em inglês, como no jogo)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(
            dex, { dex = it.filter(Char::isDigit).take(5); erro = null }, label = { Text("Número na Pokédex") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth(),
        )
        Text("Tipo 1", color = c.mudo, fontSize = 13.sp)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            TIPOS.keys.forEach { t -> SeloTipo(t, tipo1 == t) { tipo1 = t; if (tipo2 == t) tipo2 = null } }
        }
        Text("Tipo 2 (opcional)", color = c.mudo, fontSize = 13.sp)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Opcao("Nenhum", tipo2 == null, c.nenhum) { tipo2 = null }
            TIPOS.keys.filter { it != tipo1 }.forEach { t -> SeloTipo(t, tipo2 == t) { tipo2 = t } }
        }
        OutlinedTextField(evoluiDe, { evoluiDe = it }, label = { Text("Evolui de (opcional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        val exato = lista.any { it.nome == evoluiDe }
        if (evoluiDe.isNotBlank() && !exato) {
            val sugestoes = remember(evoluiDe, lista) { Busca.buscar(evoluiDe, lista, 6) }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                sugestoes.forEach { s -> Opcao(s.nome, false, c.corStatus(s.status)) { evoluiDe = s.nome } }
            }
        }
        Text("Status", color = c.mudo, fontSize = 13.sp)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Opcao("Herdar de quem evolui", status == HERDAR, c.vermelho) { status = HERDAR }
            Opcao("Batalha", status == "Batalha", c.batalha) { status = "Batalha" }
            Opcao("Exp", status == "Exp", c.exp) { status = "Exp" }
            Opcao("Sem marcação", status == SEM_MARCACAO, c.nenhum) { status = SEM_MARCACAO }
        }
        erro?.let { Text(it, color = c.vermelho, fontWeight = FontWeight.SemiBold) }
        Button(
            onClick = {
                val n = nome.trim()
                val numero = dex.toIntOrNull()
                val origem = evoluiDe.trim().ifBlank { null }
                erro = when {
                    n.isEmpty() -> "Digite o nome."
                    lista.any { Busca.normalizar(it.nome) == Busca.normalizar(n) && !it.novo } -> "Esse Pokémon já existe. Use a busca e toque em Editar."
                    numero == null || numero <= 0 -> "Digite o número da Pokédex."
                    tipo1 == null -> "Escolha o tipo 1."
                    origem != null && lista.none { it.nome == origem } -> "\"Evolui de\" não encontrado. Toque numa sugestão."
                    else -> null
                }
                if (erro == null) {
                    app.repo.edicoes.adicionar(NovoPokemon(n, numero!!, tipo1, tipo2, status, origem))
                    estado.abrirCom(n)
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = c.vermelho, contentColor = Color.White),
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Salvar") }
        Voltar(estado)
    }
}

@Composable
fun TelaAlteracoes(estado: PainelEstado) {
    val ctx = LocalContext.current
    val app = ctx.app
    val c = LocalCores.current
    val ed by app.repo.edicoes.edicoes.collectAsState()
    var copiado by remember { mutableStateOf(false) }
    Cabecalho("Minhas alterações", "${ed.total}", null)
    Corpo {
        if (ed.total == 0) {
            Vazio("Nenhuma alteração ainda. Use \"Editar\" no resultado ou \"Adicionar Pokémon\".")
        }
        ed.status.toSortedMap().forEach { (nome, st) ->
            LinhaAlteracao("$nome → ${rotulo(st.takeIf { it != SEM_MARCACAO })}", c.corStatus(st)) {
                app.repo.edicoes.desfazerStatus(nome)
            }
        }
        ed.novos.forEach { n ->
            val st = when (n.status) { HERDAR -> "herda de ${n.evoluiDe ?: "—"}"; SEM_MARCACAO -> "sem marcação"; else -> n.status }
            LinhaAlteracao("+ ${n.nome} (#${n.dex}, $st)", c.corStatus(n.status)) { app.repo.edicoes.removerNovo(n.nome) }
        }
        if (ed.total > 0) {
            Button(
                onClick = {
                    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("Alterações Batalha ou Exp", app.repo.edicoes.exportar()))
                    copiado = true
                },
                colors = ButtonDefaults.buttonColors(containerColor = c.vermelho, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Exportar (copiar)") }
            if (copiado) {
                Text(
                    "Copiado! Cole no Claude Code e peça: \"aplique estas alterações no pokemon.json\". " +
                        "Depois que virar permanente, você pode desfazer aqui.",
                    color = c.mudo, fontSize = 13.sp,
                )
            }
        }
        Voltar(estado)
    }
}

@Composable
private fun LinhaAlteracao(texto: String, cor: Color, onDesfazer: () -> Unit) {
    val c = LocalCores.current
    val forma = RoundedCornerShape(12.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(forma)
            .background(c.cartao)
            .border(1.dp, c.linha, forma)
            .padding(start = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Spacer(Modifier.size(10.dp).clip(RoundedCornerShape(999.dp)).background(cor))
        Spacer(Modifier.size(10.dp))
        Text(texto, color = c.tinta, modifier = Modifier.weight(1f))
        TextButton(onClick = onDesfazer) { Text("desfazer", color = c.vermelho) }
    }
}

@Composable
fun TelaModos(estado: PainelEstado) {
    val app = LocalContext.current.app
    val c = LocalCores.current
    val modos by app.repo.modos.modos.collectAsState()
    Cabecalho("Minhas batalhas", null, null)
    Corpo {
        Text("Quais batalhas te interessam?", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = c.tinta)
        Text(
            "O Pokémon fica BATALHA se for útil em pelo menos uma das marcadas. " +
                "Se só for útil nas outras, fica EXP e mostra onde ele é útil.",
            color = c.mudo, fontSize = 13.sp,
        )
        Modos.TODOS.forEach { m ->
            val marcado = m in modos
            val forma = RoundedCornerShape(12.dp)
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(forma)
                    .background(if (marcado) c.batalha.copy(alpha = 0.12f) else c.cartao)
                    .border(1.dp, if (marcado) c.batalha else c.linha, forma)
                    .clickable { app.repo.modos.alternar(m) }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(if (marcado) "☑" else "☐", fontSize = 22.sp, color = if (marcado) c.batalha else c.mudo)
                Spacer(Modifier.size(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(Modos.NOME[m] ?: m, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = c.tinta)
                    Text(Modos.DESCRICAO[m] ?: "", fontSize = 13.sp, color = c.mudo)
                }
            }
        }
        if (modos.isEmpty()) Text("Nenhuma marcada: todos vão aparecer como EXP.", color = c.vermelho, fontSize = 13.sp)
        Voltar(estado)
    }
}
