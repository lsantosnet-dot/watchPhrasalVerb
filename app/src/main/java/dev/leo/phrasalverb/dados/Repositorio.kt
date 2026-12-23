package dev.leo.phrasalverb.dados

import androidx.room.withTransaction
import dev.leo.phrasalverb.dominio.Agendador
import dev.leo.phrasalverb.dominio.FilaDoDia
import dev.leo.phrasalverb.dominio.Progresso
import dev.leo.phrasalverb.dominio.Resumo
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class Repositorio(
    carregarCartoes: () -> List<Cartao>,
    private val banco: Banco,
    private val clock: Clock,
) {
    private val cartoes by lazy(carregarCartoes)
    private val porId by lazy { cartoes.associateBy { it.id } }

    fun hoje(): Long = LocalDate.now(clock).toEpochDay()

    /** Em milissegundos, no fuso do relógio. */
    fun inicioDeAmanha(): Long =
        LocalDate.now(clock).plusDays(1).atStartOfDay(clock.zone).toInstant().toEpochMilli()

    suspend fun cartao(id: Int): Cartao? = withContext(Dispatchers.IO) { porId[id] }

    suspend fun resumo(): Resumo = withContext(Dispatchers.IO) {
        Resumo.calcular(cartoes, progresso(), hoje())
    }

    /** Grava "Sei" e devolve em quantos dias o cartão volta. */
    suspend fun sei(cartaoId: Int): Int = responder(cartaoId) { atual, _, hoje ->
        Agendador.sei(atual, cartaoId, hoje)
    }

    suspend fun naoSei(cartaoId: Int): Int = responder(cartaoId) { atual, todos, hoje ->
        Agendador.naoSei(atual, cartaoId, hoje, FilaDoDia.proximaOrdem(todos, hoje))
    }

    /** Desfaz o "Sei" que acabou de ser dado. */
    suspend fun errei(cartaoId: Int): Int = responder(cartaoId) { atual, todos, hoje ->
        Agendador.errei(checkNotNull(atual), hoje, FilaDoDia.proximaOrdem(todos, hoje))
    }

    private suspend fun responder(
        cartaoId: Int,
        calcular: (atual: Progresso?, todos: List<Progresso>, hoje: Long) -> Progresso,
    ): Int = banco.withTransaction {
        val hoje = hoje()
        val todos = progresso()
        val novo = calcular(todos.find { it.cartaoId == cartaoId }, todos, hoje)
        banco.progresso().gravar(novo.paraLinha())
        (novo.venceEm - hoje).toInt()
    }

    private suspend fun progresso() = banco.progresso().todos().map { it.paraDominio() }
}
