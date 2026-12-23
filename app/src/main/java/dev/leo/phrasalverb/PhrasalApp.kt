package dev.leo.phrasalverb

import android.app.Application
import dev.leo.phrasalverb.complicacao.PhrasalComplicationService
import dev.leo.phrasalverb.dados.Banco
import dev.leo.phrasalverb.dados.RelogioLocal
import dev.leo.phrasalverb.dados.Repositorio
import dev.leo.phrasalverb.dados.lerCartoes

class PhrasalApp : Application() {
    val repositorio: Repositorio by lazy {
        Repositorio(
            carregarCartoes = { assets.open("phrasal_verbs.json").use(::lerCartoes) },
            banco = Banco.abrir(this),
            clock = RelogioLocal,
        )
    }

    /** Pede que o mostrador busque o cartão da vez. */
    fun atualizarSuperficies() = PhrasalComplicationService.pedirAtualizacao(this)
}
