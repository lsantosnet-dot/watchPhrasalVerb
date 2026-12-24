package dev.leo.phrasalverb.widget

import dev.leo.phrasalverb.dados.Cartao
import kotlin.math.min

/** Ajusta o conteúdo ao cartão do widget; quando falta altura, a frase é a primeira a ser cortada. */
data class MedidasDoWidget(val nomeSp: Float, val linhasDaFrase: Int) {
    companion object {
        const val DETALHE_SP = 12f
        const val FRASE_SP = 13f
        const val ESPACO_DP = 6f
        private const val NOME_MAXIMO_SP = 27f
        private const val NOME_MAXIMO_DP = 30f
        private const val ENTRELINHA = 1.22f

        /** Largura média de uma letra em negrito, com folga para a fonte do relógio. */
        private const val LARGURA_DA_LETRA = 0.6f

        fun calcular(larguraDp: Float, alturaDp: Float, fonte: Float, cartao: Cartao?): MedidasDoWidget {
            if (cartao == null) return MedidasDoWidget(NOME_MAXIMO_SP, 0)
            val letras = cartao.verbo.length + cartao.particula.length
            val nomeDp = min(min(NOME_MAXIMO_SP * fonte, NOME_MAXIMO_DP), (larguraDp - ESPACO_DP) / (letras * LARGURA_DA_LETRA))
            val sobra = alturaDp - 2f - (DETALHE_SP * fonte + nomeDp) * ENTRELINHA
            val linhas = (sobra / (FRASE_SP * fonte * ENTRELINHA)).toInt()
            return MedidasDoWidget(nomeDp / fonte, linhas.coerceIn(0, 2))
        }
    }
}

/** Divide o texto em até [linhas] linhas que caibam em [largura]; o que sobrar vira reticências. */
internal fun quebrar(texto: String, linhas: Int, largura: Float, medir: (String) -> Float): List<String> {
    val saida = mutableListOf<String>()
    var resto = texto.split(' ')
    while (resto.isNotEmpty() && saida.size < linhas) {
        var n = 1
        while (n < resto.size && medir(resto.take(n + 1).joinToString(" ")) <= largura) n++
        val linha = resto.take(n).joinToString(" ")
        resto = resto.drop(n)
        val sobra = resto.isNotEmpty() && saida.size == linhas - 1
        saida += if (sobra || medir(linha) > largura) cortar(linha, largura, medir) else linha
    }
    return saida
}

private fun cortar(linha: String, largura: Float, medir: (String) -> Float): String {
    var corte = linha
    while (corte.isNotEmpty() && medir("$corte…") > largura) corte = corte.dropLast(1)
    return corte.trimEnd() + "…"
}
