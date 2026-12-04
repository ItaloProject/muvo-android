package com.muvo.app.robo

/**
 * Intenções de comando do Robô, sobre texto já normalizado (`RoboScreenReader.norm`: minúsculo, sem acento).
 * Todas as palavras têm limite (`\b`) para não casar dentro de outras, como "quero vender" ou "balanço".
 * Compartilhado pelo Muvo Gênio (Plano) e pelo painel do Robô (PiP).
 */
object RoboIntents {
    val ATUALIZAR = Regex(
        """\b(atualiz\w*|sincroniz\w*|import(a|e|ar|ando)|puxar|puxe|registr\w*|lanc(a|e|ar|ando)|gravar|salvar)\b.*\b(rendimentos?|saldos?|invest\w*|banco|valor(es)?|contas?|tudo)\b|^(os |meus )?rendimentos?$|\bquanto rendeu\b|^(atualizar|sincronizar)$""",
    )

    val VER = Regex(
        """\b(o que|oque|que|quais|qual)\b.*\b(ve|vendo|enxerg\w*|aparec\w*|tela)\b|\b(que|qual|quais)\b.*\b(valor|valores|saldo|banco)\b.*\b(tela|aqui|vendo|aparec\w*)\b|\b(veja|ver|ve|ler|le|leia)\b.*\b(a |essa |esta |minha |sua )?tela\b|\b(ta|esta|estao) vendo\b|\bquais valores\b|\bler valores\b|\bque banco\b""",
    )

    val CONFIRMAR = Regex(
        """^(sim|confirm\w*|aplic\w*|pode (atualizar|aplicar|gravar)|grav\w*|atualiz\w+ (tudo|isso|agora)|pode|manda ver|isso)$""",
    )

    val ENCERRAR_LIVE = Regex(
        """\b(tchau|ate logo|ate mais)\b|\b(encerrar|encerra|parar|desligar|finalizar|sair|para de falar)\b.*\b(live|conversa|voz|robo|muvo)\b|^(encerrar|encerra|parar|desligar|finalizar|sair)[\s.!?]*$""",
    )

    val DEPURADOR = Regex(
        """\b(depurador|depurar|debug)\b|\bo que (voce )?(nao )?(soube|sabe|respondeu|entendeu)\b|\bperguntas? sem resposta\b|\bnao (respondeu|soube responder)\b""",
    )

    val EXPORTAR = Regex(
        """\b(exportar|exporta|baixar|baixa|enviar|envia|manda|mande|gerar|gera|quero|me de)\b.*\b(conhecimento|arquivo|licoes|aprendizado)\b""",
    )

    val FALA_DA_TELA = Regex(
        """\b(tela|valor|valores|enxerg\w*|vendo|aparec\w*|mostra|banco|nubank|inter|itau|bradesco|santander|picpay|caixa|mercado pago)\b""",
    )

    private val SEM_IA = Regex("""\bposso ajudar sem\b|\bsem (a |uma )?(inteligencia|ia)\b""")

    /** Resposta de contingência do servidor quando o assistente de IA não respondeu. */
    fun ehFallbackSemIa(resposta: String): Boolean =
        resposta.isBlank() || SEM_IA.containsMatchIn(RoboScreenReader.norm(resposta))
}
