package dev.leo.phrasalverb.dominio

object FilaDoDia {
    const val NOVOS_POR_DIA = 5

    /** Ids na ordem em que serão mostrados hoje. [ids] segue a ordem do JSON. */
    fun calcular(ids: List<Int>, progresso: List<Progresso>, hoje: Long): List<Int> {
        val conhecidos = ids.toSet()
        val validos = progresso.filter { it.cartaoId in conhecidos }

        val (repetidos, demais) = validos.partition { it.repeteHoje(hoje) }
        val vencidos = demais.filter { it.venceEm <= hoje }
            .sortedWith(compareBy({ it.venceEm }, { it.cartaoId }))

        val vagas = (NOVOS_POR_DIA - validos.count { it.introduzidoEm == hoje }).coerceAtLeast(0)
        val novos = naoApresentados(ids, validos).take(vagas)

        return vencidos.map { it.cartaoId } + novos +
            repetidos.sortedBy { it.repetirEm }.map { it.cartaoId }
    }

    fun proximaOrdem(progresso: List<Progresso>, hoje: Long): Long =
        (progresso.filter { it.repeteHoje(hoje) }.maxOfOrNull { it.repetirEm!! } ?: 0) + 1

    /** Próximo dia com cartões, supondo a fila de hoje vazia. Nulo só com a lista vazia. */
    fun proximoDia(ids: List<Int>, progresso: List<Progresso>, hoje: Long): Long? =
        if (naoApresentados(ids, progresso).isNotEmpty()) hoje + 1
        else progresso.minOfOrNull { it.venceEm }

    private fun naoApresentados(ids: List<Int>, progresso: List<Progresso>): List<Int> {
        val apresentados = progresso.mapTo(HashSet()) { it.cartaoId }
        return ids.filterNot { it in apresentados }
    }
}
