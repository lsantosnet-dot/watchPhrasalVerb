@file:SuppressLint("RestrictedApi") // As APIs do Remote Compose ainda são restritas na versão alfa.

package dev.leo.phrasalverb.widget

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Paint
import android.graphics.Typeface
import android.util.Log
import androidx.compose.remote.creation.compose.action.rememberPendingIntentAction
import androidx.compose.remote.creation.compose.layout.RemoteAlignment
import androidx.compose.remote.creation.compose.layout.RemoteArrangement
import androidx.compose.remote.creation.compose.layout.RemoteBox
import androidx.compose.remote.creation.compose.layout.RemoteColumn
import androidx.compose.remote.creation.compose.layout.RemoteComposable
import androidx.compose.remote.creation.compose.layout.RemoteRow
import androidx.compose.remote.creation.compose.layout.RemoteText
import androidx.compose.remote.creation.compose.modifier.RemoteModifier
import androidx.compose.remote.creation.compose.modifier.background
import androidx.compose.remote.creation.compose.modifier.clickable
import androidx.compose.remote.creation.compose.modifier.contentDescription
import androidx.compose.remote.creation.compose.modifier.fillMaxSize
import androidx.compose.remote.creation.compose.modifier.padding
import androidx.compose.remote.creation.compose.modifier.semantics
import androidx.compose.remote.creation.compose.state.rc
import androidx.compose.remote.creation.compose.state.rdp
import androidx.compose.remote.creation.compose.state.rs
import androidx.compose.remote.creation.compose.state.rsp
import androidx.compose.remote.creation.compose.text.RemoteFontWeight
import androidx.compose.remote.creation.compose.text.RemoteTextAlign
import androidx.compose.remote.creation.compose.text.RemoteTextOverflow
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.glance.wear.AssociateWithGlanceWearWidget
import androidx.glance.wear.GlanceWearWidget
import androidx.glance.wear.GlanceWearWidgetService
import androidx.glance.wear.WearWidgetData
import androidx.glance.wear.WearWidgetDocument
import androidx.glance.wear.core.WearWidgetParams
import dev.leo.phrasalverb.PhrasalApp
import dev.leo.phrasalverb.R
import dev.leo.phrasalverb.ViradaDoDia
import dev.leo.phrasalverb.detalhe
import dev.leo.phrasalverb.dominio.Resumo
import dev.leo.phrasalverb.tela.Cores
import dev.leo.phrasalverb.tela.MainActivity
import kotlinx.coroutines.CancellationException

@AssociateWithGlanceWearWidget(PhrasalWidget::class)
class PhrasalWidgetService : GlanceWearWidgetService() {
    override val widget: GlanceWearWidget = PhrasalWidget()
}

class PhrasalWidget : GlanceWearWidget() {
    override suspend fun provideWidgetData(context: Context, params: WearWidgetParams): WearWidgetData {
        val app = context.applicationContext as PhrasalApp
        ViradaDoDia.agendar(app)
        return documento(context, params, app.repositorio.resumo())
    }

    companion object {
        /** A biblioteca é alfa: uma falha nela não pode derrubar o app nem a complicação. */
        suspend fun pedirAtualizacao(context: Context) {
            try {
                PhrasalWidget().triggerUpdateAll(context)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("PhrasalWidget", "Widget não atualizado", e)
            } catch (e: LinkageError) {
                // Relógio sem as classes de widget do Wear OS.
                Log.w("PhrasalWidget", "Widget indisponível neste relógio", e)
            }
        }
    }
}

internal fun documento(context: Context, params: WearWidgetParams, resumo: Resumo): WearWidgetData {
    val medidas = MedidasDoWidget.calcular(
        params.widthDp, params.heightDp, context.resources.configuration.fontScale, resumo.cartao,
    )
    val detalhe = context.resources.detalhe(resumo)
    val frase = resumo.cartao?.let { cartao ->
        val tinta = Paint().apply {
            typeface = Typeface.create(Typeface.DEFAULT, 500, false)
            textSize = 100f
        }
        val fonte = MedidasDoWidget.FRASE_SP * context.resources.configuration.fontScale / 100f
        quebrar(cartao.frase, medidas.linhasDaFrase, params.widthDp * 0.96f) { tinta.measureText(it) * fonte }
    }.orEmpty()
    val emDia = context.getString(R.string.em_dia)
    return WearWidgetDocument(
        background = {
            RemoteBox(RemoteModifier.fillMaxSize().background(Cores.BotaoSecundario.rc))
        },
    ) {
        Conteudo(resumo, detalhe, emDia, medidas, frase)
    }
}

@RemoteComposable
@Composable
private fun Conteudo(
    resumo: Resumo,
    detalhe: String,
    emDia: String,
    medidas: MedidasDoWidget,
    frase: List<String>,
) {
    val cartao = resumo.cartao
    val nome = cartao?.run { "$verbo $particula" } ?: emDia
    val descricao = listOfNotNull(nome, detalhe, cartao?.frase).joinToString(", ")
    RemoteColumn(
        modifier = RemoteModifier
            .fillMaxSize()
            .clickable(rememberPendingIntentAction { MainActivity.toqueNaPergunta(it) })
            .semantics(mergeDescendants = true) { contentDescription = descricao.rs },
        verticalArrangement = RemoteArrangement.Center,
        horizontalAlignment = RemoteAlignment.CenterHorizontally,
    ) {
        Linha(detalhe, MedidasDoWidget.DETALHE_SP, Cores.TextoSecundario)
        if (cartao == null) {
            Linha(emDia, medidas.nomeSp, Cores.Texto, negrito = true)
        } else {
            RemoteRow {
                Linha(cartao.verbo, medidas.nomeSp, Cores.Texto, negrito = true)
                Linha(
                    cartao.particula, medidas.nomeSp, Cores.Verde, negrito = true,
                    modifier = RemoteModifier.padding(start = MedidasDoWidget.ESPACO_DP.rdp),
                )
            }
            frase.forEachIndexed { i, linha ->
                Linha(
                    linha, MedidasDoWidget.FRASE_SP, Cores.Texto,
                    modifier = RemoteModifier.padding(top = if (i == 0) 2.rdp else 0.rdp),
                )
            }
        }
    }
}

/**
 * Texto de uma linha, sem reticências nem centralização própria: quem centraliza é a coluna.
 * No Galaxy Watch, um texto centralizado ou com reticências aparece deslocado e cortado.
 */
@RemoteComposable
@Composable
private fun Linha(
    texto: String,
    sp: Float,
    cor: Color,
    negrito: Boolean = false,
    modifier: RemoteModifier = RemoteModifier,
) = RemoteText(
    text = texto.rs,
    modifier = modifier,
    color = cor.rc,
    fontSize = sp.rsp,
    fontWeight = if (negrito) RemoteFontWeight.Bold else RemoteFontWeight.Medium,
    textAlign = RemoteTextAlign.Start,
    overflow = RemoteTextOverflow.Clip,
    maxLines = 1,
)
