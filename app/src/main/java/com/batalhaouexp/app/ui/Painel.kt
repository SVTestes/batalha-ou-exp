package com.batalhaouexp.app.ui

import androidx.compose.foundation.background
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.batalhaouexp.app.BuildConfig
import com.batalhaouexp.app.app
import com.batalhaouexp.app.data.Busca
import com.batalhaouexp.app.data.Modos
import com.batalhaouexp.app.data.PokemonView
import com.batalhaouexp.app.update.EstadoAtualizacao
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Painel de busca, igual ao referencia/prototipo-web.html.
 * Usado na janela flutuante (onFechar != null) e dentro do app.
 */
@Composable
fun Painel(
    estado: PainelEstado,
    onFechar: (() -> Unit)?,
    modifier: Modifier = Modifier,
    onCompactar: (() -> Unit)? = null,
    onLerTela: (() -> Unit)? = null,
    extraTopo: @Composable () -> Unit = {},
) {
    val c = LocalCores.current
    Column(modifier.background(c.fundo)) {
        when (estado.tela) {
            Tela.BUSCA -> TelaBusca(estado, onFechar, onCompactar, onLerTela, extraTopo)
            Tela.EDITAR -> TelaEditar(estado)
            Tela.ADICIONAR -> TelaAdicionar(estado)
            Tela.ALTERACOES -> TelaAlteracoes(estado)
            Tela.MODOS -> TelaModos(estado)
        }
    }
}

@Composable
fun Cabecalho(
    titulo: String,
    direita: String?,
    onFechar: (() -> Unit)?,
    onCompactar: (() -> Unit)? = null,
    onLerTela: (() -> Unit)? = null,
    cameraAtiva: Boolean = false,
    conteudo: @Composable () -> Unit = {},
) {
    val c = LocalCores.current
    Column(
        Modifier
            .fillMaxWidth()
            .background(c.vermelho)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Brush.radialGradient(listOf(Color(0xFFBFE9FF), Color(0xFF2A9FD6), Color(0xFF0B5C86))))
                    .border(3.dp, Color.White, CircleShape)
            )
            Spacer(Modifier.width(10.dp))
            Text(titulo, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.weight(1f))
            if (direita != null) Text(direita, color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp)
            if (onLerTela != null) {
                BotaoCamera(cameraAtiva, 32.dp, 15, onLerTela, Modifier.padding(start = 8.dp))
            }
            if (onCompactar != null) {
                Text(
                    "▭ Compacto", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(999.dp))
                        .clickable(onClick = onCompactar)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
            if (onFechar != null) {
                Box(
                    Modifier
                        .padding(start = 8.dp)
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onFechar),
                    contentAlignment = Alignment.Center,
                ) { Text("×", color = Color.White, fontSize = 24.sp) }
            }
        }
        conteudo()
    }
}

@Composable
private fun TelaBusca(
    estado: PainelEstado,
    onFechar: (() -> Unit)?,
    onCompactar: (() -> Unit)?,
    onLerTela: (() -> Unit)?,
    extraTopo: @Composable () -> Unit,
) {
    val ctx = LocalContext.current
    val app = ctx.app
    val c = LocalCores.current
    val lista by app.repo.lista.collectAsState()
    val edicoes by app.repo.edicoes.edicoes.collectAsState()
    val dados by app.repo.dados.collectAsState()
    val atualizacao by app.atualizador.estado.collectAsState()
    val texto = estado.consulta.text
    val resultados = remember(texto, lista, estado.sombroso) { comSombroso(Busca.buscar(texto, lista), estado.sombroso) }
    val sel = estado.selecionado.coerceIn(0, (resultados.size - 1).coerceAtLeast(0))

    Cabecalho("Batalha ou Exp", if (onFechar == null) "${lista.size} Pokémon" else null, onFechar, onCompactar, onLerTela, estado.escanearAuto) {
        Spacer(Modifier.size(8.dp))
        CampoBusca(estado)
    }
    LazyColumn(
        Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        item { FaixaAtualizacao(atualizacao) { app.escopo.launch { app.atualizador.baixarEInstalar() } } }
        item { extraTopo() }
        estado.aviso?.let { aviso -> item { Aviso(aviso, LocalCores.current.mudo) } }
        when {
            texto.isBlank() -> item { Vazio("Digite parte do nome do Pokémon.") }
            resultados.isEmpty() -> item { Vazio("Nada encontrado para “${texto.trim()}”.") }
            else -> {
                item {
                    CartaoResultado(
                        resultados[sel],
                        onSombroso = { estado.sombroso = !estado.sombroso },
                        onEditar = { estado.editando = resultados[sel].nome; estado.tela = Tela.EDITAR },
                        onDesfazer = {
                            val p = resultados[sel]
                            if (p.novo && !p.alterado) app.repo.edicoes.removerNovo(p.nome) else app.repo.edicoes.desfazerStatus(p.nome)
                        },
                    )
                    Spacer(Modifier.size(6.dp))
                }
                itemsIndexed(resultados) { j, p ->
                    if (j != sel) LinhaResultado(p) { estado.selecionado = j }
                }
            }
        }
        item { Legenda() }
        item {
            val modos by app.repo.modos.modos.collectAsState()
            OutlinedButton(onClick = { estado.tela = Tela.MODOS }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                val quais = if (modos.size == Modos.TODOS.size) "todas" else if (modos.isEmpty()) "nenhuma" else Modos.nomes(modos, curto = true)
                Text("Minhas batalhas: $quais", color = c.tinta, fontSize = 13.sp)
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { estado.tela = Tela.ADICIONAR }, modifier = Modifier.weight(1f)) {
                    Text("+ Adicionar Pokémon", color = c.tinta, fontSize = 13.sp)
                }
                OutlinedButton(onClick = { estado.tela = Tela.ALTERACOES }, modifier = Modifier.weight(1f)) {
                    Text("Minhas alterações (${edicoes.total})", color = c.tinta, fontSize = 13.sp)
                }
            }
        }
        item {
            Text(
                "App ${BuildConfig.VERSION_NAME} · dados v${dados?.versao ?: "-"}",
                color = c.mudo, fontSize = 12.sp, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )
        }
    }
}

@Composable
private fun CampoBusca(estado: PainelEstado, modifier: Modifier = Modifier, compacto: Boolean = false) {
    val c = LocalCores.current
    val foco = remember { FocusRequester() }
    val teclado = LocalSoftwareKeyboardController.current
    LaunchedEffect(estado.pedidoDeFoco) {
        if (estado.pedidoDeFoco > 0) {
            delay(150)
            runCatching { foco.requestFocus() }
            teclado?.show()
        }
    }
    val forma = RoundedCornerShape(12.dp)
    val tamanhoFonte = if (compacto) 16.sp else 18.sp
    val vertical = if (compacto) 8.dp else 12.dp
    Box(
        modifier
            .fillMaxWidth()
            .clip(forma)
            .background(c.visor)
            .border(3.dp, Color(0xFF1A1A1A), forma)
    ) {
        BasicTextField(
            value = estado.consulta,
            onValueChange = { estado.consulta = it; estado.selecionado = 0; estado.aviso = null },
            singleLine = true,
            textStyle = TextStyle(color = c.visorTexto, fontSize = tamanhoFonte, fontWeight = FontWeight.SemiBold),
            cursorBrush = SolidColor(c.visorTexto),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                autoCorrectEnabled = false,
                imeAction = ImeAction.Search,
            ),
            keyboardActions = KeyboardActions(onSearch = { teclado?.hide() }),
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(foco)
                .padding(start = 14.dp, end = 48.dp, top = vertical, bottom = vertical),
            decorationBox = { campo ->
                Box {
                    if (estado.consulta.text.isEmpty()) {
                        Text("Digite o nome… ex: gastly", color = c.visorDica, fontSize = tamanhoFonte, fontWeight = FontWeight.SemiBold)
                    }
                    campo()
                }
            },
        )
        if (estado.consulta.text.isNotEmpty()) {
            Box(
                Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 6.dp)
                    .size(if (compacto) 32.dp else 36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                        estado.consulta = estado.consulta.copy(text = "")
                        estado.selecionado = 0
                        runCatching { foco.requestFocus() }
                        teclado?.show()
                    },
                contentAlignment = Alignment.Center,
            ) { Text("×", color = c.visorTexto, fontSize = 22.sp) }
        }
    }
}

@Composable
fun Vazio(texto: String) {
    Text(
        texto, color = LocalCores.current.mudo, textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp, horizontal = 4.dp),
    )
}

private fun porque(p: PokemonView): String = when {
    p.alterado -> "Alterado por você"
    p.status == null -> "Sem marcação"
    p.via != null -> "Família de ${p.via}"
    p.novo -> "Adicionado por você"
    p.porModos && p.status == "Batalha" -> "Útil nas suas batalhas"
    p.porModos && p.usos.isNotEmpty() -> "Fora das suas batalhas"
    p.porModos -> "Sem uso em batalha"
    else -> "Marcado na planilha"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CartaoResultado(p: PokemonView, onSombroso: () -> Unit, onEditar: () -> Unit, onDesfazer: () -> Unit) {
    val c = LocalCores.current
    val forma = RoundedCornerShape(16.dp)
    val frente = if (p.status == "Exp") c.expTexto else Color.White
    Column(
        Modifier
            .fillMaxWidth()
            .clip(forma)
            .background(c.cartao)
            .border(1.dp, c.linha, forma)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .background(c.corStatus(p.status))
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(rotulo(p.status), color = frente, fontWeight = FontWeight.Bold, fontSize = 40.sp, lineHeight = 42.sp)
            Spacer(Modifier.weight(1f).width(12.dp))
            Text(porque(p), color = frente.copy(alpha = 0.95f), fontSize = 14.sp, textAlign = TextAlign.End)
        }
        Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 10.dp)) {
            FlowRow(verticalArrangement = Arrangement.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(p.nome, fontWeight = FontWeight.Bold, fontSize = 24.sp, color = c.tinta, lineHeight = 26.sp)
                Text("#${p.pokemon.dex.toInt()}", color = c.mudo, fontSize = 14.sp, modifier = Modifier.padding(top = 8.dp))
            }
            if (p.alterado || p.novo) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                    Text(
                        if (p.alterado) "alterado por você" else "adicionado por você",
                        fontSize = 12.sp, color = c.mudo,
                        modifier = Modifier
                            .border(1.dp, c.linha, RoundedCornerShape(999.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                    TextButton(onClick = onDesfazer) { Text("desfazer", fontSize = 13.sp, color = c.vermelho) }
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 8.dp)) {
                listOfNotNull(p.pokemon.tipo1, p.pokemon.tipo2).forEach { SeloTipo(it) }
                BotaoSombroso(p.sombroso, onSombroso)
            }
            if (p.usos.isNotEmpty()) Meta("Útil em", Modos.nomes(p.usos))
            p.pokemon.nota?.let {
                Text(it, color = c.mudo, fontSize = 13.sp, lineHeight = 17.sp, modifier = Modifier.padding(top = 2.dp, bottom = 4.dp))
            }
            Meta("Evolui", p.pokemon.evolucao ?: "Não evolui ou forma final")
            Meta("Total base", p.pokemon.totalBase?.toString() ?: "—")
            Button(
                onClick = onEditar,
                colors = ButtonDefaults.buttonColors(containerColor = c.vermelho, contentColor = Color.White),
                modifier = Modifier.padding(top = 8.dp),
            ) { Text("Editar") }
        }
    }
}

@Composable
fun SeloTipo(tipo: String, selecionado: Boolean = true, onClick: (() -> Unit)? = null) {
    val (nome, cor) = TIPOS[tipo] ?: (tipo to Color(0xFF888888))
    val forma = RoundedCornerShape(999.dp)
    var m = Modifier.clip(forma)
    if (onClick != null) m = m.clickable(onClick = onClick)
    m = if (selecionado) m.background(cor) else m.border(1.dp, cor, forma)
    Text(
        nome, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
        color = if (selecionado) Color.White else LocalCores.current.tinta,
        modifier = m.padding(horizontal = 10.dp, vertical = 3.dp),
    )
}

@Composable
private fun Meta(rotulo: String, valor: String) {
    val c = LocalCores.current
    Row(Modifier.padding(vertical = 1.dp)) {
        Text(rotulo, color = c.mudo, fontSize = 14.sp, modifier = Modifier.width(84.dp))
        Text(valor, color = c.tinta, fontSize = 14.sp, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun LinhaResultado(p: PokemonView, onClick: () -> Unit) {
    val c = LocalCores.current
    val forma = RoundedCornerShape(12.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .clip(forma)
            .background(c.cartao)
            .border(1.dp, c.linha, forma)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(12.dp).clip(CircleShape).background(c.corStatus(p.status)))
        Spacer(Modifier.width(10.dp))
        Text(p.nome + if (p.alterado || p.novo) " ✎" else "", fontWeight = FontWeight.SemiBold, color = c.tinta, modifier = Modifier.weight(1f))
        Text(rotulo(p.status), fontSize = 13.sp, color = c.mudo)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Legenda() {
    val c = LocalCores.current
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.padding(top = 10.dp, start = 2.dp),
    ) {
        listOf(c.batalha to "Evoluir pra batalha", c.exp to "Evoluir só pra exp", c.nenhum to "Sem marcação")
            .forEach { (cor, txt) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(cor))
                    Spacer(Modifier.width(5.dp))
                    Text(txt, fontSize = 13.sp, color = c.mudo)
                }
            }
    }
}

@Composable
private fun FaixaAtualizacao(estado: EstadoAtualizacao, onAtualizar: () -> Unit) {
    val c = LocalCores.current
    if (estado is EstadoAtualizacao.Nada) return
    val forma = RoundedCornerShape(12.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 6.dp)
            .clip(forma)
            .background(c.visor)
            .padding(12.dp)
    ) {
        when (estado) {
            is EstadoAtualizacao.Disponivel -> LinhaAtualizar("Nova versão disponível (${estado.versao.versionName})", "Atualizar", onAtualizar)
            is EstadoAtualizacao.Erro -> LinhaAtualizar(estado.mensagem, "Tentar de novo", onAtualizar)
            is EstadoAtualizacao.PrecisaPermissao -> LinhaAtualizar(
                "Ative \"Permitir desta fonte\" na tela que abriu, volte e toque em Atualizar.", "Atualizar", onAtualizar,
            )
            is EstadoAtualizacao.Baixando -> {
                Text("Baixando atualização… ${(estado.progresso * 100).toInt()}%", color = c.visorTexto, fontSize = 14.sp)
                Spacer(Modifier.size(8.dp))
                LinearProgressIndicator(progress = { estado.progresso }, modifier = Modifier.fillMaxWidth(), color = c.visorTexto)
            }
            EstadoAtualizacao.Nada -> Unit
        }
    }
}

@Composable
private fun LinhaAtualizar(texto: String, botao: String, onClick: () -> Unit) {
    val c = LocalCores.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(texto, color = c.visorTexto, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        Button(onClick = onClick, colors = ButtonDefaults.buttonColors(containerColor = c.batalha, contentColor = Color.White)) {
            Text(botao)
        }
    }
}

/**
 * Painel flutuante. Normal: fundo escurecido + painel no topo (~60% da altura), tocar fora fecha.
 * Compacto: só a barra de busca e o veredito pequeno, sem cobrir o jogo.
 */
@Composable
fun PainelFlutuante(
    estado: PainelEstado,
    alturaMaxima: Dp,
    onFechar: () -> Unit,
    onMudarModo: (compacto: Boolean) -> Unit,
    onLerTela: () -> Unit,
) {
    if (estado.compacto && estado.tela == Tela.BUSCA) {
        PainelCompacto(estado, onExpandir = { onMudarModo(false) }, onLerTela = onLerTela)
        return
    }
    val semEfeito = remember { MutableInteractionSource() }
    val semEfeito2 = remember { MutableInteractionSource() }
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.35f))
            .clickable(interactionSource = semEfeito, indication = null, onClick = onFechar)
    ) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.ime)) {
            Painel(
                estado, onFechar,
                onCompactar = { onMudarModo(true) },
                onLerTela = onLerTela,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = alturaMaxima)
                    .weight(1f, fill = false)
                    .clip(RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp))
                    .clickable(interactionSource = semEfeito2, indication = null) { },
            )
        }
    }
}

/** Modo compacto: barra de busca + veredito pequeno + outras opções em uma linha. */
@Composable
private fun PainelCompacto(estado: PainelEstado, onExpandir: () -> Unit, onLerTela: () -> Unit) {
    val app = LocalContext.current.app
    val c = LocalCores.current
    val lista by app.repo.lista.collectAsState()
    val texto = estado.consulta.text
    val resultados = remember(texto, lista, estado.sombroso) { comSombroso(Busca.buscar(texto, lista, 6), estado.sombroso) }
    val sel = estado.selecionado.coerceIn(0, (resultados.size - 1).coerceAtLeast(0))
    Column(
        Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(c.vermelho)
            .padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CampoBusca(estado, Modifier.weight(1f), compacto = true)
            BotaoCamera(estado.escanearAuto, 36.dp, 18, onLerTela, Modifier.padding(start = 6.dp))
            Box(
                Modifier
                    .padding(start = 6.dp)
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onExpandir),
                contentAlignment = Alignment.Center,
            ) { Text("⤢", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold) }
        }
        estado.aviso?.let { Aviso(it, Color.White) }
        when {
            texto.isBlank() -> Unit
            resultados.isEmpty() -> Text(
                "Nada encontrado", color = Color.White, fontSize = 13.sp,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
            else -> {
                val p = resultados[sel]
                val frente = if (p.status == "Exp") c.expTexto else Color.White
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(c.corStatus(p.status))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(rotulo(p.status), color = frente, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            p.nome + if (p.sombroso) " (Sombroso)" else "", color = frente, fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                        if (p.usos.isNotEmpty()) {
                            Text(
                                "útil em: " + Modos.nomes(p.usos, curto = true), color = frente.copy(alpha = 0.9f),
                                fontSize = 11.sp, lineHeight = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    BotaoSombroso(p.sombroso, { estado.sombroso = !estado.sombroso }, compacto = true)
                }
                if (resultados.size > 1) {
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        resultados.forEachIndexed { j, o ->
                            if (j != sel) {
                                Row(
                                    Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(Color.White.copy(alpha = 0.92f))
                                        .clickable { estado.selecionado = j }
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(Modifier.size(9.dp).clip(CircleShape).background(c.corStatus(o.status)))
                                    Spacer(Modifier.width(5.dp))
                                    Text(o.nome, fontSize = 12.sp, color = Color(0xFF141414), maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Aviso(texto: String, cor: Color) {
    Text(texto, color = cor, fontSize = 13.sp, modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 2.dp))
}

/** Botão 📷: liga/desliga o modo câmera. Ligado fica amarelo (tocar na bolinha já lê a tela). */
@Composable
private fun BotaoCamera(ativa: Boolean, tamanho: Dp, fonte: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(tamanho)
            .clip(CircleShape)
            .background(if (ativa) Color(0xFFFFD54F) else Color.Transparent)
            .border(if (ativa) 2.dp else 1.dp, Color.White.copy(alpha = if (ativa) 1f else 0.7f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text("📷", fontSize = fonte.sp) }
}

/** Troca para a versão Sombrosa da busca (ou volta para a normal). */
private fun comSombroso(lista: List<PokemonView>, sombroso: Boolean) =
    if (sombroso) lista.map { it.comoSombroso() } else lista

/** Chip "Sombroso": liga/desliga o veredito da versão Sombrosa. */
@Composable
private fun BotaoSombroso(ativo: Boolean, onClick: () -> Unit, compacto: Boolean = false) {
    val roxo = Color(0xFF7B3FD0)
    val forma = RoundedCornerShape(999.dp)
    Text(
        if (compacto) "🔥" else "🔥 Sombroso",
        fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
        color = if (ativo) Color.White else if (compacto) Color(0xFF141414) else LocalCores.current.tinta,
        modifier = Modifier
            .clip(forma)
            .background(if (ativo) roxo else Color.White.copy(alpha = if (compacto) 0.85f else 0f))
            .border(1.dp, roxo, forma)
            .clickable(onClick = onClick)
            .padding(horizontal = if (compacto) 8.dp else 10.dp, vertical = 3.dp),
    )
}
