package dev.leo.phrasalverb.tela

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.requestFocusOnHierarchyActive
import androidx.wear.compose.foundation.rotary.RotaryScrollableDefaults
import androidx.wear.compose.foundation.rotary.rotaryScrollable
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import dev.leo.phrasalverb.R
import dev.leo.phrasalverb.dados.Cartao

const val TAG_ROLAGEM = "rolagem"

@Composable
fun TelaDoApp(
    tela: Tela,
    aoSei: () -> Unit,
    aoNaoSei: () -> Unit,
    aoErrei: () -> Unit,
    aoProximo: () -> Unit,
    aoFechar: () -> Unit,
) {
    when (tela) {
        Tela.Carregando -> Spacer(Modifier.fillMaxSize().background(Cores.Fundo))
        is Tela.Pergunta -> key(tela.cartao.id, tela.faltam) {
            TelaPergunta(tela, aoSei, aoNaoSei)
        }
        is Tela.Resposta -> TelaResposta(tela, aoErrei, aoProximo)
        is Tela.Fim -> TelaFim(tela, aoFechar)
    }
}

@Composable
private fun TelaPergunta(tela: Tela.Pergunta, aoSei: () -> Unit, aoNaoSei: () -> Unit) = Moldura {
    val cartao = tela.cartao
    Texto(
        pluralStringResource(R.plurals.faltam, tela.faltam, tela.faltam),
        12.sp, cor = Cores.TextoSecundario,
    )
    val tamanho = when (maxOf(cartao.verbo.length, cartao.particula.length)) {
        in 0..7 -> if (telaPequena()) 29.sp else 35.sp
        in 8..9 -> if (telaPequena()) 27.sp else 30.sp
        else -> if (telaPequena()) 25.sp else 27.sp
    }
    Texto(cartao.nome("\n"), tamanho, entrelinha = 0.88f, negrito = true)
    Texto(ingles(cartao.frase), 13.sp, larguraMaxima = 162.dp)
    val larguraDupla = if (telaPequena()) 62.dp else 68.dp
    Botoes {
        Botao(stringResource(R.string.nao_sei), larguraDupla, principal = false, aoTocar = aoNaoSei)
        Botao(stringResource(R.string.sei), larguraDupla, principal = true, aoTocar = aoSei)
    }
}

@Composable
private fun TelaResposta(tela: Tela.Resposta, aoErrei: () -> Unit, aoProximo: () -> Unit) = Moldura {
    Texto(tela.cartao.nome(" "), 15.sp, negrito = true)
    val tamanho = when {
        !telaPequena() -> 22.sp
        tela.cartao.sentido.length > 16 -> 17.sp
        else -> 19.sp
    }
    Texto(tela.cartao.sentido, tamanho, entrelinha = 1.1f, negrito = true, larguraMaxima = 176.dp)
    Texto(tela.cartao.traducao, 13.sp, larguraMaxima = if (telaPequena()) 160.dp else 168.dp)
    Texto(
        if (tela.voltaEmDias <= 0) stringResource(R.string.volta_hoje)
        else pluralStringResource(R.plurals.volta_em_dias, tela.voltaEmDias, tela.voltaEmDias),
        12.sp, cor = Cores.TextoSecundario,
    )
    Botoes {
        if (tela.acertou) {
            Botao(stringResource(R.string.errei), 58.dp, principal = false, aoTocar = aoErrei)
        }
        Botao(stringResource(R.string.proximo), 78.dp, principal = true, aoTocar = aoProximo)
    }
}

@Composable
private fun TelaFim(tela: Tela.Fim, aoFechar: () -> Unit) = Moldura {
    Texto(stringResource(R.string.fim_titulo), 24.sp, entrelinha = 1.05f, negrito = true)
    Texto(
        if (tela.diasAteProximo <= 1) stringResource(R.string.proximo_amanha)
        else pluralStringResource(R.plurals.proximo_em_dias, tela.diasAteProximo, tela.diasAteProximo),
        13.sp, cor = Cores.TextoSecundario, larguraMaxima = 150.dp,
    )
    Botoes { Botao(stringResource(R.string.fechar), 96.dp, principal = true, aoTocar = aoFechar) }
}

/** Centraliza o conteúdo; quando ele não cabe (fonte grande), a tela rola pelo toque ou pela borda. */
@Composable
private fun Moldura(conteudo: @Composable ColumnScope.() -> Unit) {
    val rolagem = rememberScrollState()
    val foco = remember { FocusRequester() }
    // Com letra grande a tela rola; a margem evita que a borda redonda corte os botões no fim.
    val margem = when {
        LocalDensity.current.fontScale > 1.1f -> PaddingValues(top = 20.dp, bottom = 36.dp)
        telaPequena() -> PaddingValues(top = 7.dp, bottom = 12.dp)
        else -> PaddingValues(top = 10.dp, bottom = 14.dp)
    }
    val espaco = if (telaPequena()) 3.dp else 4.dp
    ScreenScaffold(
        scrollState = rolagem,
        modifier = Modifier.background(Cores.Fundo),
        contentPadding = PaddingValues(0.dp),
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(TAG_ROLAGEM)
                    .requestFocusOnHierarchyActive()
                    .rotaryScrollable(RotaryScrollableDefaults.behavior(rolagem), foco)
                    .verticalScroll(rolagem)
                    .heightIn(min = maxHeight)
                    .padding(margem),
                verticalArrangement = Arrangement.spacedBy(espaco, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
                content = conteudo,
            )
        }
    }
}

/** Relógios de 40 mm têm cerca de 206 dp; os de 44 mm, 225 dp. */
@Composable
private fun telaPequena() = LocalConfiguration.current.screenHeightDp < 216

@Composable
private fun Botoes(conteudo: @Composable () -> Unit) = Row(
    modifier = Modifier.padding(top = 2.dp),
    horizontalArrangement = Arrangement.spacedBy(6.dp),
    verticalAlignment = Alignment.CenterVertically,
) { conteudo() }

@Composable
private fun Botao(rotulo: String, largura: Dp, principal: Boolean, aoTocar: () -> Unit) = Button(
    onClick = aoTocar,
    modifier = Modifier.widthIn(min = largura).height(48.dp),
    colors = ButtonDefaults.buttonColors(
        containerColor = if (principal) Cores.Verde else Cores.BotaoSecundario,
        contentColor = if (principal) Cores.SobreVerde else Cores.Texto,
    ),
    contentPadding = PaddingValues(horizontal = 6.dp),
) {
    Texto(
        rotulo, 14.sp,
        cor = if (principal) Cores.SobreVerde else Cores.Texto,
        negrito = true,
        modifier = Modifier.weight(1f),
    )
}

@Composable
private fun Texto(
    texto: String,
    tamanho: TextUnit,
    modifier: Modifier = Modifier,
    entrelinha: Float = 1.2f,
    cor: Color = Cores.Texto,
    negrito: Boolean = false,
    larguraMaxima: Dp = Dp.Unspecified,
) = Texto(AnnotatedString(texto), tamanho, modifier, entrelinha, cor, negrito, larguraMaxima)

@Composable
private fun Texto(
    texto: AnnotatedString,
    tamanho: TextUnit,
    modifier: Modifier = Modifier,
    entrelinha: Float = 1.2f,
    cor: Color = Cores.Texto,
    negrito: Boolean = false,
    larguraMaxima: Dp = Dp.Unspecified,
) = Text(
    text = texto,
    modifier = modifier.widthIn(max = larguraMaxima),
    color = cor,
    textAlign = TextAlign.Center,
    style = TextStyle(
        fontFamily = Bricolage,
        fontWeight = if (negrito) FontWeight.Bold else FontWeight.Medium,
        fontSize = tamanho,
        lineHeight = tamanho * entrelinha,
        lineBreak = LineBreak.Heading,
    ),
)

/** Marca o texto como inglês, para o TalkBack usar a voz certa. */
private fun ingles(texto: String) = buildAnnotatedString {
    withStyle(SpanStyle(localeList = LocaleList("en-US"))) { append(texto) }
}

private fun Cartao.nome(separador: String) = buildAnnotatedString {
    withStyle(SpanStyle(localeList = LocaleList("en-US"))) {
        append(verbo)
        append(separador)
        withStyle(SpanStyle(color = Cores.Verde)) { append(particula) }
    }
}
