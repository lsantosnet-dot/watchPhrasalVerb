package dev.leo.phrasalverb.widget

import android.app.AlarmManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Looper
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.glance.wear.GlanceWearWidget
import androidx.glance.wear.core.WearWidgetParams
import androidx.glance.wear.tooling.preview.RectangularLargeWidgetPreviewParams
import androidx.glance.wear.tooling.preview.SquircleLargeWidgetPreviewParams
import androidx.glance.wear.tooling.preview.WearWidgetPreview
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import dev.leo.phrasalverb.PhrasalApp
import dev.leo.phrasalverb.ViradaDoDia
import dev.leo.phrasalverb.cartoesReais
import dev.leo.phrasalverb.dominio.Resumo
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = PhrasalApp::class, qualifiers = "w225dp-h225dp-small-notlong-round-watch-340dpi")
class PhrasalWidgetTest {
    @get:Rule val regra = createComposeRule()
    private val app = ApplicationProvider.getApplicationContext<PhrasalApp>()
    private val cartoes = cartoesReais()
    private val menor = SquircleLargeWidgetPreviewParams().values.first()
    private val maior = SquircleLargeWidgetPreviewParams().values.last()

    private class Fixo(private val resumo: Resumo) : GlanceWearWidget() {
        override suspend fun provideWidgetData(context: Context, params: WearWidgetParams) =
            documento(context, params, resumo)
    }

    private fun foto(nome: String, params: WearWidgetParams, widget: GlanceWearWidget) {
        regra.setContent { WearWidgetPreview(widget, params) }
        regra.waitForIdle()
        regra.onRoot().captureRoboImage("build/capturas/widget-$nome.png")
    }

    private fun id(n: Int) = Resumo(cartoes[n - 1], 3, 0)

    @Test fun `foto curto`() = foto("1-curto", menor, Fixo(id(1)))
    @Test fun `foto longo`() = foto("2-longo", menor, Fixo(id(172)))
    @Test fun `foto frase longa`() = foto("3-frase", maior, Fixo(id(192)))
    @Test fun `foto em dia`() = foto("4-emdia", menor, Fixo(Resumo(null, 0, 1)))
    @Test fun `foto fonte grande`() {
        RuntimeEnvironment.setFontScale(1.3f)
        foto("5-fonte", menor, Fixo(id(1)))
    }

    /** Também gera a imagem usada na lista de widgets do relógio. */
    @Test fun `foto previa`() = foto("previa", RectangularLargeWidgetPreviewParams().values.first(), Fixo(id(1)))

    @Test fun `widget real le o banco, gera documento e agenda a virada do dia`() {
        val bruto = runBlocking { PhrasalWidget().provideWidgetDataAsRawContent(app, menor) }
        assertTrue(bruto.rcDocument.isNotEmpty())
        val alarme = shadowOf(app.getSystemService(AlarmManager::class.java)).scheduledAlarms.single()
        assertEquals(AlarmManager.RTC, alarme.type)
        assertEquals(app.repositorio.inicioDeAmanha() + 60_000, alarme.triggerAtMs)
    }

    @Test fun `os 500 nomes cabem na largura, com folga`() {
        val tinta = Paint().apply { typeface = Typeface.DEFAULT_BOLD }
        for (p in listOf(menor, maior)) for (fonte in listOf(1f, 1.3f)) for (c in cartoes) {
            val m = MedidasDoWidget.calcular(p.widthDp, p.heightDp, fonte, c)
            tinta.textSize = m.nomeSp * fonte * 10 // ampliado: em tamanho real o arredondamento por letra distorce
            val largura = (tinta.measureText(c.verbo) + tinta.measureText(c.particula)) / 10 + MedidasDoWidget.ESPACO_DP
            assertTrue("${c.id}: $largura de ${p.widthDp}", largura * 1.03f <= p.widthDp)
            assertTrue("${c.id}: ${m.nomeSp}", m.nomeSp * fonte >= 14f)
            assertEquals("${c.id}", 2, m.linhasDaFrase)
        }
    }

    @Test fun `sem altura a frase sai primeiro`() {
        assertEquals(1, MedidasDoWidget.calcular(163f, 70f, 1f, cartoes[0]).linhasDaFrase)
        assertEquals(0, MedidasDoWidget.calcular(163f, 50f, 1f, cartoes[0]).linhasDaFrase)
    }

    @Test fun `quebra a frase por palavras e usa reticencias so no que nao cabe`() {
        val medir = { t: String -> t.length.toFloat() }
        assertEquals(listOf("They put", "off now."), quebrar("They put off now.", 2, 9f, medir))
        assertEquals(listOf("They put", "off the…"), quebrar("They put off the meeting.", 2, 9f, medir))
        assertEquals(listOf("curta"), quebrar("curta", 2, 9f, medir))
        assertEquals(emptyList<String>(), quebrar("curta", 0, 9f, medir))
    }

    @Test fun `manifesto declara os dois filtros, a permissao e o esquema`() {
        val nome = ComponentName(app, PhrasalWidgetService::class.java)
        for (acao in listOf("androidx.glance.wear.action.BIND_WIDGET_PROVIDER", "androidx.wear.tiles.action.BIND_TILE_PROVIDER")) {
            val achados = app.packageManager.queryIntentServices(Intent(acao).setPackage(app.packageName), PackageManager.ResolveInfoFlags.of(0))
            assertTrue(acao, achados.any { it.serviceInfo.name == nome.className })
        }
        val info = app.packageManager.getServiceInfo(nome, PackageManager.ComponentInfoFlags.of(PackageManager.GET_META_DATA.toLong()))
        assertEquals("com.google.android.wearable.permission.BIND_TILE_PROVIDER", info.permission)
        assertEquals(1, info.metaData.getInt("tiles_schema_major_version"))
        assertEquals(600, info.metaData.getInt("tiles_schema_minor_version"))
        assertNotNull(info.loadXmlMetaData(app.packageManager, "androidx.glance.wear.widget.provider"))
    }

    @Test fun `alarme da virada pede atualizacao sem derrubar o app`() {
        app.sendBroadcast(Intent(app, ViradaDoDia::class.java))
        val limite = System.nanoTime() + 5_000_000_000
        while (shadowOf(app).broadcastIntents.none { "COMPLICATION" in it.action.orEmpty() || "UPDATE" in it.action.orEmpty() }) {
            check(System.nanoTime() < limite) { "sem pedido: ${shadowOf(app).broadcastIntents}" }
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(2)
        }
    }
}
