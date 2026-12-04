package com.muvo.app.genie

data class LearnedPhrase(val phrase: String, val rewrite: String)

private val RE_NUM_LEARN = Regex("""\d+(?:[.,]\d+)*""")
private val RE_PUNCT_LEARN = Regex("""[^\p{L}\p{N}\s{}]""")
private val RE_WS_LEARN = Regex("""\s+""")

private fun cleanLearn(s: String): String =
    normalize(s).replace(RE_PUNCT_LEARN, " ").replace(RE_WS_LEARN, " ").trim()

private fun numbersOf(s: String): List<String> =
    RE_NUM_LEARN.findAll(s).map { it.value }.toList()

fun toTemplate(wrong: String, right: String): LearnedPhrase? {
    val nums = numbersOf(right)
    if (nums != numbersOf(wrong)) return null
    var p = cleanLearn(wrong)
    var r = cleanLearn(right)
    nums.forEachIndexed { i, n ->
        val slot = "{$i}"
        val idxP = p.indexOf(n)
        if (idxP >= 0) p = p.replaceRange(idxP, idxP + n.length, slot)
        val idxR = r.indexOf(n)
        if (idxR >= 0) r = r.replaceRange(idxR, idxR + n.length, slot)
    }
    if (p.isEmpty() || p == r || p.length > 120) return null
    return LearnedPhrase(p, r)
}

fun applyLearned(raw: String, learned: List<LearnedPhrase>): String? {
    val nums = numbersOf(raw)
    var text = cleanLearn(raw)
    nums.forEachIndexed { i, n ->
        val idx = text.indexOf(n)
        if (idx >= 0) text = text.replaceRange(idx, idx + n.length, "{$i}")
    }
    val hit = learned.find { it.phrase == text } ?: return null
    var out = hit.rewrite
    nums.forEachIndexed { i, n ->
        out = out.replace("{$i}", n)
    }
    return out
}

fun looksLikeRephrase(wrong: String, right: String): Boolean {
    val a = numbersOf(wrong)
    val b = numbersOf(right)
    if (a.isNotEmpty() && a == b) return true
    val wa = cleanLearn(wrong).split(" ").filter { it.length >= 2 }
    val wb = cleanLearn(right).split(" ").filter { it.length >= 2 }.toSet()
    if (wa.size > 6 || wb.size > 6) return false
    return wa.any { it in wb }
}
