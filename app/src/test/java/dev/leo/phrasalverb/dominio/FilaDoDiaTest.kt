package dev.leo.phrasalverb.dominio

import org.junit.Assert.assertEquals
import org.junit.Test

class FilaDoDiaTest {
    private val ids = (1..500).toList()
    private val progresso = linkedMapOf<Int, Progresso>()
    private var hoje = 100L

    private fun fila() = FilaDoDia.calcular(ids, progresso.values.toList(), hoje)
    private fun sei(id: Int) { progresso[id] = Agendador.sei(progresso[id], id, hoje) }
    private fun naoSei(id: Int) {
        val ordem = FilaDoDia.proximaOrdem(progresso.values.toList(), hoje)
        progresso[id] = Agendador.naoSei(progresso[id], id, hoje, ordem)
    }

    @Test fun `primeiro dia tem 5 novos e, respondidos, nenhum a mais`() {
        assertEquals(listOf(1, 2, 3, 4, 5), fila())
        (1..5).forEach(::sei)
        assertEquals(emptyList<Int>(), fila())
        assertEquals(101L, FilaDoDia.proximoDia(ids, progresso.values.toList(), hoje))
    }

    @Test fun `dia seguinte tem 5 novos alem das revisoes vencidas`() {
        (1..5).forEach(::sei)
        hoje += 1
        assertEquals((6..10).toList(), fila())
        hoje = 103
        assertEquals((1..10).toList(), fila())
    }

    @Test fun `vencidos vao do mais atrasado ao mais recente, com empate pelo id`() {
        progresso[9] = Progresso(9, 1, 98, 50, null, 1, 0)
        progresso[8] = Progresso(8, 1, 97, 50, null, 1, 0)
        progresso[7] = Progresso(7, 1, 98, 50, null, 1, 0)
        assertEquals(listOf(8, 7, 9, 1, 2, 3, 4, 5), fila())
    }

    @Test fun `errados vao para o fim, na ordem dos erros`() {
        naoSei(1)
        assertEquals(listOf(2, 3, 4, 5, 1), fila())
        naoSei(2)
        assertEquals(listOf(3, 4, 5, 1, 2), fila())
        listOf(3, 4, 5).forEach(::sei)
        naoSei(1)
        assertEquals(listOf(2, 1), fila())
    }

    @Test fun `dez dias sem abrir trazem 5 novos`() {
        hoje += 10
        assertEquals(5, fila().size)
    }

    @Test fun `errado ontem aparece hoje como revisao`() {
        naoSei(1)
        hoje += 1
        assertEquals(listOf(1, 2, 3, 4, 5, 6), fila())
        naoSei(2)
        assertEquals(listOf(1, 3, 4, 5, 6, 2), fila())
    }

    @Test fun `500 apresentados e nada vencido esvazia a fila`() {
        ids.forEach { progresso[it] = Progresso(it, 4, 110L + it, 50, null, 4, 0) }
        assertEquals(emptyList<Int>(), fila())
        assertEquals(111L, FilaDoDia.proximoDia(ids, progresso.values.toList(), hoje))
    }

    @Test fun `os 500 sao apresentados em 100 dias`() {
        var dias = 0
        while (progresso.size < 500) {
            fila().forEach(::sei)
            hoje++
            dias++
        }
        assertEquals(100, dias)
    }
}
