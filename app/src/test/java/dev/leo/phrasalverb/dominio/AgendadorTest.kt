package dev.leo.phrasalverb.dominio

import org.junit.Assert.assertEquals
import org.junit.Test

class AgendadorTest {
    @Test fun `sei repetido leva a 3, 7, 16, 35 e 35 dias`() {
        var p: Progresso? = null
        var hoje = 100L
        val dias = List(5) {
            val novo = Agendador.sei(p, 1, hoje)
            val espera = novo.venceEm - hoje
            p = novo
            hoje = novo.venceEm
            espera
        }
        assertEquals(listOf(3L, 7L, 16L, 35L, 35L), dias)
        assertEquals(4, p?.nivel)
        assertEquals(5, p?.acertos)
    }

    @Test fun `nao sei em qualquer nivel zera e volta hoje`() {
        for (nivel in 0..4) {
            val p = Agendador.naoSei(Progresso(1, nivel, 90, 10, null, 4, 0), 1, 100, 7)
            assertEquals(Progresso(1, 0, 100, 10, 7, 4, 1), p)
        }
    }

    @Test fun `sei seguido de errei termina com um erro e nenhum acerto a mais`() {
        val antes = Progresso(1, 2, 100, 10, null, 2, 0)
        val depois = Agendador.errei(Agendador.sei(antes, 1, 100), 100, 1)
        assertEquals(Progresso(1, 0, 100, 10, 1, 2, 1), depois)
    }

    @Test fun `acertar um cartao que repetia hoje limpa a repeticao`() {
        val errado = Agendador.naoSei(null, 1, 100, 1)
        val certo = Agendador.sei(errado, 1, 100)
        assertEquals(null, certo.repetirEm)
        assertEquals(103L, certo.venceEm)
    }
}
