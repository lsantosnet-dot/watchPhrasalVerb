package dev.leo.phrasalverb.complicacao

import android.app.Application
import android.app.Instrumentation
import android.content.ComponentName
import android.content.pm.PackageManager
import android.os.Looper
import android.os.SystemClock
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.wear.watchface.complications.data.ComplicationData
import androidx.wear.watchface.complications.data.ComplicationText
import androidx.wear.watchface.complications.data.ComplicationType
import androidx.wear.watchface.complications.data.LongTextComplicationData
import androidx.wear.watchface.complications.data.ShortTextComplicationData
import androidx.wear.watchface.complications.datasource.ComplicationDataSourceUpdateRequester
import androidx.wear.watchface.complications.datasource.ComplicationRequest
import dev.leo.phrasalverb.PhrasalApp
import dev.leo.phrasalverb.cartoesReais
import dev.leo.phrasalverb.tela.CartaoViewModel
import dev.leo.phrasalverb.tela.MainActivity
import dev.leo.phrasalverb.tela.Tela
import java.time.Instant
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = PhrasalApp::class)
class PhrasalComplicationServiceTest {
    private val app = ApplicationProvider.getApplicationContext<PhrasalApp>()
    private val servico = Robolectric.setupService(PhrasalComplicationService::class.java)

    private fun ComplicationText?.ler() =
        this?.getTextAt(app.resources, Instant.EPOCH)?.toString()

    private fun ler(d: ComplicationData?): List<String?> = when (d) {
        is LongTextComplicationData -> listOf(d.text.ler(), d.title.ler(), d.contentDescription.ler())
        is ShortTextComplicationData -> listOf(d.text.ler(), d.title.ler(), d.contentDescription.ler())
        else -> error("tipo inesperado: $d")
    }

    private fun pedir(tipo: ComplicationType) =
        runBlocking { servico.onComplicationRequest(ComplicationRequest(1, tipo, false)) }

    private fun largo() = ler(pedir(ComplicationType.LONG_TEXT))
    private fun pequeno() = ler(pedir(ComplicationType.SHORT_TEXT))
    private fun sei(id: Int) = runBlocking { app.repositorio.sei(id) }

    @Test fun `nome curto, nome longo, singular e em dia`() {
        assertEquals(listOf("put off", "5 para revisar", "put off, 5 para revisar"), largo())
        assertEquals(listOf("put off", null, "put off, 5 para revisar"), pequeno())
        sei(1)
        assertEquals(listOf("iron out", "4 para revisar", "iron out, 4 para revisar"), largo())
        assertEquals(listOf("4", "verbos", "iron out, 4 para revisar"), pequeno())
        (2..4).forEach(::sei)
        assertEquals(listOf("1", "verbo", "wind down, 1 para revisar"), pequeno())
        sei(5)
        assertEquals(listOf("Em dia", "próximo amanhã", "Em dia, próximo amanhã"), largo())
        assertEquals(listOf("Em dia", null, "Em dia, próximo amanhã"), pequeno())
    }

    @Test fun `previa mostra put off e 3 para revisar`() {
        assertEquals(listOf("put off", "3 para revisar"), ler(servico.getPreviewData(ComplicationType.LONG_TEXT)).take(2))
        assertEquals(listOf("put off", null), ler(servico.getPreviewData(ComplicationType.SHORT_TEXT)).take(2))
        assertNull(servico.getPreviewData(ComplicationType.RANGED_VALUE))
    }

    @Test fun `123 nomes da lista cabem no espaco pequeno`() = assertEquals(
        123,
        cartoesReais().count { "${it.verbo} ${it.particula}".length <= PhrasalComplicationService.LIMITE_CURTO },
    )

    @Test fun `toque abre a MainActivity com intent imutavel`() {
        val toque = shadowOf(pedir(ComplicationType.SHORT_TEXT)!!.tapAction)
        assertTrue(toque.isActivity && toque.isImmutable)
        assertEquals(ComponentName(app, MainActivity::class.java), toque.savedIntent.component)
    }

    @Test fun `manifesto declara tipos, periodo e permissao`() {
        val info = app.packageManager.getServiceInfo(
            ComponentName(app, PhrasalComplicationService::class.java),
            PackageManager.ComponentInfoFlags.of(PackageManager.GET_META_DATA.toLong()),
        )
        val prefixo = "android.support.wearable.complications"
        assertEquals("LONG_TEXT,SHORT_TEXT", info.metaData.getString("$prefixo.SUPPORTED_TYPES"))
        assertEquals(3600, info.metaData.getInt("$prefixo.UPDATE_PERIOD_SECONDS"))
        assertEquals("com.google.android.wearable.permission.BIND_COMPLICATION_PROVIDER", info.permission)
    }

    /** Percurso real: responder, sair, pedido de atualização, tocar no mostrador. */
    @Test fun `responder e sair atualiza o mostrador, e o toque abre o cartao mostrado`() {
        ActivityScenario.launch(MainActivity::class.java).use { cena ->
            esperar { cena.tela() is Tela.Pergunta }
            SystemClock.sleep(500)
            cena.onActivity { it.vm().sei() }
            esperar { cena.tela() is Tela.Resposta }
            assertEquals(0, pedidos())
            cena.moveToState(Lifecycle.State.CREATED)
            esperar { pedidos() == 1 }
            assertEquals("iron out", largo()[0])

            val toque = shadowOf(pedir(ComplicationType.LONG_TEXT)!!.tapAction).savedIntent
            cena.onActivity { Instrumentation().callActivityOnNewIntent(it, toque) }
            cena.moveToState(Lifecycle.State.RESUMED)
            esperar { (cena.tela() as? Tela.Pergunta)?.cartao?.id == 2 }
        }
    }

    private fun MainActivity.vm() = ViewModelProvider(this)[CartaoViewModel::class.java]

    private fun ActivityScenario<MainActivity>.tela(): Tela? {
        var atual: Tela? = null
        onActivity { atual = it.vm().tela.value }
        return atual
    }

    private fun pedidos() = shadowOf(app as Application).broadcastIntents
        .count { it.action == ComplicationDataSourceUpdateRequester.ACTION_REQUEST_UPDATE_ALL }

    private fun esperar(condicao: () -> Boolean) {
        val limite = System.nanoTime() + 5_000_000_000
        while (!condicao()) {
            check(System.nanoTime() < limite) { "tempo esgotado" }
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(2)
        }
    }
}
