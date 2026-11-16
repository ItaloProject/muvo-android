package com.muvo.app

import com.muvo.app.json.JSONArray
import com.muvo.app.json.JSONObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class JsonTest {
    @Test
    fun leCamposComPadroes() {
        val o = JSONObject("""{"nome":"Muvo","valor":"879.51","qtd":3,"ativo":true,"nulo":null}""")
        assertEquals("Muvo", o.optString("nome"))
        assertEquals(879.51, o.optDouble("valor"), 0.0001)
        assertEquals(3, o.optInt("qtd"))
        assertTrue(o.optBoolean("ativo"))
        assertEquals("", o.optString("nulo"))
        assertTrue(o.isNull("nulo"))
        assertTrue(o.isNull("ausente"))
        assertEquals(7.0, o.optDouble("ausente", 7.0), 0.0)
    }

    @Test
    fun objetosEListasAninhados() {
        val o = JSONObject("""{"user":{"name":"Italo"},"itens":[{"id":"a"},{"id":"b"}]}""")
        assertEquals("Italo", o.optJSONObject("user")?.optString("name"))
        val itens = o.optJSONArray("itens")
        assertEquals(2, itens?.length())
        assertEquals("b", itens?.getJSONObject(1)?.optString("id"))
        assertNull(o.optJSONObject("nada"))
    }

    @Test
    fun montaEEscreveJson() {
        val o = JSONObject()
            .put("username", "italo")
            .put("force", true)
            .put("prazo", null as String?)
            .put("anos", JSONObject.NULO)
            .put("lista", JSONArray().put("x").put(2))
        val volta = JSONObject(o.toString())
        assertEquals("italo", volta.optString("username"))
        assertTrue(volta.optBoolean("force"))
        assertTrue(volta.isNull("prazo"))
        assertTrue(volta.isNull("anos"))
        assertEquals(2, volta.optJSONArray("lista")?.length())
        assertFalse(volta.has("inexistente"))
    }
}
