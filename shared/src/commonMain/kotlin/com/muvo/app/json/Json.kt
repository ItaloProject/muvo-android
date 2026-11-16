package com.muvo.app.json

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull

/*
 * JSON do app em Kotlin puro (roda no Android e no iOS), com os mesmos nomes de métodos do `org.json`
 * que o código já usava: optString, optDouble, getJSONObject, put... Assim as chamadas à API não mudam.
 */

class JSONException(message: String) : Exception(message)

/** Valor nulo do JSON, para `put("campo", valor ?: JSONObject.NULO)`. */
private object NuloJson

private fun parse(texto: String): JsonElement =
    try {
        Json.parseToJsonElement(texto)
    } catch (e: Exception) {
        throw JSONException(e.message ?: "JSON inválido")
    }

private fun paraElemento(valor: Any?): JsonElement = when (valor) {
    null, NuloJson -> JsonNull
    is JsonElement -> valor
    is JSONObject -> valor.elemento()
    is JSONArray -> valor.elemento()
    is String -> JsonPrimitive(valor)
    is Boolean -> JsonPrimitive(valor)
    is Int -> JsonPrimitive(valor)
    is Long -> JsonPrimitive(valor)
    is Float -> JsonPrimitive(valor)
    is Double -> JsonPrimitive(valor)
    is Number -> JsonPrimitive(valor)
    else -> JsonPrimitive(valor.toString())
}

private fun JsonElement.comoTexto(): String? = when (this) {
    is JsonNull -> null
    is JsonPrimitive -> content
    else -> toString()
}

private fun JsonElement.comoDouble(): Double? = (this as? JsonPrimitive)?.takeIf { it !is JsonNull }?.let {
    it.doubleOrNull ?: it.content.toDoubleOrNull()
}

private fun JsonElement.comoInt(): Int? = (this as? JsonPrimitive)?.takeIf { it !is JsonNull }?.let {
    it.intOrNull ?: it.content.toDoubleOrNull()?.toInt()
}

private fun JsonElement.comoLong(): Long? = (this as? JsonPrimitive)?.takeIf { it !is JsonNull }?.let {
    it.longOrNull ?: it.content.toDoubleOrNull()?.toLong()
}

private fun JsonElement.comoBoolean(): Boolean? = (this as? JsonPrimitive)?.takeIf { it !is JsonNull }?.let {
    it.booleanOrNull
}

class JSONObject private constructor(private val campos: LinkedHashMap<String, JsonElement>) {
    constructor() : this(LinkedHashMap())

    constructor(texto: String) : this(
        (parse(texto) as? JsonObject)?.let { LinkedHashMap(it) } ?: throw JSONException("Não é um objeto JSON"),
    )

    companion object {
        /** Valor nulo do JSON (no org.json se chamava NULL, nome que colide com a macro NULL do C no iOS). */
        val NULO: Any = NuloJson
    }

    internal fun elemento(): JsonObject = JsonObject(campos)

    fun put(chave: String, valor: Any?): JSONObject {
        campos[chave] = paraElemento(valor)
        return this
    }

    fun remove(chave: String): Any? = campos.remove(chave)

    fun has(chave: String): Boolean = campos.containsKey(chave)

    /** Verdadeiro quando o campo não existe ou é nulo. */
    fun isNull(chave: String): Boolean = campos[chave].let { it == null || it is JsonNull }

    fun length(): Int = campos.size

    fun keys(): Iterator<String> = campos.keys.toList().iterator()

    fun opt(chave: String): Any? = campos[chave]?.takeIf { it !is JsonNull }

    fun optString(chave: String, padrao: String = ""): String = campos[chave]?.comoTexto() ?: padrao

    fun optDouble(chave: String, padrao: Double = Double.NaN): Double = campos[chave]?.comoDouble() ?: padrao

    fun optInt(chave: String, padrao: Int = 0): Int = campos[chave]?.comoInt() ?: padrao

    fun optLong(chave: String, padrao: Long = 0L): Long = campos[chave]?.comoLong() ?: padrao

    fun optBoolean(chave: String, padrao: Boolean = false): Boolean = campos[chave]?.comoBoolean() ?: padrao

    fun optJSONObject(chave: String): JSONObject? = (campos[chave] as? JsonObject)?.let { JSONObject(LinkedHashMap(it)) }

    fun optJSONArray(chave: String): JSONArray? = (campos[chave] as? JsonArray)?.let { JSONArray(it.toString()) }

    fun getJSONObject(chave: String): JSONObject = optJSONObject(chave) ?: throw JSONException("Sem objeto em $chave")

    fun getJSONArray(chave: String): JSONArray = optJSONArray(chave) ?: throw JSONException("Sem lista em $chave")

    fun getString(chave: String): String = campos[chave]?.comoTexto() ?: throw JSONException("Sem texto em $chave")

    fun getDouble(chave: String): Double = campos[chave]?.comoDouble() ?: throw JSONException("Sem número em $chave")

    fun getInt(chave: String): Int = campos[chave]?.comoInt() ?: throw JSONException("Sem inteiro em $chave")

    override fun toString(): String = elemento().toString()
}

class JSONArray private constructor(private val itens: ArrayList<JsonElement>) {
    constructor() : this(ArrayList())

    constructor(texto: String) : this(
        (parse(texto) as? JsonArray)?.let { ArrayList(it) } ?: throw JSONException("Não é uma lista JSON"),
    )

    internal fun elemento(): JsonArray = JsonArray(itens)

    fun put(valor: Any?): JSONArray {
        itens.add(paraElemento(valor))
        return this
    }

    fun length(): Int = itens.size

    fun isNull(indice: Int): Boolean = itens.getOrNull(indice).let { it == null || it is JsonNull }

    fun optJSONObject(indice: Int): JSONObject? = (itens.getOrNull(indice) as? JsonObject)?.let { JSONObject(it.toString()) }

    fun getJSONObject(indice: Int): JSONObject = optJSONObject(indice) ?: throw JSONException("Sem objeto em $indice")

    fun optString(indice: Int, padrao: String = ""): String = itens.getOrNull(indice)?.comoTexto() ?: padrao

    fun getString(indice: Int): String = itens.getOrNull(indice)?.comoTexto() ?: throw JSONException("Sem texto em $indice")

    fun optDouble(indice: Int, padrao: Double = Double.NaN): Double = itens.getOrNull(indice)?.comoDouble() ?: padrao

    override fun toString(): String = elemento().toString()
}
