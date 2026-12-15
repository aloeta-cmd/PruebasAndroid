package io.github.aloetacmd.pruebasandroid.core.model

import io.github.aloetacmd.pruebasandroid.core.model.ListaVigilancia.Alta
import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BolsaTest {
    private val martes = LocalDate.parse("2026-12-15")
    private var hora = 0L

    /** Precio con cierre anterior de 100: 103 es un +3 %. */
    private fun c(precio: Double, simbolo: String = "AAPL") = Cotizacion(simbolo, precio, 100.0, ++hora)
    private fun Vigilado.dia(precio: Double, dia: LocalDate = martes) = recibir(c(precio), dia, dia)

    @Test fun elObjetivoAvisaAlLlegarSubiendoYSeDesarma() {
        val (a, nada) = Vigilado("AAPL", Objetivo(110.0)).dia(105.0)
        assertTrue(nada.isEmpty())
        assertEquals(Objetivo(110.0, subiendo = true), a.objetivo)
        val (b, avisos) = a.dia(112.0) // se lo salta de golpe: también vale
        assertEquals(110.0, (avisos.single() as AvisoBolsa.LlegoAlObjetivo).nivel, 0.0)
        assertNull(b.objetivo)
        assertTrue(b.dia(109.0).second.isEmpty())
        assertTrue(b.dia(111.0).second.isEmpty())
    }

    @Test fun elObjetivoAvisaAlLlegarBajando() {
        val a = Vigilado("AAPL", Objetivo(90.0)).dia(95.0).first
        assertTrue(a.dia(99.0).second.isEmpty())
        assertEquals(1, a.dia(90.0).second.size)
    }

    @Test fun siAlCrearloYaEstaEnElNivelAvisa() = assertEquals(1, Vigilado("AAPL", Objetivo(100.0)).dia(100.0).second.size)

    @Test fun elPorcentajeAvisaUnaVezAlDiaSubaOBaje() {
        val (a, primero) = Vigilado("AAPL", porcentaje = 3.0).dia(103.5)
        assertEquals(1, primero.size)
        val (b, segundo) = a.dia(96.0) // mismo día, ahora al revés
        assertTrue(segundo.isEmpty())
        assertEquals(1, b.dia(96.0, martes.plusDays(1)).second.size)
        assertTrue(b.dia(98.0, martes.plusDays(1)).second.isEmpty())
    }

    @Test fun enFestivoElDatoViejoNoAvisaNiDesarma() {
        val v = Vigilado("AAPL", Objetivo(110.0, subiendo = true), porcentaje = 3.0)
        val (a, avisos) = v.recibir(c(120.0), diaDelDato = LocalDate.parse("2026-12-24"), hoy = LocalDate.parse("2026-12-25"))
        assertTrue(avisos.isEmpty())
        assertEquals(v.objetivo, a.objetivo)
        assertEquals(120.0, a.ultima!!.precio, 0.0)
    }

    @Test fun unDatoMasViejoQueElGuardadoSeIgnora() {
        val nuevo = Vigilado("AAPL", porcentaje = 3.0).dia(101.0).first
        val viejo = Cotizacion("AAPL", 150.0, 100.0, hora = 0)
        assertEquals(nuevo to emptyList<AvisoBolsa>(), nuevo.recibir(viejo, martes, martes))
    }

    @Test fun altasYBajas() {
        val (una, hecho) = ListaVigilancia().anadir(ListaVigilancia.normalizar(" brk.b ")!!)
        assertEquals(Alta.HECHO, hecho)
        assertEquals("BRK.B", una.valores.single().simbolo)
        assertEquals(Alta.YA_ESTABA, una.anadir("BRK.B").second)
        listOf("", "A B", "¿?", "../x", "AAPL&token=1", "A".repeat(16)).forEach { assertNull(it, ListaVigilancia.normalizar(it)) }
        val llena = (1..20).fold(ListaVigilancia()) { l, i -> l.anadir("S$i").first }
        assertEquals(Alta.LLENA, llena.anadir("OTRO").second)
        assertEquals(19, llena.quitar("S3").valores.size)
    }

    @Test fun guardarLasAlertasSinCambiarlasNoRepiteAvisos() {
        val v = Vigilado("AAPL", Objetivo(110.0, subiendo = true), porcentaje = 3.0, avisadoEl = "2026-12-15")
        val lista = ListaVigilancia(listOf(v))
        assertEquals(lista, lista.alertas("AAPL", 110.0, 3.0))
        val otra = lista.alertas("AAPL", 120.0, 5.0).valores.single()
        assertEquals(Objetivo(120.0), otra.objetivo)
        assertNull(otra.avisadoEl)
        assertEquals(Vigilado("AAPL"), lista.alertas("AAPL", null, -1.0).valores.single())
    }

    @Test fun elLadoSaleDelPrecioQueSeVeAlCrearla() {
        val lista = ListaVigilancia(listOf(Vigilado("AAPL", ultima = c(105.0))))
        val v = lista.alertas("AAPL", 110.0, null).valores.single()
        assertEquals(true, v.objetivo!!.subiendo)
        assertEquals(1, v.dia(111.0).second.size) // ya se lo saltó en la primera consulta: avisa igual
    }

    @Test fun losPreciosSeLeenBien() {
        assertEquals(listOf("44,094.39", "1.00", "0.0474", "0.00000319"), listOf(44094.39, 1.0, 0.04738, 0.00000319).map { textoPrecio("X-USDT", it) })
        assertEquals(listOf("$1,403.94", "$230.10"), listOf(textoPrecio("ETH-USD", 1403.94), textoPrecio("AAPL", 230.1)))
        assertEquals("▼ 3.10 %", textoCambio(-3.1))
    }

    @Test fun lasCriptomonedasNoSeConfundenConAcciones() {
        listOf("eth", " ETH/USDT ", "eth-usdt").forEach { assertEquals("ETH-USDT", Cripto.normalizar(it)) }
        assertEquals("ETH-USD", Cripto.normalizar("eth/usd"))
        listOf("", "USD", "USDT", "E", "ETH EUR", "../x", "ETH-EUR", "ETH-USDT&x=1").forEach { assertNull(it, Cripto.normalizar(it)) }
        assertTrue(Cripto.es("ETH-USDT") && Cripto.es("ETH-USD") && !Cripto.es("ETH"))
        assertEquals("ETH" to "USDT", Cripto.nombre("ETH-USDT") to Cripto.contra("ETH-USDT"))
    }

    @Test fun unaMonedaNoSeDuplicaAlCambiarDePar() {
        val hora = Instant.parse("2026-12-15T12:00:00Z")
        val antes = listOf("BTC-USD", "ETH-USDT").fold(ListaVigilancia()) { l, s -> l.anadir(s).first }
            .recibir(listOf(Cotizacion("BTC-USD", 45_000.0, 46_000.0, hora.toEpochMilli())), SiempreAbierto(), hora).first
            .alertas("BTC-USD", 45_010.0, 5.0)
        val (lista, alta) = antes.anadir("BTC-USDT")
        assertEquals(Alta.HECHO, alta)
        assertEquals(listOf("BTC-USDT", "ETH-USDT"), lista.valores.map { it.simbolo })
        assertEquals(Vigilado("BTC-USDT", Objetivo(45_010.0), 5.0), lista.valores.first())
        // En USDT ya está por encima del nivel: eso no es «llegar».
        assertTrue(lista.recibir(listOf(Cotizacion("BTC-USDT", 45_050.0, 46_000.0, hora.toEpochMilli())), SiempreAbierto(), hora).second.isEmpty())
        // Una acción que se llama igual que una moneda es otra cosa.
        assertEquals(3, lista.anadir("BTC").first.valores.size)
    }

    @Test fun elCambioConSigno() = assertEquals(listOf("+1.20 %", "−2.87 %"), listOf(1.2, -2.871).map(::textoCambioConSigno))

    @Test fun lasCriptomonedasAvisanUnaVezPorDiaDelTelefono() {
        val mexico = SiempreAbierto { java.time.ZoneId.of("America/Mexico_City") }
        fun momento(t: String) = Instant.parse(t)
        var lista = ListaVigilancia(listOf(Vigilado("ETH-USD", porcentaje = 3.0)))
        fun avisos(t: String): Int {
            val (nueva, a) = lista.recibir(listOf(Cotizacion("ETH-USD", 104.0, 100.0, momento(t).toEpochMilli())), mexico, momento(t))
            lista = nueva
            return a.size
        }
        assertEquals(1, avisos("2026-12-13T05:00:00Z")) // sábado 12 a las 23:00
        assertEquals(0, avisos("2026-12-13T05:45:00Z"))
        assertEquals(1, avisos("2026-12-13T06:15:00Z")) // ya es domingo en México
    }

    @Test fun elDiaEsElDeNuevaYorkNoElDelTelefono() {
        // 20:30 en Nueva York: en UTC ya es miércoles, pero para la bolsa sigue siendo martes.
        val dato = Cotizacion("AAPL", 104.0, 100.0, Instant.parse("2026-12-15T21:00:00Z").toEpochMilli())
        val lista = ListaVigilancia(listOf(Vigilado("AAPL", porcentaje = 3.0)))
        val (nueva, avisos) = lista.recibir(listOf(dato), Mercado.NUEVA_YORK, Instant.parse("2026-12-16T01:30:00Z"))
        assertEquals(1, avisos.size)
        assertEquals("2026-12-15", nueva.valores.single().avisadoEl)
    }
}
