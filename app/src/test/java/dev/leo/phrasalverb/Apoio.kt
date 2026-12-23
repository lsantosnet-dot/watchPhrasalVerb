package dev.leo.phrasalverb

import dev.leo.phrasalverb.dados.Cartao
import dev.leo.phrasalverb.dados.lerCartoes
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

fun cartoesReais(): List<Cartao> =
    File("src/main/assets/phrasal_verbs.json").inputStream().use(::lerCartoes)

class RelogioFalso(var dia: LocalDate = LocalDate.of(2026, 12, 23)) : Clock() {
    override fun getZone(): ZoneId = ZoneOffset.UTC
    override fun withZone(zone: ZoneId): Clock = this
    override fun instant(): Instant = dia.atTime(10, 0).toInstant(ZoneOffset.UTC)
}
