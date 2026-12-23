package dev.leo.phrasalverb

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.launch

/**
 * Atualiza complicação e widget pouco depois da meia-noite. O alarme é inexato e não acorda o
 * relógio, por isso dispensa permissão. Cada superfície o remarca ao ser desenhada; sem nenhuma
 * delas em uso, ele deixa de existir.
 */
class ViradaDoDia : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as PhrasalApp
        val pendente = goAsync()
        app.escopo.launch {
            try {
                app.atualizarSuperficiesAgora()
            } finally {
                pendente.finish()
            }
        }
    }

    companion object {
        private const val FOLGA_MS = 60_000L
        private const val JANELA_MS = 10 * 60_000L

        fun agendar(app: PhrasalApp) {
            val alarme = PendingIntent.getBroadcast(
                app, 0, Intent(app, ViradaDoDia::class.java),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            app.getSystemService(AlarmManager::class.java).setWindow(
                AlarmManager.RTC, app.repositorio.inicioDeAmanha() + FOLGA_MS, JANELA_MS, alarme,
            )
        }
    }
}
