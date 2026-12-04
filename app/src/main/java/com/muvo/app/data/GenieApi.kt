package com.muvo.app.data

import com.muvo.app.genie.LearnedPhrase
import org.json.JSONObject
import java.net.URLEncoder

data class GenieSource(val title: String, val url: String)

data class GenieSearchResult(
    val answer: String,
    val sources: List<GenieSource>,
    val knowledgeId: Int?,
    val learned: Boolean,
)

fun MuvoApi.geniePhrases(): List<LearnedPhrase> {
    val res = JSONObject(request("GET", "/api/genie/phrases"))
    val arr = res.optJSONArray("phrases") ?: return emptyList()
    return (0 until arr.length()).mapNotNull { i ->
        val obj = arr.optJSONObject(i) ?: return@mapNotNull null
        val phrase = obj.optString("phrase").trim()
        val rewrite = obj.optString("rewrite").trim()
        if (phrase.isNotEmpty() && rewrite.isNotEmpty()) LearnedPhrase(phrase, rewrite) else null
    }
}

fun MuvoApi.saveGeniePhrase(phrase: String, rewrite: String) {
    request(
        "POST",
        "/api/genie/phrases",
        JSONObject().put("phrase", phrase).put("rewrite", rewrite),
    )
}

fun MuvoApi.deleteGeniePhrase(phrase: String) {
    val encoded = URLEncoder.encode(phrase, "UTF-8")
    request("DELETE", "/api/genie/phrases?phrase=$encoded")
}

fun MuvoApi.reportGenieMiss(text: String, fallback: String) {
    runCatching {
        request(
            "POST",
            "/api/genie/miss",
            JSONObject().put("text", text).put("fallback", fallback),
        )
    }
}

fun MuvoApi.genieSearch(text: String, context: String?, fresh: Boolean): GenieSearchResult {
    val body = JSONObject().put("text", text).put("fresh", fresh)
    if (!context.isNullOrBlank()) body.put("context", context)
    val res = JSONObject(request("POST", "/api/genie/search", body))
    val arr = res.optJSONArray("sources")
    val sources = if (arr != null) {
        (0 until arr.length()).mapNotNull { i ->
            val s = arr.optJSONObject(i) ?: return@mapNotNull null
            val url = s.optString("url").trim()
            if (url.isEmpty()) return@mapNotNull null
            GenieSource(title = s.optString("title", url), url = url)
        }
    } else emptyList()
    val knowledgeId = if (res.isNull("id")) null else res.optInt("id", 0).takeIf { it > 0 }
    return GenieSearchResult(
        answer = res.optString("answer"),
        sources = sources,
        knowledgeId = knowledgeId,
        learned = res.optBoolean("learned", false),
    )
}

fun MuvoApi.voteGenieKnowledge(id: Int, vote: String) {
    request("POST", "/api/genie/knowledge", JSONObject().put("id", id).put("vote", vote))
}
