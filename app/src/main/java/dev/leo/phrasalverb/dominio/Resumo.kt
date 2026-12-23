package dev.leo.phrasalverb.dominio

import dev.leo.phrasalverb.dados.Cartao

/** O que app, complicação e widget precisam saber sobre hoje. */
data class Resumo(
    val cartao: Cartao?,
    val quantidade: Int,
    /** Dias até o próximo cartão; 0 quando há cartões hoje. */
    val diasAteProximo: Int,
) {
    companion object {
        fun calcular(cartoes: List<Cartao>, progresso: List<Progresso>, hoje: Long): Resumo {
            val ids = cartoes.map { it.id }
            val fila = FilaDoDia.calcular(ids, progresso, hoje)
            if (fila.isNotEmpty()) {
                return Resumo(cartoes.first { it.id == fila.first() }, fila.size, 0)
            }
            val proximo = FilaDoDia.proximoDia(ids, progresso, hoje) ?: (hoje + 1)
            return Resumo(null, 0, (proximo - hoje).toInt())
        }
    }
}
