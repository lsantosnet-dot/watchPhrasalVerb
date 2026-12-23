package dev.leo.phrasalverb.tela

import android.os.SystemClock
import androidx.annotation.VisibleForTesting
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.leo.phrasalverb.PhrasalApp
import dev.leo.phrasalverb.dados.Cartao
import dev.leo.phrasalverb.dados.Repositorio
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface Tela {
    data object Carregando : Tela
    data class Pergunta(val cartao: Cartao, val faltam: Int) : Tela
    /** [voltaEmDias] igual a 0 significa "ainda hoje". */
    data class Resposta(val cartao: Cartao, val acertou: Boolean, val voltaEmDias: Int) : Tela
    data class Fim(val diasAteProximo: Int) : Tela
}

class CartaoViewModel(
    private val repositorio: Repositorio,
    private val salvo: SavedStateHandle,
    private val aoSairComRespostas: () -> Unit = {},
    private val agoraMs: () -> Long = SystemClock::elapsedRealtime,
) : ViewModel() {

    private val _tela = MutableStateFlow<Tela>(Tela.Carregando)
    val tela: StateFlow<Tela> = _tela.asStateFlow()

    @VisibleForTesting
    internal var ocupado = false
        private set
    private var mudouEm: Long? = null
    private var visivel = false
    private var respondeu = false
    private var irParaPergunta = false

    /** Chamado quando a tela aparece, na abertura ou na volta ao app. */
    fun aoAparecer() {
        visivel = true
        carregar()
    }

    /** O mostrador só é avisado na saída, para não pedir uma atualização a cada resposta. */
    fun aoSumir() {
        visivel = false
        avisarSeSaiu()
    }

    /** O toque na complicação abre o cartão que ela mostra, não a resposta que ficou aberta. */
    fun abrirPergunta() {
        irParaPergunta = true
        carregar()
    }

    private fun carregar() = executar {
        val aberta = _tela.value is Tela.Resposta
        val valida = salvo.get<Long>(DIA) == repositorio.hoje() && !irParaPergunta
        irParaPergunta = false
        when {
            aberta && valida -> Unit
            valida && restaurarResposta() -> Unit
            else -> mostrarProximo()
        }
    }

    fun sei() = responder(acertou = true)

    fun naoSei() = responder(acertou = false)

    private fun responder(acertou: Boolean) {
        val pergunta = _tela.value as? Tela.Pergunta ?: return
        aoTocar {
            val id = pergunta.cartao.id
            val dias = if (acertou) repositorio.sei(id) else repositorio.naoSei(id)
            respondeu = true
            mostrarResposta(Tela.Resposta(pergunta.cartao, acertou, dias))
        }
    }

    fun errei() {
        val resposta = _tela.value as? Tela.Resposta ?: return
        if (!resposta.acertou) return
        aoTocar {
            val dias = repositorio.errei(resposta.cartao.id)
            respondeu = true
            mostrarResposta(resposta.copy(acertou = false, voltaEmDias = dias))
        }
    }

    fun proximo() {
        if (_tela.value !is Tela.Resposta) return
        aoTocar { mostrarProximo() }
    }

    private suspend fun mostrarProximo() {
        val resumo = repositorio.resumo()
        salvo.remove<Long>(DIA)
        mudar(
            resumo.cartao?.let { Tela.Pergunta(it, resumo.quantidade) }
                ?: Tela.Fim(resumo.diasAteProximo),
        )
    }

    // Só a resposta é salva: a pergunta sai sempre do banco, para nunca ser respondida duas vezes.
    private fun mostrarResposta(resposta: Tela.Resposta) {
        salvo[DIA] = repositorio.hoje()
        salvo[CARTAO] = resposta.cartao.id
        salvo[ACERTOU] = resposta.acertou
        salvo[VOLTA] = resposta.voltaEmDias
        mudar(resposta)
    }

    private suspend fun restaurarResposta(): Boolean {
        val cartao = salvo.get<Int>(CARTAO)?.let { repositorio.cartao(it) } ?: return false
        mudar(Tela.Resposta(cartao, salvo[ACERTOU] ?: false, salvo[VOLTA] ?: 0))
        return true
    }

    private fun mudar(nova: Tela) {
        if (nova == _tela.value) return
        _tela.value = nova
        mudouEm = agoraMs()
    }

    /** O segundo toque de um toque duplo cairia no botão da tela seguinte; aqui ele é ignorado. */
    private fun aoTocar(acao: suspend () -> Unit) {
        val desde = mudouEm?.let { agoraMs() - it }
        if (desde != null && desde < ESPERA_MS) return
        executar(acao)
    }

    private fun executar(acao: suspend () -> Unit) {
        if (ocupado) return
        ocupado = true
        viewModelScope.launch {
            try {
                // Fechar o app logo após o toque não pode cancelar a gravação.
                withContext(NonCancellable) { acao() }
            } finally {
                ocupado = false
                // O que chegou durante a gravação é atendido agora.
                if (irParaPergunta) carregar()
                avisarSeSaiu()
            }
        }
    }

    private fun avisarSeSaiu() {
        if (visivel || ocupado || !respondeu) return
        respondeu = false
        aoSairComRespostas()
    }

    companion object {
        const val ESPERA_MS = 350L
        private const val DIA = "dia"
        private const val CARTAO = "cartao"
        private const val ACERTOU = "acertou"
        private const val VOLTA = "volta"

        val Fabrica = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as PhrasalApp
                CartaoViewModel(app.repositorio, createSavedStateHandle(), app::atualizarSuperficies)
            }
        }
    }
}
