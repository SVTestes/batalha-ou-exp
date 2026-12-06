package com.batalhaouexp.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Cores do protótipo (referencia/prototipo-web.html). */
@Immutable
data class Cores(
    val vermelho: Color = Color(0xFFE3350D),
    val vermelhoEscuro: Color = Color(0xFFB8270A),
    val fundo: Color,
    val cartao: Color,
    val tinta: Color,
    val mudo: Color,
    val linha: Color,
    val batalha: Color = Color(0xFF18A058),
    val exp: Color = Color(0xFFE8A317),
    val expTexto: Color = Color(0xFF2A1D00),
    val nenhum: Color,
    val visor: Color = Color(0xFF1D2B22),
    val visorTexto: Color = Color(0xFF9FF2B8),
    val visorDica: Color = Color(0xFF5E8F6C),
)

private val claro = Cores(
    fundo = Color(0xFFF4F1EE), cartao = Color.White, tinta = Color(0xFF141414),
    mudo = Color(0xFF5F5A55), linha = Color(0xFFE2DDD8), nenhum = Color(0xFF8A8580),
)
private val escuro = Cores(
    fundo = Color(0xFF141414), cartao = Color(0xFF1F1F1F), tinta = Color(0xFFF2F2F2),
    mudo = Color(0xFFA8A39E), linha = Color(0xFF333333), nenhum = Color(0xFF777777),
)

val LocalCores = staticCompositionLocalOf { claro }

@Composable
fun Tema(conteudo: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val c = if (dark) escuro else claro
    val esquema = if (dark) {
        darkColorScheme(primary = c.vermelho, background = c.fundo, surface = c.cartao, onSurface = c.tinta)
    } else {
        lightColorScheme(primary = c.vermelho, background = c.fundo, surface = c.cartao, onSurface = c.tinta)
    }
    CompositionLocalProvider(LocalCores provides c) {
        MaterialTheme(colorScheme = esquema, content = conteudo)
    }
}

/** Tipos traduzidos para português, com a cor do protótipo. */
val TIPOS: Map<String, Pair<String, Color>> = mapOf(
    "Normal" to ("Normal" to Color(0xFF9A9A7A)),
    "Fire" to ("Fogo" to Color(0xFFE8672C)),
    "Water" to ("Água" to Color(0xFF3D7FE0)),
    "Grass" to ("Planta" to Color(0xFF4EA43A)),
    "Electric" to ("Elétrico" to Color(0xFFE0B400)),
    "Ice" to ("Gelo" to Color(0xFF4FBFC0)),
    "Fighting" to ("Lutador" to Color(0xFFB8352B)),
    "Poison" to ("Venenoso" to Color(0xFF9140A8)),
    "Ground" to ("Terrestre" to Color(0xFFC79A48)),
    "Flying" to ("Voador" to Color(0xFF7F8FD6)),
    "Psychic" to ("Psíquico" to Color(0xFFE2477B)),
    "Bug" to ("Inseto" to Color(0xFF8FA31E)),
    "Rock" to ("Pedra" to Color(0xFFA78D3B)),
    "Ghost" to ("Fantasma" to Color(0xFF6150A0)),
    "Dragon" to ("Dragão" to Color(0xFF5B3FE0)),
    "Dark" to ("Sombrio" to Color(0xFF5A4638)),
    "Steel" to ("Aço" to Color(0xFF8C95A8)),
    "Fairy" to ("Fada" to Color(0xFFD76FB0)),
)

fun rotulo(status: String?) = when (status) {
    "Batalha" -> "BATALHA"
    "Exp" -> "EXP"
    else -> "—"
}

fun Cores.corStatus(status: String?) = when (status) {
    "Batalha" -> batalha
    "Exp" -> exp
    else -> nenhum
}
