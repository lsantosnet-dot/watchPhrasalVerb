package dev.leo.phrasalverb.dados

import java.io.InputStream
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class Cartao(
    val id: Int,
    val verbo: String,
    val particula: String,
    val frase: String,
    val sentido: String,
    val traducao: String,
)

fun lerCartoes(entrada: InputStream): List<Cartao> =
    Json.decodeFromString(entrada.readBytes().decodeToString())
