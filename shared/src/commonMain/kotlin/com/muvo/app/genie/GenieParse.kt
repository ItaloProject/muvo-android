package com.muvo.app.genie

import kotlin.math.pow

private val N = NUMBER_RE
private fun num(s: String?): Double? = if (s.isNullOrBlank()) null else parseNumber(s)

private const val ADD_VERB = """(?:adiciona(?:r)?|adicione|add|coloca(?:r)?|coloque|inclui(?:r)?|inclua|lanca(?:r)?|lance|bota(?:r)?|bote|poe|planeja(?:r)?|planeje|cria(?:r)?\s+(?:o\s+)?item|novo\s+item)"""
private val GROUP_PREP = Regex("""\s+(?:no grupo|na categoria|no grupo de|em|no|na|nos|nas|pro|pra|para o|para a|para)\s+(?:grupo\s+)?""")

private fun cleanName(s: String): String =
    s.replace(Regex("""^(?:o|a|os|as|um|uma|de|do|da|item)\s+"""), "")
        .replace(Regex("""\s+(?:de|do|da|por|no valor de|valor)$"""), "")
        .replace(Regex("""[.,;:!?]+$"""), "")
        .trim()

private fun typeOf(s: String): Pair<String?, String> {
    if (Regex("""\b(fixo|fixa|fixos|fixas|mensal)\b""").containsMatchIn(s)) {
        return "fixo" to s.replace(Regex("""\b(como\s+)?(gasto\s+)?(fixo|fixa|fixos|fixas|mensal)\b"""), " ")
    }
    if (Regex("""\b(variavel|variaveis)\b""").containsMatchIn(s)) {
        return "variavel" to s.replace(Regex("""\b(como\s+)?(gasto\s+)?(variavel|variaveis)\b"""), " ")
    }
    return null to s
}

private data class NameValue(val name: String, val value: Double)

private fun nameAndValue(part: String): NameValue? {
    val p = part.trim()
    Regex("""^(.+?)(?:\s*:\s*|\s+-\s*|\s+(?:por\s+|de\s+|no valor de\s+|=\s*)?)($N)$""").matchEntire(p)?.let { m ->
        val value = num(m.groupValues[2])
        val name = cleanName(m.groupValues[1])
        if (value != null && name.isNotEmpty()) return NameValue(name, value)
    }
    Regex("""^($N)\s+(?:(?:referente|referentes|relativo|relativa)\s+(?:a|ao|aos|as)\s+|ref\.?\s+|para\s+(?:o\s+|a\s+)?|pro\s+|pra\s+|de\s+|do\s+|da\s+|em\s+|no\s+|na\s+|com\s+)?(.+)$""").matchEntire(p)?.let { m ->
        val value = num(m.groupValues[1])
        val name = cleanName(m.groupValues[2])
        if (value != null && name.isNotEmpty() && !name[0].isDigit()) return NameValue(name, value)
    }
    return null
}

private data class ListGroup(val list: String, val group: String?)

private fun splitGroup(body: String, groups: List<String>): ListGroup {
    val matches = GROUP_PREP.findAll(body).toList()
    for (i in matches.indices.reversed()) {
        val m = matches[i]
        val after = body.substring(m.range.last + 1).trim()
        if (after.isEmpty() || Regex("""\d""").containsMatchIn(after)) continue
        val strong = Regex("""^\s+(?:em|no grupo|na categoria|no grupo de)\s+""").containsMatchIn(m.value) ||
            Regex("""grupo\s+$""").containsMatchIn(m.value)
        if (strong || findGroup(after, groups) != null) {
            return ListGroup(body.substring(0, m.range.first).trim(), cleanName(after))
        }
    }
    return ListGroup(body, null)
}

private fun leadingGroup(body: String, groups: List<String>): ListGroup? {
    Regex("""^(?:em|no|na|ao|para)\s+(?:grupo\s+)?([^:\d]+?)\s*:\s*(.+)$""").matchEntire(body)?.let { colon ->
        return ListGroup(colon.groupValues[2].trim(), cleanName(colon.groupValues[1]))
    }
    val m = Regex("""^(?:(?:ao|no|na|para o|para a|pro|pra|em|dentro do|dentro da)\s+)?(?:grupo|categoria)\s+(?:de\s+|do\s+|da\s+|dos\s+|das\s+)?(.+)$""").matchEntire(body)
        ?: return null
    val words = m.groupValues[1].split(" ")
    val firstNum = words.indexOfFirst { Regex("""\d""").containsMatchIn(it) }
    val maxLen = minOf(3, if (firstNum == -1) words.size - 1 else firstNum)
    if (maxLen < 1) return null
    val same = { a: String, b: String -> normalize(a).removeSuffix("s") == normalize(b).removeSuffix("s") }
    var take = 1
    for (k in maxLen downTo 2) {
        val cand = words.subList(0, k).joinToString(" ")
        if (groups.any { same(it, cand) }) {
            take = k
            break
        }
    }
    val list = words.subList(take, words.size).joinToString(" ").trim()
    return if (list.isNotEmpty()) ListGroup(list, cleanName(words.subList(0, take).joinToString(" "))) else null
}

private fun prefixGroup(body: String, groups: List<String>): Pair<String, String>? {
    val m = Regex("""^(?:em|no|na|ao|pro|pra|para o|para a|para|dentro do|dentro da)\s+(.+)$""").matchEntire(body) ?: return null
    val words = m.groupValues[1].split(" ")
    val same = { a: String, b: String -> normalize(a).removeSuffix("s") == normalize(b).removeSuffix("s") }
    for (k in minOf(3, words.size - 1) downTo 1) {
        val cand = words.subList(0, k).joinToString(" ")
        if (Regex("""\d""").containsMatchIn(cand)) continue
        val hit = groups.find { same(it, cand) }
            ?: if (k == 1 && cand.length >= 4) groups.find { similar(normalize(cand), normalize(it)) } else null
        if (hit != null) return cand to words.subList(k, words.size).joinToString(" ")
    }
    return null
}

private const val VALUE_CUE = """(?:(?:com|no|pelo|por)\s+(?:o\s+)?valor\s+(?:de\s+)?|valor\s+(?:de\s+)?|custando\s+|por\s+|r\$\s*|=\s*)"""

private data class PickedValue(val value: Double?, val text: String, val ambiguous: Boolean)

private fun pickValue(text: String): PickedValue {
    val all = Regex(N).findAll(text).toList()
    if (all.isEmpty()) return PickedValue(null, text, false)
    fun cut(m: MatchResult, v: String) = PickedValue(
        num(v),
        "${text.substring(0, m.range.first)} ${text.substring(m.range.last + 1)}",
        false,
    )
    val cued = Regex("""\s*$VALUE_CUE($N)(?:\s*reais)?""").findAll(text).lastOrNull()
    if (cued != null) return cut(cued, cued.groupValues[1])
    val last = Regex("""\s*(?:de\s+)?($N)(?:\s*reais)?\s*$""").find(text)
    fun inName(m: MatchResult): Boolean =
        Regex("""\b(?:item|numero|parcela)\s*$""").containsMatchIn(text.substring(0, m.range.first))
    if (last != null && all.dropLast(1).all(::inName)) return cut(last, last.groupValues[1])
    if (all.size == 1) {
        val one = Regex("""\s*(?:de\s+)?($N)(?:\s*reais)?""").find(text)!!
        return cut(one, one.groupValues[1])
    }
    return PickedValue(null, text, true)
}

private val FILLER = Regex("""^\s*(?:(?:(?:ess[ea]|est[ea]|aquel[ea]|o|um|uma|nov[oa])\s+)?(?:item|gasto|despesa)|(?:essa|esta|aquela)\s+conta)\b\s*(?:chamad[oa]\s+|de nome\s+|com (?:o )?nome(?: de)?\s+)?""")

private data class KwItem(val name: String, val value: Double?, val group: String)

private fun keywordItem(body: String, groups: List<String>): KwItem? {
    if (!Regex("""\b(?:(?:no|na|ao|para o|para a|pro|pra|em|dentro do|dentro da)\s+)?(?:grupo|categoria)\s+(?:de\s+|do\s+|da\s+)?(.+)$""").containsMatchIn(body)) {
        return null
    }
    val picked = pickValue(body)
    if (picked.ambiguous) return null
    val value = picked.value
    val text = picked.text
    val g = Regex("""\b(?:(?:no|na|ao|para o|para a|pro|pra|em|dentro do|dentro da)\s+)?(?:grupo|categoria)\s+(?:de\s+|do\s+|da\s+)?(.+)$""").find(text)
        ?: return null
    val before = text.substring(0, g.range.first).trim()
    val tail = g.groupValues[1].trim()
    val sep = Regex("""\s*(?:\s-\s|-\s|\s-|:|,|;|\s+com\s+|\s+referente\s+(?:a|ao)\s+|\s+chamad[oa]\s+|\s+de nome\s+)\s*""").find(tail)
    val group: String
    val after: String
    if (sep != null && sep.range.first > 0) {
        group = tail.substring(0, sep.range.first).trim()
        after = tail.substring(sep.range.last + 1).trim()
    } else {
        val words = tail.split(" ")
        val same = { a: String, b: String -> normalize(a).removeSuffix("s") == normalize(b).removeSuffix("s") }
        var take = 1
        for (k in minOf(3, words.size) downTo 2) {
            if (groups.any { same(it, words.subList(0, k).joinToString(" ")) }) {
                take = k
                break
            }
        }
        group = words.subList(0, take).joinToString(" ")
        after = words.subList(take, words.size).joinToString(" ")
    }
    var name = cleanName(
        "$before $after"
            .replace(FILLER, " ")
            .replace(Regex("""^\s*(?:-|:)\s*|\s*(?:-|:)\s*$"""), " ")
            .replace(Regex("""\b(?:referente|relativo|relativa)\s+(?:a|ao|as|aos)\b"""), " ")
            .replace(Regex("""\s+com\s*$"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim(),
    ).replace(Regex("""^(?:-|:)\s*"""), "")
    if (Regex("""^[\d\s.,-]+$""").matches(name) && Regex("""\bitem\b""").containsMatchIn(before)) {
        name = "item ${name.replace(Regex("""[\s.,-]+$"""), "")}"
    }
    return KwItem(name, value, cleanName(group))
}

fun findGroup(name: String, groups: List<String>): String? {
    val n = normalize(name).replace(Regex("""^grupo\s+"""), "")
    if (n.isEmpty()) return null
    val norm = groups.map { it to normalize(it) }
    return norm.find { it.second == n }?.first
        ?: norm.find { it.second.removeSuffix("s") == n.removeSuffix("s") }?.first
        ?: norm.find { it.second.startsWith(n) || n.startsWith(it.second) }?.first
        ?: norm.find { similar(n, it.second) }?.first
}

private fun splitList(s: String): List<String> =
    s.split(Regex("""\s*(?:,(?!\d)|;|\s+e\s+(?=[a-z\d]))\s*"""))
        .map { it.trim() }
        .filter { it.isNotEmpty() }

private fun rateFrom(s: String): Pair<Double, String>? {
    if (Regex("""($N)\s*%\s*do\s*cdi""").containsMatchIn(s)) return null
    val m = Regex("""($N)\s*%\s*(ao mes|a\.?m\.?|mensal|por mes|ao ano|a\.?a\.?|anual|por ano)?""").find(s) ?: return null
    val r = num(m.groupValues[1]) ?: return null
    val anual = Regex("""ano|a\.?a|anual""").containsMatchIn(m.groupValues[2])
    return if (anual) {
        ((1.0 + r / 100.0).pow(1.0 / 12.0) - 1.0) to "${fmtPct(r)} ao ano"
    } else {
        (r / 100.0) to "${fmtPct(r)} ao mês"
    }
}

private fun monthsFrom(s: String): Int? {
    val m = Regex("""(\d+)\s*(meses|mes|anos|ano)\b""").find(s) ?: return null
    val n = m.groupValues[1].toIntOrNull() ?: return null
    return n * if (m.groupValues[2].startsWith("ano")) 12 else 1
}

fun fmtPct(n: Double): String = "${fmt(n)}%"

fun parseGenie(input: String, groups: List<String>, cdiAnual: Double): GenieCmd {
    val raw = input.replace('−', '-').replace('–', '-')
    val orig = raw.replace(Regex("""\s+"""), " ").trim()
    val t = normalize(raw).replace(Regex("""[?!.]+$"""), "").trim()
    if (t.isEmpty()) return GenieCmd.Unknown
    chatTopic(raw)?.let { return GenieCmd.Chat(it) }
    val terms = findTerms(raw)
    if (terms.isNotEmpty()) return GenieCmd.Term(terms.map { it.id })

    val normOrig = normalize(orig)
    fun recover(frag: String): String {
        val i = t.indexOf(frag)
        return if (i >= 0 && normOrig.startsWith(t) && i + frag.length <= orig.length) {
            orig.substring(i, i + frag.length)
        } else frag
    }

    return when (val cmd = parseNormalized(t, groups, cdiAnual)) {
        is GenieCmd.AddItems -> cmd.copy(
            items = cmd.items.map { it.copy(name = capitalize(recover(it.name.lowercase()))) },
            group = cmd.group?.let(::recover),
        )
        is GenieCmd.CreateGroups -> cmd.copy(names = cmd.names.map(::recover))
        is GenieCmd.AddIncome -> cmd.copy(description = capitalize(recover(cmd.description.lowercase())))
        is GenieCmd.Spend -> cmd.copy(name = recover(cmd.name))
        is GenieCmd.SetPlanned -> cmd.copy(name = capitalize(recover(cmd.name)))
        is GenieCmd.Remove -> cmd.copy(target = recover(cmd.target))
        is GenieCmd.DraftItem -> cmd.copy(
            name = cmd.name?.let { capitalize(recover(it)) },
            group = cmd.group?.let(::recover),
        )
        is GenieCmd.DraftSpend -> cmd.copy(name = recover(cmd.name))
        is GenieCmd.DraftIncome -> cmd.copy(description = cmd.description?.let { capitalize(recover(it)) })
        else -> cmd
    }
}

private fun stripPolite(t: String): String {
    var s = t
    repeat(3) {
        s = s
            .replace(Regex("""^(?:ei|oi|ola|opa|genio|muvo|muvo genio)\s*[,:]?\s+"""), "")
            .replace(Regex("""^(?:por favor|pfv|pf)\s*,?\s+"""), "")
            .replace(Regex("""^(?:eu\s+)?(?:quero|queria|gostaria de|preciso|vou|vamos|pode|poderia|podia|consegue|me ajuda a|ajuda a|bora|tem como)\s+"""), "")
            .replace(Regex("""^(?:me\s+)?(?:ajuda|ajude)\s+a\s+"""), "")
            .replace(Regex("""\s*,?\s*(?:por favor|pfv|pf|obrigad[oa]|valeu)$"""), "")
            .trim()
    }
    return s.ifEmpty { t }
}

private val CREATE_GROUP = Regex("""\b(?:cri[aeo]r?|crie|abr[aei]r?|mont[aeo]r?|faz(?:er)?|faca)\b.*\b(?:grupos?|categorias?)\b|\b(?:nov[oa]s?)\s+(?:grupos?|categorias?)\b|\b(?:grupos?|categorias?)\s+nov[oa]s?\b|\b(?:adiciona\w*|add|inclui\w*|coloca\w*)\s+(?:um\s+|o\s+)?(?:grupos?|categorias?)\b""")
private val ACTION_WITH_VALUE = Regex("""^(?:$ADD_VERB|gastei|gastamos|paguei|pagamos|comprei|compramos|lancei|recebi|entrou|ganhei|(?:muda|altera|atualiza|ajusta|troca|corrig)\w*)\b|\bagora\s+(?:e|custa|fica|vale)\b""")
private val PAID = Regex("""\s*[,;-]?\s*(?:e\s+)?(?:(?:coloca(?:r)?|coloque|bota(?:r)?|bote|poe|marca(?:r)?|marque|lanca(?:r)?|lance|deixa(?:r)?|deixe)\s+)?(?:(?:tambem|ja)\s+)?(?:(?:como|no|em|com)\s+(?:o\s+)?(?:(?:planejado|previsto)\s+e\s+)?(?:gasto\s+|valor\s+)?real|(?:gasto|valor)\s+real|planejado\s+e\s+real|ja\s+(?:foi\s+)?(?:pag[oa]s?|gast[oa]s?)|ja\s+(?:paguei|gastei))\b""")

private fun parseNormalized(input: String, groups: List<String>, cdiAnual: Double): GenieCmd {
    val t = canonicalize(fixTypos(stripPolite(input)))
    val paid = PAID.find(t)
    if (paid != null && paid.range.first > 0) {
        val rest = "${t.substring(0, paid.range.first)} ${t.substring(paid.range.last + 1)}"
            .replace(Regex("""\s+"""), " ").trim()
        val cmd = parseWithMath(rest, groups, cdiAnual)
        if (cmd is GenieCmd.AddItems) return cmd.copy(paid = true)
    }
    return parseWithMath(t, groups, cdiAnual)
}

private fun parseWithMath(t: String, groups: List<String>, cdiAnual: Double): GenieCmd {
    if (!ACTION_WITH_VALUE.containsMatchIn(t) || looksLikeMath(t)) return parseRules(t, groups, cdiAnual)
    val folded = foldMath(t)
    val cmd = parseRules(folded.text, groups, cdiAnual)
    if (folded.exprs.isEmpty()) return cmd
    fun calcOf(v: Double?): String? = folded.exprs.find { it.value == v }?.expr
    return when (cmd) {
        is GenieCmd.AddItems -> cmd.copy(items = cmd.items.map { x -> calcOf(x.value)?.let { x.copy(calc = it) } ?: x })
        is GenieCmd.Spend -> calcOf(cmd.value)?.let { cmd.copy(calc = it) } ?: cmd
        is GenieCmd.SetPlanned -> calcOf(cmd.value)?.let { cmd.copy(calc = it) } ?: cmd
        else -> cmd
    }
}

private val REAL_OFF = Regex("""^(?:(?:para|pare|parar|chega|desliga|desligar|desative|desativar|cancela|cancelar|sai|sair)\b.*\b(?:reais|real)\b|(?:volta|voltar|volte)\b.*\bplanejado\b|(?:modo\s+)?so\s+(?:o\s+)?planejado|modo planejado)""")
private val REAL_ON = Regex("""\b(?:reais|real)\b""")
private val REAL_ON_CUE = Regex("""^(?:considere|considera|considerar|trate|trata|tratar|lance|lanca|lancar|coloque|coloca|colocar|marque|marca|marcar|registre|registra|deixe|deixa|bota|bote|a partir de agora|daqui pra frente|daqui para frente|de agora em diante|agora|modo|tudo|todos|todas|os proximos|as proximas)\b""")
private val REAL_ON_SCOPE = Regex("""\b(?:tod[oa]s|tudo|seguintes|proxim[oa]s|a partir|daqui|agora|em diante|modo|tambem|itens|coisas|gastos|lancamentos|compras|contas|despesas)\b""")
private val FOCUS_SCOPE = Regex("""\b(?:(?:tod[oa]s\s+)?(?:os\s+|as\s+)?(?:proxim[oa]s|seguintes)|a partir de agora|daqui (?:pra|para) frente|de agora em diante|ate eu (?:falar|dizer)|enquanto)\b""")
private val FOCUS_THINGS = Regex("""\b(?:itens|item|coisas|gastos|lancamentos|compras|contas|despesas)\b""")
private val FOCUS_OFF = Regex("""^(?:(?:pode\s+)?(?:parar|pare|para|chega|sair|sai|saia|solta|desliga|cancela|volta|voltar|volte|libera|libere)\b)""")

private fun mentionedGroup(t: String, groups: List<String>): String? {
    val byName = groups
        .map { it to normalize(it).removeSuffix("s") }
        .sortedByDescending { it.second.length }
        .find { (_, g) -> g.length >= 3 && Regex("""\b${Regex.escape(g)}s?\b""").containsMatchIn(t) }
    if (byName != null) return byName.first
    val m = Regex("""\bgrupo\s+(?:de\s+|do\s+|da\s+)?([a-z]+)""").find(t)
    return m?.let { findGroup(it.groupValues[1], groups) }
}

private fun parseRules(t: String, groups: List<String>, cdiAnual: Double): GenieCmd {
    if (Regex("""^(?:ajuda|help|o que (?:voce|vc) faz|o que (?:voce|vc) sabe(?: fazer)?|comandos|exemplos|como (?:te )?uso|como funciona)$""").matches(t)) {
        return GenieCmd.Help
    }
    parseFinance(t)?.let { return GenieCmd.Finance(it) }
    if (isPassiveIncomeQuestion(t) || isYieldQuestion(t)) return GenieCmd.Unknown

    if (!Regex("""\d""").containsMatchIn(t)) {
        if (Regex("""^(?:volta|voltar|volte)\s+(?:ao|pro|para o)\s+normal$|^modo normal$""").matches(t)) {
            return GenieCmd.Focus(null, reset = true)
        }
        val g = mentionedGroup(t, groups)
        if (FOCUS_OFF.containsMatchIn(t) && (g != null || Regex("""\b(?:grupo|foco)\b""").containsMatchIn(t)) && !REAL_ON.containsMatchIn(t)) {
            return GenieCmd.Focus(null)
        }
        if (g != null && FOCUS_SCOPE.containsMatchIn(t) && (FOCUS_THINGS.containsMatchIn(t) || REAL_ON.containsMatchIn(t) || Regex("""\b(?:considere|considera|coloque|coloca|lance|lanca|joga|jogue|bota|bote)\b""").containsMatchIn(t))) {
            return GenieCmd.Focus(g, real = REAL_ON.containsMatchIn(t))
        }
    }

    if (REAL_OFF.containsMatchIn(t)) return GenieCmd.RealMode(false)
    if (REAL_ON.containsMatchIn(t) && REAL_ON_CUE.containsMatchIn(t) && REAL_ON_SCOPE.containsMatchIn(t) && !Regex("""\d""").containsMatchIn(t)) {
        return GenieCmd.RealMode(true)
    }
    if (Regex("""^(?:(?:coloca|coloque|lanca|lance|marca|marque|deixa|deixe)\s+)?(?:como\s+)?(?:(?:planejado\s+e\s+)?(?:gasto|valor)\s+)?(?:real|reais)$""").matches(t) && t != "real" && t != "reais") {
        return GenieCmd.RealMode(true)
    }

    // Grupo novo
    if (CREATE_GROUP.containsMatchIn(t) && !Regex("""\b(?:apag|exclu|remov|delet)""").containsMatchIn(t)) {
        var after = t.replace(Regex("""^.*?\b(?:grupos?|categorias?)\b\s*"""), "")
        repeat(3) {
            after = after.replace(Regex("""^(?:nov[oa]s?|chamad[oa]s?|com (?:o )?nome(?: de)?|de nome|nome|com|de|do|da|para|pra|:|-)\s*"""), "").trim()
        }
        val names = splitList(after.replace(Regex("""["“”'‘’]"""), "")).map(::cleanName).filter { it.isNotEmpty() }
        return GenieCmd.CreateGroups(names)
    }

    // Renda pelo nome
    Regex("""^(?:minha\s+|meu\s+)?(salario|renda|receita|freela|bonus|comissao|decimo terceiro|pro labore|pensao|aposentadoria)\s+(?:(?:do mes|deste mes|desse mes)\s+)?(?:e\s+|de\s+|foi\s+|=\s*|:\s*)?($N)$""").matchEntire(t)?.let { m ->
        val value = num(m.groupValues[2])
        if (value != null && value > 0) {
            val desc = if (m.groupValues[1] == "renda" || m.groupValues[1] == "receita") "Renda" else capitalize(m.groupValues[1])
            return GenieCmd.AddIncome(desc, value)
        }
    }

    // Apagar
    Regex("""^(?:apaga|apagar|apague|exclui|excluir|exclua|remove|remover|remova|deleta|deletar|delete|tira|tirar|tire)\s+(?:o\s+|a\s+)?(?:(grupo|categoria|item)\s+(?:de\s+|do\s+|da\s+)?)?(.+)$""").matchEntire(t)?.let { m ->
        val target = cleanName(m.groupValues[2].replace(Regex("""["“”'‘’]"""), ""))
        if (target.isNotEmpty()) {
            val what = when {
                m.groupValues[1] == "item" -> "item"
                m.groupValues[1].isNotEmpty() -> "group"
                else -> null
            }
            return GenieCmd.Remove(target, what)
        }
    }

    // Mudar valor planejado
    val setMatch = Regex("""^(?:muda|mudar|mude|altera|alterar|altere|atualiza|atualizar|atualize|ajusta|ajustar|ajuste|troca|trocar|troque|corrige|corrigir|corrija)\s+(?:o\s+|a\s+)?(?:valor\s+(?:planejado\s+)?(?:d[eoa]s?\s+)?)?(.+?)\s+(?:para|pra|pro|=)\s+($N)$""").matchEntire(t)
        ?: Regex("""^(?:o\s+|a\s+)?(.+?)\s+agora\s+(?:e|custa|fica|vale|sera|vai ser)\s+($N)$""").matchEntire(t)
    if (setMatch != null) {
        val value = num(setMatch.groupValues[2])
        val name = cleanName(setMatch.groupValues[1].replace(Regex("""["“”'‘’]"""), ""))
        if (value != null && name.isNotEmpty() && !name[0].isDigit()) {
            return GenieCmd.SetPlanned(name, value)
        }
    }

    // Renda
    Regex("""^(?:recebi|entrou|ganhei|(?:adiciona(?:r)?|adicione|lanca(?:r)?|lance|coloca(?:r)?)\s+(?:uma\s+)?(?:renda|receita|entrada))\s+(?:de\s+)?(?:($N)\s*(?:de|do|da|com|como)?\s*(.*)|(.+?)\s+(?:de\s+)?($N))$""").matchEntire(t)?.let { m ->
        val vStr = m.groupValues[1].ifEmpty { m.groupValues[4] }
        val dStr = m.groupValues[2].ifEmpty { m.groupValues[3] }
        val value = num(vStr)
        val desc = cleanName(dStr).ifEmpty { "Renda extra" }
        if (value != null && value > 0) return GenieCmd.AddIncome(capitalize(desc), value)
    }

    // Gasto real
    Regex("""^(gastei|gastamos|paguei|pagamos|pago|comprei|compramos|torrei|lancei|foi|foram|(?:um\s+)?gasto de|despesa de)\s+(.+)$""").matchEntire(t)?.let { m ->
        val verb = m.groupValues[1]
        var body = m.groupValues[2].replace(Regex("""["“”'‘’]"""), " ").replace(Regex("""\s+"""), " ").trim()
        var value: Double? = null
        val lead = Regex("""^($N)\s+(?:reais\s+)?(?:em|no|na|nos|nas|com|de|do|da|pro|pra|para)\s+(.+)$""").matchEntire(body)
        val trail = Regex("""^(.+?)\s+(?:de\s+|por\s+|=\s*)?($N)(?:\s+reais)?$""").matchEntire(body)
        if (lead != null) {
            value = num(lead.groupValues[1])
            body = lead.groupValues[2]
        } else if (trail != null) {
            value = num(trail.groupValues[2])
            body = trail.groupValues[1]
        }
        val (list, group) = splitGroup(body.replace(Regex("""^(?:em|no|na|nos|nas|com|pro|pra|para)\s+"""), ""), groups)
        val name = cleanName(list.replace(Regex("""^(?:em|no|na|nos|nas|com|pro|pra|para)\s+"""), ""))
        val g = group?.let { findGroup(it, groups) ?: it }
        val soValor = Regex("""^($N)(?:\s+reais)?$""").matchEntire(body)
        if (soValor != null && Regex("""^(?:gastei|gastamos|paguei|pagamos|comprei|compramos|torrei)$""").matches(verb)) {
            val v = num(soValor.groupValues[1])
            if (v != null && v > 0) return GenieCmd.DraftSpend("", null, v)
        }
        if (name.isNotEmpty() && !name[0].isDigit()) {
            if (value == null && !verb.startsWith("pag")) return GenieCmd.DraftSpend(name, g)
            return GenieCmd.Spend(name, value, g)
        }
    }

    // Adicionar itens
    val addMatch = Regex("""^$ADD_VERB\s+(.+)$""").matchEntire(t)
    val prefix = if (addMatch != null && !Regex("""\b(?:grupo|categoria)\b""").containsMatchIn(addMatch.groupValues[1])) {
        prefixGroup(addMatch.groupValues[1].replace(Regex("""\s+"""), " ").trim(), groups)
    } else null
    val keywordBody = if (prefix != null) "${prefix.second} no grupo ${prefix.first}" else addMatch?.groupValues?.get(1)
    if (addMatch != null && keywordBody != null && Regex("""\b(?:grupo|categoria)\b""").containsMatchIn(keywordBody)) {
        val (type, rest) = typeOf(keywordBody.replace(Regex("""["“”'‘’]"""), " ").replace(Regex("""\s+"""), " ").trim())
        val kw = keywordItem(rest.replace(Regex("""\s+"""), " ").trim(), groups)
        if (kw != null) {
            if (kw.value != null && kw.name.isNotEmpty()) {
                return GenieCmd.AddItems(listOf(ParsedItem(capitalize(kw.name), kw.value, type)), kw.group)
            }
            if (kw.value == null) return GenieCmd.DraftItem(kw.name.ifEmpty { null }, kw.group)
            return GenieCmd.DraftItem(null, kw.group)
        }
    }
    if (addMatch != null && Regex("""\d""").containsMatchIn(addMatch.groupValues[1])) {
        val (type, rest) = typeOf(addMatch.groupValues[1].replace(Regex("""["“”'‘’]"""), " "))
        val body = rest.replace(Regex("""\s+"""), " ").trim()
        val pre = prefixGroup(body, groups)
        val lead = leadingGroup(body, groups) ?: pre?.let { ListGroup(it.second, cleanName(it.first)) }
        val (list, group) = lead ?: splitGroup(body, groups)
        val items = splitList(list)
            .mapNotNull(::nameAndValue)
            .map { ParsedItem(capitalize(it.name), it.value, type) }
        if (items.isNotEmpty()) return GenieCmd.AddItems(items, group)
    }

    // Renda sem valor
    Regex("""^(?:recebi|entrou|ganhei|(?:adiciona\w*|lanca\w*|coloca\w*|inclui\w*|add)\s+(?:uma\s+|a\s+|minha\s+|meu\s+)?(?:renda|receita|entrada|salario))\b\s*(.*)$""").matchEntire(t)?.let { m ->
        if (!Regex("""\d""").containsMatchIn(m.groupValues[1])) {
            val desc = cleanName(m.groupValues[1].replace(Regex("""^(?:o|a|meu|minha)\s+"""), "")).ifEmpty { null }
            return GenieCmd.DraftIncome(desc)
        }
    }

    // Item sem valor ou sem nome
    val draftMatch = Regex("""^$ADD_VERB(?:\s+(.*))?$""").matchEntire(t)
        ?: Regex("""^(?:nov[oa]\s+(?:item|gasto|despesa|conta)|(?:um\s+)?(?:item|gasto|despesa|conta)\s+nov[oa])(?:\s+(.*))?$""").matchEntire(t)
    if (draftMatch != null && !Regex("""\d""").containsMatchIn(draftMatch.groupValues[1])) {
        val body = draftMatch.groupValues[1]
            .replace(Regex("""["“”'‘’]"""), " ")
            .replace(Regex("""^(?:um\s+|uma\s+|o\s+|a\s+)?(?:nov[oa]s?\s+)?(?:itens|item|gastos?|despesas?|contas?)\b\s*"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
        val onlyGroup = Regex("""^(?:em|no|na|ao|nos|nas|para o|para a|pro|pra)\s+(grupo\s+(?:de\s+|do\s+|da\s+)?)?(.+)$""").matchEntire(body)
        if (onlyGroup != null && (onlyGroup.groupValues[1].isNotEmpty() || findGroup(onlyGroup.groupValues[2], groups) != null)) {
            return GenieCmd.DraftItem(null, cleanName(onlyGroup.groupValues[2]))
        }
        val lead = if (body.isNotEmpty()) leadingGroup(body, groups) else null
        val (list, group) = lead ?: splitGroup(body, groups)
        return GenieCmd.DraftItem(cleanName(list).ifEmpty { null }, group)
    }

    // Simulação de corte
    Regex("""(?:se eu )?(?:cortar|reduzir|diminuir|economizar)\s+(?:($N)\s*%|($N))\s*(?:(?:dos|das|nos|nas|de|do|da|em|no|na)\s+)?(.+)$""").find(t)?.let { m ->
        val target = cleanName(m.groupValues[3].replace(Regex("""\s*,?\s*(?:quanto|qual).*$"""), ""))
        val pct = num(m.groupValues[1].ifEmpty { null })
        val value = num(m.groupValues[2].ifEmpty { null })
        if (target.isNotEmpty() && (pct != null || value != null)) return GenieCmd.Cut(pct, value, target)
    }

    // Juntar dinheiro
    Regex("""(?:juntar|guardar|economizar|ter|chegar (?:a|em))\s+($N)\s+em\s+(\d+)\s*(meses|mes|anos|ano)""").find(t)?.let { m ->
        val total = num(m.groupValues[1])
        val n = m.groupValues[2].toIntOrNull()
        val months = if (n != null) n * if (m.groupValues[3].startsWith("ano")) 12 else 1 else null
        if (total != null && total > 0 && months != null && months > 0) return GenieCmd.Save(total, months, null)
    }
    Regex("""(?:quantos meses|quanto tempo).*?(?:juntar|guardar|ter|chegar (?:a|em))\s+($N).*?(?:guardando|economizando|poupando|com|juntando)\s+($N)""").find(t)?.let { m ->
        val total = num(m.groupValues[1])
        val monthly = num(m.groupValues[2])
        if (total != null && total > 0 && monthly != null && monthly > 0) return GenieCmd.Save(total, null, monthly)
    }

    // Financiamento ou parcelado com juros
    Regex("""(?:parcela|financ\w*|emprestimo|parcelar|parcelado)\D*?($N)\s*(?:em|por)\s*(\d+)\s*(?:x|vezes|parcelas|meses)""").find(t)?.let { m ->
        val principal = num(m.groupValues[1])
        val parcelas = m.groupValues[2].toIntOrNull()
        val rate = rateFrom(t.substring(m.range.last + 1))
        if (principal != null && principal > 0 && parcelas != null && parcelas > 0) {
            return GenieCmd.Installment(principal, parcelas, rate?.first ?: 0.0)
        }
    }

    // Juros compostos e rendimento
    val growthWords = Regex("""juros compostos|rend\w*|investindo|aplicando|guardando|poupando|aportando|aplicar|investir""").containsMatchIn(t)
    val monthlyAtRate = "%" in t && Regex("""\b(?:por mes|ao mes|mensal|todo mes)\b""").containsMatchIn(t) && monthsFrom(t) != null
    if ((growthWords || monthlyAtRate) && Regex("""\d""").containsMatchIn(t)) {
        val months = monthsFrom(t)
        val cdi = Regex("""($N)\s*%\s*do\s*cdi""").find(t)
        val rate = if (cdi != null) {
            val pct = num(cdi.groupValues[1]) ?: 100.0
            ((1.0 + (pct / 100.0) * (cdiAnual / 100.0)).pow(1.0 / 12.0) - 1.0) to "${fmtPct(pct)} do CDI"
        } else rateFrom(t)
        val monthly = num(Regex("""($N)\s*(?:reais\s*)?(?:por mes|ao mes|mensal|todo mes|mensais)""").find(t)?.groupValues?.get(1))
        val first = num(Regex("""($N)(?![\d.,])(?!\s*(?:%|anos?\b|mes(?:es)?\b|dias?\b|semanas?\b|x\b|vezes\b))""").find(t)?.groupValues?.get(1))
        if (months != null && months > 0 && rate != null) {
            val initial = if (monthly != null && first == monthly) 0.0 else first ?: 0.0
            if ((monthly ?: 0.0) > 0 || initial > 0) {
                return GenieCmd.Compound(monthly ?: 0.0, initial, rate.first, months, rate.second)
            }
        }
    }

    // Divisão simples
    Regex("""^(?:dividir\s+)?($N)\s+(?:em|por)\s+(\d+)\s*(?:x|vezes|parcelas|pessoas|meses)?$""").matchEntire(t)?.let { m ->
        val a = num(m.groupValues[1])
        val b = m.groupValues[2].toIntOrNull()
        if (a != null && b != null && b > 0) {
            return GenieCmd.Calc("${m.groupValues[1]} ÷ $b", kotlin.math.round((a / b) * 100.0) / 100.0)
        }
    }

    // Desconto e acréscimo
    Regex("""($N)\s+com\s+($N)\s*%\s*de\s*(desconto|acrescimo|aumento|juros)""").find(t)?.let { m ->
        val a = num(m.groupValues[1])
        val p = num(m.groupValues[2])
        if (a != null && p != null) {
            val isDisc = "desconto" in m.groupValues[3]
            val v = if (isDisc) a * (1.0 - p / 100.0) else a * (1.0 + p / 100.0)
            return GenieCmd.Calc("${m.groupValues[1]} ${if (isDisc) "−" else "+"} ${fmtPct(p)}", kotlin.math.round(v * 100.0) / 100.0)
        }
    }

    // Conta pura
    if (looksLikeMath(t)) {
        val body = mathBody(t)
        val value = evaluate(body)
        if (value != null) return GenieCmd.Calc(body, value)
    }

    // Consultas ao planejamento
    if (!Regex("""\d""").containsMatchIn(t) && Regex("""\b(?:dicas?|conselhos?|sugest(?:ao|oes)|como (?:posso |devo |faco para |faco pra )?(?:economizar|poupar|guardar dinheiro|gastar menos|sobrar mais)|economizar mais|gastar menos|o que (?:eu )?(?:faco|fazer|devo fazer) com (?:a |minha |essa |o que )?(?:sobra|sobrou|sobrar)|onde (?:coloco|colocar|invisto|investir|guardo|guardar) (?:a |minha )?sobra|reserva de emergencia)\b|^(?:economizar|poupar|gastar menos)$""").containsMatchIn(t)) {
        return GenieCmd.Query("dicas", null)
    }
    if (Regex("""por dia|diari|por semana""").containsMatchIn(t) && Regex("""gastar|posso|sobra|tenho""").containsMatchIn(t)) {
        return GenieCmd.Query("dia", null)
    }
    if (Regex("""sobr|saldo do mes|quanto (?:ainda )?(?:tenho|resta)|quanto fica livre""").containsMatchIn(t)) {
        return GenieCmd.Query("sobra", null)
    }
    if (Regex("""maior(?:es)? gast|onde (?:mais )?gasto|gastando mais|top gastos""").containsMatchIn(t)) {
        return GenieCmd.Query("maiores", null)
    }
    if (Regex("""falta pagar|faltam pagar|resta pagar|restam pagar|falta a pagar|contas? (?:a pagar|pendentes?|em aberto|ainda)|o que (?:ainda )?(?:falta|tenho (?:que|de|pra|para)) pagar|ainda (?:tenho|preciso) (?:que |de )?pagar""").containsMatchIn(t)) {
        return GenieCmd.Query("pagar", null)
    }
    if (Regex("""estour|acima do planejado|passou do planejado|passei do""").containsMatchIn(t)) {
        return GenieCmd.Query("estourados", null)
    }
    if (Regex("""fixos|variaveis""").containsMatchIn(t) && Regex("""quanto|%|percent|parte|proporcao|total|soma|somando|valor""").containsMatchIn(t)) {
        return GenieCmd.Query("fixos", null)
    }
    if (Regex("""minha renda|quanto ganho|renda do mes|quanto recebo""").containsMatchIn(t)) {
        return GenieCmd.Query("renda", null)
    }
    Regex("""quanto (?:eu )?(?:gastei|gasto|ja gastei|foi)(?:\s+(?:em|no|na|com|de|do|da|nos|nas)\s+(.+))?""").find(t)?.let { m ->
        val tg = m.groupValues[1].ifEmpty { null }?.let(::cleanName)?.ifEmpty { null }
        return GenieCmd.Query("gasto", tg)
    }
    if (Regex("""^(?:resumo|meu mes|como (?:esta|ta) (?:meu|o) mes|como estou)""").containsMatchIn(t)) {
        return GenieCmd.Query("resumo", null)
    }

    val single = evaluate(t)
    if (single != null && Regex("""\d""").containsMatchIn(t) && Regex("""[+\-*/^%]""").containsMatchIn(t)) {
        return GenieCmd.Calc(t, single)
    }

    // Só nome e valor, sem verbo
    if (Regex("""\d""").containsMatchIn(t)) {
        val (list, group) = splitGroup(t, groups)
        val rawParts = splitList(list)
        val bare = rawParts.map(::nameAndValue)
        if (bare.isNotEmpty() && bare.all { x ->
                x != null && x.name.split(" ").size <= 4 &&
                    !Regex("""\d""").containsMatchIn(x.name) &&
                    !Regex("""^(?:na verdade|e mais|mais|foram|foi|era)\b""").containsMatchIn(x.name) &&
                    looksLikeItemName(x.name)
            }
        ) {
            return GenieCmd.AddItems(
                items = bare.filterNotNull().map { ParsedItem(capitalize(it.name), it.value, null) },
                group = group,
                bare = true,
            )
        }
    }

    val intent = guessIntent(t)
    return intent?.let { fromIntent(it, t, groups) } ?: GenieCmd.Unknown
}

private fun fromIntent(intent: Intent, t: String, groups: List<String>): GenieCmd? = when (intent) {
    Intent.SOBRA -> GenieCmd.Query("sobra", null)
    Intent.DIA -> GenieCmd.Query("dia", null)
    Intent.RESUMO -> GenieCmd.Query("resumo", null)
    Intent.MAIORES -> GenieCmd.Query("maiores", null)
    Intent.CREATE_GROUP -> {
        val slots = extractSlots(t, emptyList(), IntentVerbs.CREATE_GROUP)
        GenieCmd.CreateGroups(if (slots.name.isNotEmpty()) splitList(slots.name) else emptyList())
    }
    Intent.REMOVE -> {
        val slots = extractSlots(t, groups, IntentVerbs.REMOVE)
        when {
            slots.name.isNotEmpty() -> GenieCmd.Remove(slots.name, null)
            slots.group != null -> GenieCmd.Remove(slots.group, "group")
            else -> null
        }
    }
    Intent.INCOME -> if (Regex("""^(?:quanto|quantos|qual|quais|como|quando|onde)\b""").containsMatchIn(t)) null else {
        val slots = extractSlots(t, emptyList(), IntentVerbs.INCOME)
        if (slots.value != null && slots.value > 0) {
            GenieCmd.AddIncome(capitalize(slots.name).ifEmpty { "Renda extra" }, slots.value)
        } else {
            GenieCmd.DraftIncome(slots.name.ifEmpty { null }?.let(::capitalize))
        }
    }
    Intent.SPEND -> {
        val slots = extractSlots(t, groups, IntentVerbs.SPEND)
        if (slots.name.isEmpty() || slots.name.split(" ").size > 4) null
        else if (slots.value != null) GenieCmd.Spend(slots.name, slots.value, slots.group)
        else GenieCmd.DraftSpend(slots.name, slots.group)
    }
    Intent.ADD -> {
        val slots = extractSlots(t, groups, IntentVerbs.ADD)
        if (slots.name.isNotEmpty() && slots.name.split(" ").size > 4) null
        else if (slots.name.isNotEmpty() && slots.value != null) {
            GenieCmd.AddItems(listOf(ParsedItem(capitalize(slots.name), slots.value, null)), slots.group)
        } else {
            GenieCmd.DraftItem(slots.name.ifEmpty { null }?.let(::capitalize), slots.group)
        }
    }
}

private fun capitalize(s: String): String =
    if (s.isEmpty()) s else s[0].uppercaseChar() + s.substring(1)
