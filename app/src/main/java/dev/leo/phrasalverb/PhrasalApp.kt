package dev.leo.phrasalverb

import android.app.Application
import dev.leo.phrasalverb.complicacao.PhrasalComplicationService
import dev.leo.phrasalverb.dados.Banco
import dev.leo.phrasalverb.dados.RelogioLocal
import dev.leo.phrasalverb.dados.Repositorio
import dev.leo.phrasalverb.dados.lerCartoes
import dev.leo.phrasalverb.widget.PhrasalWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class PhrasalApp : Application() {
    val repositorio: Repositorio by lazy {
        Repositorio(
            carregarCartoes = { assets.open("phrasal_verbs.json").use(::lerCartoes) },
            banco = Banco.abrir(this),
            clock = RelogioLocal,
        )
    }

    /** Para o que precisa terminar mesmo depois de a tela fechar. */
    val escopo = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    fun atualizarSuperficies() {
        escopo.launch { atualizarSuperficiesAgora() }
    }

    /** Pede que mostrador e widget busquem o cartão da vez. */
    suspend fun atualizarSuperficiesAgora() {
        PhrasalComplicationService.pedirAtualizacao(this)
        PhrasalWidget.pedirAtualizacao(this)
    }
}
