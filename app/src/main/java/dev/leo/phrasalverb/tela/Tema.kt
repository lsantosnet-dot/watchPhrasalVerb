package dev.leo.phrasalverb.tela

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.compose.material3.MaterialTheme
import dev.leo.phrasalverb.R

object Cores {
    val Fundo = Color(0xFF000000)
    val Texto = Color(0xFFF6F4FB)
    val TextoSecundario = Color(0xFFB8B2CC)
    val Verde = Color(0xFF6BE8B4)
    val SobreVerde = Color(0xFF062116)
    val BotaoSecundario = Color(0xFF25213A)
}

val Bricolage = FontFamily(
    Font(R.font.bricolage_medium, FontWeight.Medium),
    Font(R.font.bricolage_bold, FontWeight.Bold),
)

private val esquema = ColorScheme(
    primary = Cores.Verde,
    onPrimary = Cores.SobreVerde,
    surfaceContainer = Cores.BotaoSecundario,
    onSurface = Cores.Texto,
    onSurfaceVariant = Cores.TextoSecundario,
    background = Cores.Fundo,
    onBackground = Cores.Texto,
)

@Composable
fun TemaDoApp(conteudo: @Composable () -> Unit) =
    MaterialTheme(colorScheme = esquema, content = conteudo)
