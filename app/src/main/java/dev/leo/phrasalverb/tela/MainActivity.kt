package dev.leo.phrasalverb.tela

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle

class MainActivity : ComponentActivity() {
    private val viewModel: CartaoViewModel by viewModels { CartaoViewModel.Fabrica }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val tela by viewModel.tela.collectAsStateWithLifecycle()
            TemaDoApp {
                TelaDoApp(
                    tela = tela,
                    aoSei = viewModel::sei,
                    aoNaoSei = viewModel::naoSei,
                    aoErrei = viewModel::errei,
                    aoProximo = viewModel::proximo,
                    aoFechar = ::finish,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(ABRIR_PERGUNTA, false)) viewModel.abrirPergunta()
    }

    override fun onStart() {
        super.onStart()
        viewModel.aoAparecer()
    }

    override fun onStop() {
        super.onStop()
        viewModel.aoSumir()
    }

    companion object {
        private const val ABRIR_PERGUNTA = "abrirPergunta"

        /** Toque na complicação ou no widget: abre no cartão da vez, mesmo com uma resposta aberta. */
        fun toqueNaPergunta(context: Context): PendingIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .putExtra(ABRIR_PERGUNTA, true),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }
}
