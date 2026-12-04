package com.muvo.app.data

import com.muvo.app.genie.LearnedPhrase
import com.muvo.app.json.JSONObject
import io.ktor.http.encodeURLParameter

data class GenieSource(val title: String, val url: String)

data class GenieSearchResult(
    val answer: String,
    val sources: List<GenieSource>,
    val knowledgeId: Int?,
    val learned: Boolean,
)

fun MuvoApi.geniePhrases(): List<LearnedPhrase> {
    val obj = JSONObject(request("GET", "/api/genie/phrases"))
    val arr = obj.optJSONArray("phrases") ?: return emptyList()
    return (0 until arr.length()).mapNotNull { i ->
        val p = arr.optJSONObject(i) ?: return@mapNotNull null
        val phrase = p.optString("phrase")
        val rewrite = p.optString("rewrite")
        if (phrase.isBlank() || rewrite.isBlank()) null else LearnedPhrase(phrase, rewrite)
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
    val encoded = phrase.encodeURLParameter()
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

fun MuvoApi.genieSearch(text: String, context: String? = null, fresh: Boolean = false): GenieSearchResult {
    val body = JSONObject()
        .put("text", text)
        .put("fresh", fresh)
    if (context != null) body.put("context", context)
    val obj = JSONObject(request("POST", "/api/genie/search", body))
    val arr = obj.optJSONArray("sources")
    val sources = if (arr != null) {
        (0 until arr.length()).mapNotNull { i ->
            val s = arr.optJSONObject(i) ?: return@mapNotNull null
            val title = s.optString("title")
            val url = s.optString("url")
            if (url.isBlank()) null else GenieSource(title.ifBlank { url }, url)
        }
    } else emptyList()
    val id = if (obj.isNull("id")) null else obj.optInt("id", 0).takeIf { it > 0 }
    return GenieSearchResult(
        answer = obj.optString("answer"),
        sources = sources,
        knowledgeId = id,
        learned = obj.optBoolean("learned", false),
    )
}

fun MuvoApi.voteGenieKnowledge(id: Int, vote: String) {
    request(
        "POST",
        "/api/genie/knowledge",
        JSONObject().put("id", id).put("vote", vote),
    )
}
