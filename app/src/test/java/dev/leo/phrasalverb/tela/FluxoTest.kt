package dev.leo.phrasalverb.tela

import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import android.content.Context
import android.os.Looper
import dev.leo.phrasalverb.RelogioFalso
import dev.leo.phrasalverb.cartoesReais
import dev.leo.phrasalverb.dados.Banco
import dev.leo.phrasalverb.dados.Repositorio
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

/** ViewModel, repositório e banco em arquivo, juntos. */
@RunWith(RobolectricTestRunner::class)
class FluxoTest {
    private val relogio = RelogioFalso()
    private val cartoes = cartoesReais()
    private var agora = 0L
    private lateinit var banco: Banco

    @Before fun abrir() {
        banco = novoBanco()
    }

    @After fun fechar() {
        banco.close()
    }

    private fun novoBanco() = Banco.abrir(ApplicationProvider.getApplicationContext<Context>(), "teste.db")
    private fun vm(salvo: SavedStateHandle = SavedStateHandle()) =
        CartaoViewModel(Repositorio({ cartoes }, banco, relogio), salvo) { agora }

    private fun CartaoViewModel.fazer(acao: CartaoViewModel.() -> Unit): Tela {
        val antes = tela.value
        agora += 1000
        acao()
        // Tudo roda na thread principal, como no relógio; aqui ela é esvaziada até a tela mudar.
        val limite = System.nanoTime() + 5_000_000_000
        while (tela.value == antes) {
            check(System.nanoTime() < limite) { "a tela não mudou: $antes" }
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(2)
        }
        return tela.value
    }

    private fun linhas() = runBlocking { banco.progresso().todos().sortedBy { it.cartaoId } }

    @Test fun `abre em put off com 5 e termina depois de responder os 5`() {
        val vm = vm()
        assertEquals(Tela.Pergunta(cartoes[0], 5), vm.fazer { aoAparecer() })
        for (i in 0 until 5) {
            assertEquals(Tela.Resposta(cartoes[i], true, 3), vm.fazer { sei() })
            vm.fazer { proximo() }
        }
        assertEquals(Tela.Fim(1), vm.tela.value)
    }

    @Test fun `errei desfaz o sei e o cartao volta no fim da rodada`() {
        val vm = vm()
        vm.fazer { aoAparecer() }
        vm.fazer { sei() }
        assertEquals(Tela.Resposta(cartoes[0], false, 0), vm.fazer { errei() })
        assertEquals(Tela.Pergunta(cartoes[1], 5), vm.fazer { proximo() })
        val linha = linhas().single()
        assertEquals(0 to 1, linha.acertos to linha.erros)
    }

    @Test fun `toque duplo conta uma vez e nao atravessa para a tela seguinte`() {
        val vm = vm()
        vm.fazer { aoAparecer() }
        vm.fazer { sei(); sei(); naoSei() }
        vm.proximo() // sem avançar o tempo: segundo toque do toque duplo
        assertEquals(Tela.Resposta(cartoes[0], true, 3), vm.tela.value)
        assertEquals(1, linhas().single().acertos)
    }

    @Test fun `fechar a forca no meio mantem o progresso`() {
        val vm = vm()
        vm.fazer { aoAparecer() }
        vm.fazer { sei() }
        vm.fazer { proximo() }
        vm.fazer { naoSei() }
        banco.close()
        banco = novoBanco()
        assertEquals(2, linhas().size)
        assertEquals(Tela.Pergunta(cartoes[2], 4), vm().fazer { aoAparecer() })
    }

    @Test fun `tela recriada volta a mesma resposta sem gravar de novo`() {
        val salvo = SavedStateHandle()
        vm(salvo).apply { fazer { aoAparecer() }; fazer { sei() } }
        val outra = vm(salvo)
        assertEquals(Tela.Resposta(cartoes[0], true, 3), outra.fazer { aoAparecer() })
        assertEquals(Tela.Resposta(cartoes[0], false, 0), outra.fazer { errei() })
        assertEquals(1, linhas().single().erros)
    }

    @Test fun `virada do dia recalcula a fila no proximo`() {
        val vm = vm()
        vm.fazer { aoAparecer() }
        vm.fazer { naoSei() }
        relogio.dia = relogio.dia.plusDays(1)
        assertEquals(Tela.Pergunta(cartoes[0], 6), vm.fazer { proximo() })
    }

    @Test fun `reabrir no dia seguinte sai da tela de fim`() {
        val vm = vm()
        vm.fazer { aoAparecer() }
        repeat(5) { vm.fazer { sei() }; vm.fazer { proximo() } }
        relogio.dia = relogio.dia.plusDays(1)
        assertEquals(Tela.Pergunta(cartoes[5], 5), vm.fazer { aoAparecer() })
    }
}
