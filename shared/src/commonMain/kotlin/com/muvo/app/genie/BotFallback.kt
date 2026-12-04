package com.muvo.app.genie

private val SEM_IA = Regex("""\bposso ajudar sem\b|\bsem (a |uma )?(inteligencia|ia)\b""")

/** Resposta de contingência do servidor quando o assistente de IA não respondeu. */
fun ehFallbackSemIa(resposta: String): Boolean =
    resposta.isBlank() || SEM_IA.containsMatchIn(normalize(resposta))
