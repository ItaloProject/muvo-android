package com.muvo.app.genie

private val N = NUMBER_RE

fun canonicalize(input: String): String {
    var t = " $input "
    fun sub(re: Regex, rep: String) { t = t.replace(re, rep) }

    // Dinheiro: "50 conto", "80 pila", "2 barão"
    sub(Regex("""(\d+)\s*(?:baroes|barao)\b"""), "$1 mil")
    sub(Regex("""\bum barao\b"""), "1 mil")
    sub(Regex("""($N)\s*(?:contos?|pilas?|mangos?|paus?|reais|real|dinheiros?|pratas?)\b"""), "$1")
    sub(Regex("""\b(?:uns|umas|tipo|mais ou menos|cerca de|uns? \d+ e pouco)\s+(?=\d)"""), "")
    t = t.trim()

    // Começos que só introduzem o pedido
    sub(Regex("""^(?:anota|anote|registra|registre|marca|marque|lanca|lance|coloca|bota|salva|salve)\s+(?:ai\s+)?(?:que\s+)?(?=(?:eu\s+)?(?:gastei|paguei|recebi|comprei|torrei)\b)"""), "")
    sub(Regex("""^(?:registra|registre|anota|anote|lanca|lance)\s+(?:ai\s+)?(?:um|uma)\s+(?:gasto|despesa|compra)\s+de\b"""), "gastei")
    sub(Regex("""^(?:registra|registre|anota|anote|lanca|lance|adiciona|adicione|coloca|coloque)\s+(?:ai\s+)?(?:uma?\s+)?(?:entrada|receita)\s+de\b"""), "recebi")
    sub(Regex("""^eu\s+(?=gastei|paguei|recebi|comprei)"""), "")

    // "marca a luz como paga"
    sub(Regex("""^(?:marca|marque|marcar|deixa|deixe|coloca|coloque)\s+(?:o\s+|a\s+)?(.+?)\s+como\s+pag[oa]s?$"""), "paguei $1")
    sub(Regex("""^(.+?)\s+(?:ja\s+)?(?:esta|ta|tá|foi|ficou)\s+pag[oa]$"""), "paguei $1")

    // Gasto real
    sub(Regex("""^(?:rachei|desembolsei|deixei|larguei|queimei|meti|dei|gastou|gastaram|gastamos|gasto(?!\s+(?:real|reais)$)|tive um gasto de|tive gasto de|fiz uma compra de|fiz um gasto de|fiz uma comprinha de|comprinha de|compra de)\s+"""), "gastei ")
    sub(Regex("""^(?:botei|bota)\s+($N)\s+(?:reais\s+)?de\s+"""), "gastei $1 em ")
    sub(Regex("""^(?:saiu|sairam|foi embora|foram embora)\s+($N)\s+"""), "gastei $1 ")
    sub(Regex("""^(?:pagamos|pago)\s+"""), "paguei ")

    // Renda
    sub(Regex("""^(?:caiu|cairam|pingou|pingaram|recebemos|me pagaram|me mandaram|ganhamos|entraram)\s+"""), "recebi ")

    // Grupo novo
    sub(Regex("""\b(cri[aeo]r?|crie|abr[aei]r?|mont[aeo]r?|faz(?:er)?|faca|nov[oa])\s+(?:um\s+|uma\s+)?(?:pasta|caixinha|envelope|secao|aba|lista|bloco)\b"""), "$1 grupo")

    // Apagar
    sub(Regex("""^(?:joga|jogue|jogar)\s+fora\s+"""), "apagar ")
    sub(Regex("""^(?:tira|tire|tirar)\s+fora\s+"""), "apagar ")
    sub(Regex("""^(?:some com|sumir com|limpa|limpe|limpar|cancela|cancele|cancelar|esquece|esqueca)\s+"""), "apagar ")

    // Adicionar
    sub(Regex("""^por\s+(?=.*\d)"""), "adicionar ")
    sub(Regex("""^(?:bota|bote|botar|joga|jogue|jogar|mete|enfia|soca|anota|anote|anotar|registra|registre|registrar|cadastra|cadastre|cadastrar|acrescenta|acrescente|acrescentar|insere|insira|inserir|salva|salve|salvar|pode por|pode colocar)\s+(?:ai\s+)?"""), "adicionar ")

    // Valor planejado
    sub(Regex("""^(?:o\s+|a\s+)?(?:orcamento|limite|teto|meta|planejado)\s+(?:d[eoa]s?|pro|pra|para o|para a|com)\s+(.+?)\s+(?:e|=|de|sera|fica|vai ser|agora e)?\s*($N)$"""), "muda $1 para $2")
    sub(Regex("""^(?:planejo |pretendo |vou |posso )?gastar\s+(?:no maximo\s+|ate\s+|so\s+)?($N)\s+(?:em|no|na|nos|nas|com|de)\s+(.+)$"""), "muda $2 para $1")
    sub(Regex("""^(?:o\s+|a\s+)?(.+?)\s+(?:subiu|aumentou|baixou|diminuiu|mudou|passou)\s+(?:para|pra|pro)\s+($N)$"""), "muda $1 para $2")

    // Consultas
    sub(Regex("""^(?:to|tô|estou|fiquei|vou ficar|ja estou|ja to)\s+no\s+(?:vermelho|azul|negativo|positivo)$"""), "quanto sobra")
    sub(Regex("""^(?:quanto|qto|qnto)\s+(?:eu\s+)?(?:ainda\s+)?(?:tenho\s+)?(?:livre|disponivel|sobrando)$"""), "quanto sobra")
    sub(Regex("""^(?:quanto|qto)\s+(?:da|dá)\s+(?:pra|para)\s+gastar(?:\s+hoje|\s+por dia)?$"""), "quanto posso gastar por dia")
    sub(Regex("""^(?:como\s+(?:estao|tao|anda|andam|vai|vao|esta|ta)\s+(?:as\s+|os\s+|a\s+|o\s+)?(?:minhas\s+|meus\s+|minha\s+|meu\s+)?(?:contas|financas|gastos|mes|orcamento|planejamento)|balanco(?:\s+do mes)?|situacao(?:\s+do mes)?|panorama(?:\s+do mes)?)$"""), "resumo")

    return t.replace(Regex("""\s+"""), " ").trim()
}

enum class Intent {
    ADD, SPEND, INCOME, CREATE_GROUP, REMOVE, SOBRA, DIA, RESUMO, MAIORES
}

private data class IntentSpec(val keys: Regex, val phrases: List<String>)

private val BANK = mapOf(
    Intent.ADD to IntentSpec(
        keys = Regex("""\b(adicion\w*|coloc\w*|inclu\w*|planej\w*|item|itens|lanc\w*|cadastr\w*|novo item)\b"""),
        phrases = listOf("adicionar netflix 55", "colocar aluguel 1800 em casa", "novo item academia 120", "planejar mercado 900", "incluir luz 200 na casa"),
    ),
    Intent.SPEND to IntentSpec(
        keys = Regex("""\b(gast\w*|pag(?:uei|amos|ou|aram)|compr\w*|torrei|saiu|despesa)\b"""),
        phrases = listOf("gastei 50 no mercado", "paguei a luz", "comprei 30 de pao", "torrei 80 no ifood", "uma compra de 35 na farmacia", "despesa de 20 com uber"),
    ),
    Intent.INCOME to IntentSpec(
        keys = Regex("""\b(receb\w*|salario|renda|receita|freela|ganhei|entrou|bonus|pagamento recebido|pix recebido)\b"""),
        phrases = listOf("recebi 800 de freela", "salario de 5000", "entrou 300 de pix", "ganhei 200 de bonus", "renda extra de 400"),
    ),
    Intent.CREATE_GROUP to IntentSpec(
        keys = Regex("""\b(grupo|grupos|categoria|categorias)\b"""),
        phrases = listOf("criar grupo lazer", "novo grupo viagem", "abrir uma categoria saude", "quero um grupo pets"),
    ),
    Intent.REMOVE to IntentSpec(
        keys = Regex("""\b(apag\w*|exclu\w*|remov\w*|delet\w*|tira\w*)\b"""),
        phrases = listOf("apagar netflix", "excluir o item academia", "remover luz", "tirar o spotify"),
    ),
    Intent.SOBRA to IntentSpec(
        keys = Regex("""\b(sobr\w*|livre|saldo|resta\w*|vermelho|azul)\b"""),
        phrases = listOf("quanto sobra", "quanto ainda tenho livre", "qual meu saldo do mes", "quanto resta"),
    ),
    Intent.DIA to IntentSpec(
        keys = Regex("""\b(por dia|diari\w*|hoje|semana)\b"""),
        phrases = listOf("quanto posso gastar por dia", "quanto da pra gastar hoje", "limite diario"),
    ),
    Intent.RESUMO to IntentSpec(
        keys = Regex("""\b(resumo|balanco|situacao|panorama|como estou)\b"""),
        phrases = listOf("resumo do mes", "como esta meu mes", "balanco do mes"),
    ),
    Intent.MAIORES to IntentSpec(
        keys = Regex("""\b(maior\w*|mais gasto|onde gasto|onde mais)\b"""),
        phrases = listOf("meus maiores gastos", "onde estou gastando mais", "onde mais gasto"),
    ),
)

private fun trigrams(s: String): Set<String> {
    val p = "  $s "
    val out = LinkedHashSet<String>()
    for (i in 0 until p.length - 2) {
        out.add(p.substring(i, i + 3))
    }
    return out
}

private fun dice(a: Set<String>, b: Set<String>): Double {
    var hit = 0
    for (x in a) if (x in b) hit++
    val denom = a.size + b.size
    return if (denom == 0) 0.0 else (2.0 * hit) / denom
}

fun guessIntent(t: String): Intent? {
    val shape = t.replace(Regex(N), "50")
    val grams = trigrams(shape)
    val scores = Intent.entries.map { intent ->
        val spec = BANK.getValue(intent)
        val sim = spec.phrases.maxOf { dice(grams, trigrams(it)) }
        intent to ((if (spec.keys.containsMatchIn(t)) 0.6 else 0.0) + 0.4 * sim)
    }.sortedByDescending { it.second }
    val best = scores[0]
    val second = scores[1]
    return if (best.second >= 0.6 && best.second - second.second >= 0.12) best.first else null
}

private val STOP_WORDS = setOf(
    "de", "do", "da", "dos", "das", "no", "na", "nos", "nas", "em", "com", "pra", "pro", "para", "o", "a", "os", "as",
    "um", "uma", "uns", "umas", "e", "ai", "que", "meu", "minha", "meus", "minhas", "r$", "valor", "item", "grupo",
    "categoria", "hoje", "ontem", "agora", "la", "aqui", "ja", "tambem", "mais", "eu", "me", "por", "favor", "isso", "esse", "essa",
)

data class ExtractedSlots(val value: Double?, val group: String?, val name: String)

private val RE_NUM_FIND = Regex(N)
private val RE_NON_WORD_ONLY = Regex("""^\W+$""")
private val RE_PREP_BEFORE = Regex("""^(no|na|em|grupo|categoria)$""")

fun extractSlots(t: String, groups: List<String>, verbs: Regex): ExtractedSlots {
    val nums = RE_NUM_FIND.findAll(t).toList()
    val value = if (nums.isNotEmpty()) parseNumber(nums.last().value) else null
    var rest = t.replace(RE_NUM_FIND, " ")
    var group: String? = null
    for (g in groups.sortedByDescending { it.length }) {
        val ng = normalize(g)
        val re = Regex("""\b${Regex.escape(ng)}s?\b""")
        if (re.containsMatchIn(rest)) {
            group = g
            rest = rest.replace(re, " ")
            break
        }
    }
    if (group == null) {
        val words = rest.split(" ").toMutableList()
        for (g in groups) {
            val ng = normalize(g)
            val idx = words.indexOfFirst { it.length >= 4 && similar(it, ng) }
            if (idx >= 0 && RE_PREP_BEFORE.matches(words.getOrNull(idx - 1) ?: "")) {
                group = g
                words.removeAt(idx)
                rest = words.joinToString(" ")
                break
            }
        }
    }
    val name = rest
        .replace(verbs, " ")
        .split(" ")
        .filter { it.isNotEmpty() && it !in STOP_WORDS && !RE_NON_WORD_ONLY.matches(it) }
        .joinToString(" ")
        .trim()
    return ExtractedSlots(value, group, name)
}

object IntentVerbs {
    val ADD = Regex("""\b(adicion\w*|coloc\w*|inclu\w*|planej\w*|lanc\w*|cadastr\w*|nov[oa])\b""")
    val SPEND = Regex("""\b(gast\w*|pag(?:uei|amos|ou|aram)|compr\w*|torrei|saiu|despesa|comprinha)\b""")
    val INCOME = Regex("""\b(receb\w*|ganhei|entrou|caiu|renda|receita)\b""")
    val CREATE_GROUP = Regex("""\b(cri\w*|nov[oa]s?|abr\w*|mont\w*|quero|grupos?|categorias?)\b""")
    val REMOVE = Regex("""\b(apag\w*|exclu\w*|remov\w*|delet\w*|tira\w*)\b""")
}
