package dev.leo.phrasalverb.complicacao

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import androidx.wear.watchface.complications.data.ComplicationData
import androidx.wear.watchface.complications.data.ComplicationText
import androidx.wear.watchface.complications.data.ComplicationType
import androidx.wear.watchface.complications.data.LongTextComplicationData
import androidx.wear.watchface.complications.data.PlainComplicationText
import androidx.wear.watchface.complications.data.ShortTextComplicationData
import androidx.wear.watchface.complications.datasource.ComplicationDataSourceUpdateRequester
import androidx.wear.watchface.complications.datasource.ComplicationRequest
import androidx.wear.watchface.complications.datasource.SuspendingComplicationDataSourceService
import dev.leo.phrasalverb.PhrasalApp
import dev.leo.phrasalverb.R
import dev.leo.phrasalverb.dados.Cartao
import dev.leo.phrasalverb.dominio.Resumo
import dev.leo.phrasalverb.tela.MainActivity

class PhrasalComplicationService : SuspendingComplicationDataSourceService() {

    override suspend fun onComplicationRequest(request: ComplicationRequest): ComplicationData? =
        montar(request.complicationType, (application as PhrasalApp).repositorio.resumo(), abrirApp())

    override fun getPreviewData(type: ComplicationType): ComplicationData? =
        montar(type, Resumo(EXEMPLO, quantidade = 3, diasAteProximo = 0), toque = null)

    private fun montar(tipo: ComplicationType, resumo: Resumo, toque: PendingIntent?): ComplicationData? {
        val nome = resumo.cartao?.run { "$verbo $particula" } ?: getString(R.string.em_dia)
        val detalhe = detalhe(resumo)
        val descricao = texto("$nome, $detalhe")
        return when (tipo) {
            ComplicationType.LONG_TEXT ->
                LongTextComplicationData.Builder(texto(nome), descricao)
                    .setTitle(texto(detalhe))
                    .setTapAction(toque)
                    .build()

            ComplicationType.SHORT_TEXT -> {
                val cabe = nome.length <= LIMITE_CURTO
                val curto = if (cabe) nome else resumo.quantidade.toString()
                ShortTextComplicationData.Builder(texto(curto), descricao).apply {
                    if (!cabe) {
                        setTitle(texto(resources.getQuantityString(R.plurals.verbos, resumo.quantidade)))
                    }
                    setTapAction(toque)
                }.build()
            }

            else -> null
        }
    }

    private fun detalhe(resumo: Resumo): String = when {
        resumo.cartao != null -> getString(R.string.para_revisar, resumo.quantidade)
        resumo.diasAteProximo <= 1 -> getString(R.string.resumo_amanha)
        else -> resources.getQuantityString(
            R.plurals.resumo_em_dias, resumo.diasAteProximo, resumo.diasAteProximo,
        )
    }

    private fun abrirApp(): PendingIntent = PendingIntent.getActivity(
        this,
        0,
        MainActivity.intentDaPergunta(this),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    companion object {
        /** Conta o espaço entre verbo e partícula. */
        const val LIMITE_CURTO = 7

        private val EXEMPLO = Cartao(1, "put", "off", "", "", "")

        private fun texto(valor: String): ComplicationText = PlainComplicationText.Builder(valor).build()

        fun pedirAtualizacao(context: Context) = ComplicationDataSourceUpdateRequester
            .create(context, ComponentName(context, PhrasalComplicationService::class.java))
            .requestUpdateAll()
    }
}
