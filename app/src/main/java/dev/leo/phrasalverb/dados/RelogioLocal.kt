package dev.leo.phrasalverb.dados

import java.time.Clock
import java.time.Instant
import java.time.ZoneId

/** Como `Clock.systemDefaultZone()`, mas acompanha a troca de fuso com o app aberto. */
object RelogioLocal : Clock() {
    override fun getZone(): ZoneId = ZoneId.systemDefault()
    override fun withZone(zone: ZoneId): Clock = system(zone)
    override fun instant(): Instant = Instant.now()
}
