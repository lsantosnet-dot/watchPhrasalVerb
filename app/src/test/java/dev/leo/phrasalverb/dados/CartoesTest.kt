package dev.leo.phrasalverb.dados

import dev.leo.phrasalverb.cartoesReais
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CartoesTest {
    private val cartoes = cartoesReais()

    @Test fun `500 itens com id de 1 a 500`() = assertEquals((1..500).toList(), cartoes.map { it.id })

    @Test fun `nenhum campo vazio`() = cartoes.forEach {
        assertTrue("id ${it.id}", listOf(it.verbo, it.particula, it.frase, it.sentido, it.traducao).none(String::isBlank))
    }

    @Test fun `nenhum par repetido`() =
        assertEquals(500, cartoes.map { it.verbo to it.particula }.toSet().size)
}
