package com.batalhaouexp.app.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

enum class Tela { BUSCA, EDITAR, ADICIONAR, ALTERACOES, MODOS }

/** Estado do painel. Fica vivo enquanto o serviço roda, então a busca não se perde ao fechar/abrir. */
class PainelEstado {
    var tela by mutableStateOf(Tela.BUSCA)
    var consulta by mutableStateOf(TextFieldValue(""))
    var selecionado by mutableIntStateOf(0)
    var editando by mutableStateOf<String?>(null)
    /** Incrementar para pedir foco no campo de busca (e abrir o teclado). */
    var pedidoDeFoco by mutableIntStateOf(0)
    /** Modo compacto da janela flutuante (só a barra de busca). Lembrado entre aberturas. */
    var compacto by mutableStateOf(false)
    /** Mostrar o veredito da versão Sombrosa (marcado à mão ou detectado na leitura da tela). */
    var sombroso by mutableStateOf(false)
    /** Modo câmera: tocar na bolinha já lê a tela. Lembrado entre aberturas. */
    var escanearAuto by mutableStateOf(false)
    /** Mensagem curta mostrada no painel (ex.: resultado da leitura da tela). */
    var aviso by mutableStateOf<String?>(null)

    /** Usado também pela fase 2 (ler tela) para abrir direto num resultado. */
    fun abrirCom(nome: String) {
        consulta = TextFieldValue(nome, TextRange(nome.length))
        selecionado = 0
        tela = Tela.BUSCA
    }

    /** Busca vazia, pronta para digitar outro nome. */
    fun limpar() {
        abrirCom("")
        aviso = null
        sombroso = false
    }

    /** Volta para a busca. Retorna false se já estava na busca. */
    fun voltar(): Boolean {
        if (tela == Tela.BUSCA) return false
        tela = Tela.BUSCA
        return true
    }
}
