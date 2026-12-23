package dev.leo.phrasalverb.dominio

/** Progresso de um cartão já respondido. Dias em `LocalDate.toEpochDay()`. */
data class Progresso(
    val cartaoId: Int,
    val nivel: Int,
    val venceEm: Long,
    val introduzidoEm: Long,
    /** Ordem de volta na rodada. Só vale no dia do erro, que fica gravado em [venceEm]. */
    val repetirEm: Long?,
    val acertos: Int,
    val erros: Int,
) {
    fun repeteHoje(hoje: Long) = repetirEm != null && venceEm == hoje
}

object Agendador {
    const val NIVEL_MAXIMO = 4
    private val DIAS_POR_NIVEL = mapOf(1 to 3, 2 to 7, 3 to 16, 4 to 35)

    fun sei(atual: Progresso?, cartaoId: Int, hoje: Long): Progresso {
        val base = atual ?: novo(cartaoId, hoje)
        val nivel = (base.nivel + 1).coerceAtMost(NIVEL_MAXIMO)
        return base.copy(
            nivel = nivel,
            venceEm = hoje + DIAS_POR_NIVEL.getValue(nivel),
            repetirEm = null,
            acertos = base.acertos + 1,
        )
    }

    fun naoSei(atual: Progresso?, cartaoId: Int, hoje: Long, ordem: Long): Progresso {
        val base = atual ?: novo(cartaoId, hoje)
        return base.copy(nivel = 0, venceEm = hoje, repetirEm = ordem, erros = base.erros + 1)
    }

    /** Desfaz o "Sei" recém-dado: o acerto não conta e entra um erro. */
    fun errei(depoisDoSei: Progresso, hoje: Long, ordem: Long): Progresso =
        naoSei(depoisDoSei, depoisDoSei.cartaoId, hoje, ordem)
            .copy(acertos = depoisDoSei.acertos - 1)

    private fun novo(cartaoId: Int, hoje: Long) =
        Progresso(cartaoId, 0, hoje, hoje, null, 0, 0)
}
