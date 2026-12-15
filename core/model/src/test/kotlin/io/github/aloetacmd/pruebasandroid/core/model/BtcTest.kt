package io.github.aloetacmd.pruebasandroid.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Los mensajes de ejemplo son reales (15-dic-2026), recortados. */
class BtcTest {
    private val coinbase = """{"type":"ticker","sequence":141936668324,"product_id":"BTC-USD","price":"44094.39","open_24h":"47309.39","time":"2026-12-15T07:21:21.196984Z"}"""
    private val kraken = """{"channel":"ticker","type":"update","data":[{"symbol":"BTC/USD","last":44102.9,"change":-3312.4,"change_pct":-6.99}]}"""

    @Test fun leeUnPrecioDeCoinbase() {
        val p = MensajesBtc.coinbase(coinbase, 7)!!
        assertEquals(PrecioBtc(44094.39, 47309.39, 7), p)
        assertEquals("$44,094", p.texto)
        assertEquals("▼ 6.80 %", p.textoCambio)
        assertFalse(p.sube)
    }

    @Test fun leeUnPrecioDeKraken() {
        val p = MensajesBtc.kraken(kraken, 7)!!
        assertEquals(44102.9, p.valor, 0.0)
        assertEquals(-6.99, p.cambio, 0.01)
    }

    @Test fun ignoraLoQueNoEsUnPrecio() {
        val otros = listOf(
            "", "no es json", "[]", "null", """{"type":"subscriptions"}""", """{"channel":"heartbeat"}""",
            """{"type":"ticker","product_id":"ETH-USD","price":"1","open_24h":"1"}""",
            """{"type":"ticker","product_id":"BTC-USD","price":"x","open_24h":"1"}""",
            """{"type":"ticker","product_id":"BTC-USD","price":"0","open_24h":"0"}""",
            """{"channel":"ticker","data":[]}""",
        )
        for (m in otros) {
            assertNull(m, MensajesBtc.coinbase(m, 0))
            assertNull(m, MensajesBtc.kraken(m, 0))
        }
    }

    @Test fun lasVelasQuedanDeLaMasViejaALaMasNueva() {
        assertEquals(listOf(10.0, 20.0), MensajesBtc.velasCoinbase("[[200,1,2,3,20.0,5],[100,1,2,3,10.0,5]]"))
        assertEquals(listOf(10.0, 20.0), MensajesBtc.velasKraken("""{"error":[],"result":{"XXBTZUSD":[[100,"1","2","3","10.0","5","6",7],[200,"1","2","3","20.0","5","6",7]],"last":200}}"""))
        assertTrue(MensajesBtc.velasCoinbase("""{"message":"error"}""").isEmpty())
        assertTrue(MensajesBtc.velasKraken("""{"error":["EGeneral"]}""").isEmpty())
    }

    @Test fun soloSeRedibujaSiCambiaLoVisibleYHaPasadoElTiempo() {
        val r = Ritmo(minimoMs = 3_000)
        assertTrue(r.toca("a", 0))
        assertFalse("muy pronto", r.toca("b", 2_999))
        assertTrue(r.toca("b", 3_000))
        assertFalse("igual", r.toca("b", 60_000))
        assertTrue(r.toca("c", 60_001))
    }

    @Test fun laEsperaCreceHastaUnMinuto() {
        assertEquals(listOf(1_000L, 2_000L, 4_000L, 8_000L), (0..3).map { esperaReconexion(it, 0.0) })
        assertEquals(60_000L, esperaReconexion(50, 0.0))
        assertEquals(1_200L, esperaReconexion(0, 1.0))
    }

    @Test fun soloSeConectaConPantallaYSinAhorro() {
        assertTrue(CondicionesBtc(pantalla = true, ahorro = false).conectar)
        assertFalse(CondicionesBtc(pantalla = false, ahorro = false).conectar)
        assertFalse(CondicionesBtc(pantalla = true, ahorro = true).conectar)
    }

    @Test fun laAlertaSaltaAlCruzarElNivel() {
        assertTrue(cruza(99.0, 100.0, 100.0))
        assertTrue(cruza(101.0, 99.0, 100.0))
        assertFalse(cruza(101.0, 102.0, 100.0))
        assertFalse("ya estaba en el nivel", cruza(100.0, 101.0, 100.0))
    }
}
