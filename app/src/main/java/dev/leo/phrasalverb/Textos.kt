package dev.leo.phrasalverb

import android.content.res.Resources
import dev.leo.phrasalverb.dominio.Resumo

/** "3 para revisar" ou "próximo amanhã": o mesmo texto na complicação e no widget. */
fun Resources.detalhe(resumo: Resumo): String = when {
    resumo.cartao != null -> getString(R.string.para_revisar, resumo.quantidade)
    resumo.diasAteProximo <= 1 -> getString(R.string.resumo_amanha)
    else -> getQuantityString(R.plurals.resumo_em_dias, resumo.diasAteProximo, resumo.diasAteProximo)
}
