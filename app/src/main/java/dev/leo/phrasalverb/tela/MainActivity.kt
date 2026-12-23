package dev.leo.phrasalverb.tela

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

    override fun onStart() {
        super.onStart()
        viewModel.aoAparecer()
    }
}
