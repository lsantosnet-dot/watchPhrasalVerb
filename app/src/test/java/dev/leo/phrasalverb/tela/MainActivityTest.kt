package dev.leo.phrasalverb.tela

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.leo.phrasalverb.PhrasalApp
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** O app inteiro, com a aplicação, o banco e o JSON reais. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(application = PhrasalApp::class, qualifiers = "w225dp-h225dp-small-notlong-round-watch-340dpi")
class MainActivityTest {
    @get:Rule val regra = createAndroidComposeRule<MainActivity>()

    private fun esperar(texto: String) = regra.waitUntilAtLeastOneExists(hasText(texto), 10_000)

    @Test fun `abre, responde, sobrevive a recriacao e fecha`() {
        esperar("Faltam 5")
        regra.onNodeWithText("put\noff").assertExists()
        android.os.SystemClock.sleep(CartaoViewModel.ESPERA_MS + 50)
        regra.onNodeWithText("Sei").performClick()
        esperar("Volta em 3 dias")
        regra.activityRule.scenario.recreate()
        esperar("Volta em 3 dias")
        repeat(5) { i ->
            android.os.SystemClock.sleep(CartaoViewModel.ESPERA_MS + 50)
            regra.onNodeWithText("Próximo").performClick()
            if (i == 4) return@repeat
            esperar(if (i == 3) "Falta 1" else "Faltam ${4 - i}")
            android.os.SystemClock.sleep(CartaoViewModel.ESPERA_MS + 50)
            regra.onNodeWithText("Sei").performClick()
            esperar("Volta em 3 dias")
        }
        esperar("O próximo cartão aparece amanhã")
        regra.onNodeWithText("Fechar").performClick()
        regra.waitForIdle()
        assertTrue(regra.activityRule.scenario.state.name == "DESTROYED" || regra.activity.isFinishing)
    }
}
