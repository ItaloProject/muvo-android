package com.muvo.app.robo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RoboSpeakerVoiceTest {
    private data class V(val name: String, val quality: Int, val network: Boolean)

    private fun melhor(vararg vozes: V) =
        vozes.maxByOrNull { RoboSpeaker.pontuarVoz(it.name, it.quality, it.network) }!!.name

    @Test
    fun vozPreferidaEhPtdLocal() {
        assertEquals("pt-br-x-ptd-local", RoboSpeaker.VOZ_PREFERIDA)
    }

    @Test
    fun preferePtdLocalSobreAsDemais() {
        val escolhida = melhor(
            V("pt-br-x-afs-local", 400, false),
            V("pt-br-x-afs-network", 500, true),
            V("pt-br-x-pte-local", 500, false),
            V("pt-br-x-ptd-network", 500, true),
            V("pt-br-x-ptd-local", 400, false),
        )
        assertEquals("pt-br-x-ptd-local", escolhida)
    }

    @Test
    fun semPtdLocalUsaPtdNetworkAntesDeVozFeminina() {
        val escolhida = melhor(
            V("pt-br-x-afs-local", 500, false),
            V("pt-br-x-pte-local", 500, false),
            V("pt-br-x-ptd-network", 400, true),
        )
        assertEquals("pt-br-x-ptd-network", escolhida)
    }

    @Test
    fun ptdEhMasculina() {
        assertTrue(RoboSpeaker.ehVozMasculina("pt-br-x-ptd-local"))
        assertTrue(RoboSpeaker.ehVozMasculina("pt-br-x-ptd-network"))
    }

    @Test
    fun pteEAfsSaoFemininas() {
        assertFalse(RoboSpeaker.ehVozMasculina("pt-br-x-pte-local"))
        assertFalse(RoboSpeaker.ehVozMasculina("pt-br-x-afs-local"))
        assertFalse(RoboSpeaker.ehVozMasculina("pt-BR-female-1"))
    }
}
