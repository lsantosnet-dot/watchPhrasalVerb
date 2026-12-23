package dev.leo.phrasalverb.tela

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import com.github.takahirom.roborazzi.captureRoboImage
import dev.leo.phrasalverb.cartoesReais
import kotlin.math.hypot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.GraphicsMode

/** Telas redondas de 40 mm (438 px) e 44 mm (480 px), a 340 dpi. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TelasTest(private val nome: String, private val dp: Int, private val fonte: Float) {
    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun casos() = listOf(
            arrayOf<Any>("40mm", 206, 1f),
            arrayOf<Any>("44mm", 225, 1f),
            arrayOf<Any>("40mm-fonte-maxima", 206, 1.3f),
        )
    }

    @get:Rule val regra = createComposeRule()
    private var tela by mutableStateOf<Tela>(Tela.Carregando)
    private val toques = mutableListOf<String>()
    private val cartoes = cartoesReais()

    private fun montar() {
        RuntimeEnvironment.setQualifiers("w${dp}dp-h${dp}dp-small-notlong-round-watch-340dpi")
        RuntimeEnvironment.setFontScale(fonte)
        regra.setContent {
            TemaDoApp {
                TelaDoApp(
                    tela, { toques += "sei" }, { toques += "naoSei" }, { toques += "errei" },
                    { toques += "proximo" }, { toques += "fechar" },
                )
            }
        }
    }

    private fun mostrar(nova: Tela) {
        tela = nova
        regra.waitForIdle()
    }

    private fun folhas(no: SemanticsNode): List<SemanticsNode> =
        (if (no.config.contains(SemanticsProperties.Text)) listOf(no) else emptyList()) +
            no.children.flatMap(::folhas)

    /** Problemas da tela atual: rolagem, texto cortado, fora do círculo. */
    private fun problemas(): List<String> {
        val raio = regra.onRoot().fetchSemanticsNode().size.width / 2f
        val rola = regra.onNodeWithTag(TAG_ROLAGEM).fetchSemanticsNode()
            .config[SemanticsProperties.VerticalScrollAxisRange].maxValue() > 0f
        return buildList {
            if (rola) {
                add("rola")
                regra.onNodeWithTag(TAG_ROLAGEM).performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 10_000f) }
                regra.waitForIdle()
            }
            for (no in folhas(regra.onRoot().fetchSemanticsNode())) {
                val rotulo = no.config[SemanticsProperties.Text].joinToString()
                val medidas = mutableListOf<TextLayoutResult>()
                no.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(medidas)
                val m = medidas.firstOrNull() ?: continue
                if (m.hasVisualOverflow) add("cortado: $rotulo")
                val caixa = no.boundsInRoot
                val botao = no.config.contains(SemanticsActions.OnClick)
                if (rola && !botao) continue
                if (botao) {
                    if (caixa.height < 48 * dpPx() - 1) add("botão baixo: $rotulo")
                    val canto = caixa.height / 2 // extremidade em semicírculo
                    val centros = listOf(caixa.left + canto, caixa.right - canto)
                    if (centros.any { hypot(it - raio, caixa.center.y - raio) + canto > raio }) add("botão fora: $rotulo")
                } else for (i in 0 until m.lineCount) {
                    val meio = (m.getLineRight(i) - m.getLineLeft(i)) / 2
                    val y = caixa.top + (m.getLineTop(i) + m.getLineBottom(i)) / 2
                    val meiaAltura = m.layoutInput.style.fontSize.value * fonte * dpPx() * 0.35f
                    val dy = maxOf(kotlin.math.abs(y - raio - meiaAltura), kotlin.math.abs(y - raio + meiaAltura))
                    if (hypot(meio, dy) > raio) add("texto fora: $rotulo")
                }
            }
        }
    }

    private fun dpPx() = 340f / 160f

    @Test fun `os 500 cartoes cabem na tela`() {
        montar()
        val falhas = mutableMapOf<String, MutableList<String>>()
        for (c in cartoes) for (t in listOf(Tela.Pergunta(c, 88), Tela.Resposta(c, true, 35))) {
            mostrar(t)
            for (p in problemas()) falhas.getOrPut("${t::class.simpleName} ${p.substringBefore(':')}") { mutableListOf() } += "${c.id}"
        }
        println("[$nome] " + falhas.map { (k, v) -> "$k=${v.size} ${v.take(12)}" })
        // Rolar é aceitável; cortar ou sair do círculo, não.
        assertTrue(falhas.toString(), falhas.keys.none { !it.endsWith("rola") })
        if (fonte == 1f) assertTrue(falhas.toString(), falhas.isEmpty())
    }

    @Test fun `botoes funcionam e sao alcancaveis`() {
        montar()
        fun tocar(rotulo: String) = regra.onNode(hasText(rotulo) and hasClickAction()).performScrollTo().performClick()
        mostrar(Tela.Pergunta(cartoes[0], 5))
        regra.onNodeWithText("Faltam 5").assertExists()
        regra.onNodeWithText("adiar").assertDoesNotExist()
        tocar("Não sei"); tocar("Sei")
        mostrar(Tela.Pergunta(cartoes[0], 1))
        regra.onNodeWithText("Falta 1").assertExists()
        mostrar(Tela.Resposta(cartoes[0], true, 7))
        regra.onNodeWithText("Volta em 7 dias").assertExists()
        tocar("Errei"); tocar("Próximo")
        mostrar(Tela.Resposta(cartoes[0], false, 0))
        regra.onNodeWithText("Volta ainda hoje").assertExists()
        regra.onNodeWithText("Errei").assertDoesNotExist()
        mostrar(Tela.Fim(1))
        regra.onNodeWithText("O próximo cartão aparece amanhã").assertExists()
        tocar("Fechar")
        mostrar(Tela.Fim(4))
        regra.onNodeWithText("O próximo cartão aparece em 4 dias").assertExists()
        assertEquals(listOf("naoSei", "sei", "errei", "proximo", "fechar"), toques)
    }

    @Test fun capturas() {
        montar()
        fun foto(t: Tela, arquivo: String) {
            mostrar(t)
            regra.onRoot().captureRoboImage("build/capturas/$nome-$arquivo.png")
        }
        foto(Tela.Pergunta(cartoes[0], 5), "1-pergunta")
        foto(Tela.Pergunta(cartoes.first { it.id == 172 }, 5), "2-longa")
        foto(Tela.Resposta(cartoes[0], true, 7), "3-resposta")
        foto(Tela.Resposta(cartoes.first { it.id == 111 }, false, 0), "4-resposta-longa")
        foto(Tela.Fim(1), "5-fim")
    }
}
