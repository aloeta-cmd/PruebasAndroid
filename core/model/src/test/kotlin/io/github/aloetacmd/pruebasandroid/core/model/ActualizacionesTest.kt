package io.github.aloetacmd.pruebasandroid.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant

class ActualizacionesTest {

    private val ejemplo = javaClass.getResource("/release-ejemplo.json")!!.readText()

    @Test fun `semver lee tags con y sin v, y con sufijo`() {
        assertEquals(Semver(1, 2, 3), Semver.leer("v1.2.3"))
        assertEquals(Semver(1, 2, 3), Semver.leer("1.2.3"))
        assertEquals(Semver(0, 0, 0, "dev"), Semver.leer("0.0.0-dev"))
        assertEquals(Semver(0, 0, 0, "dev.15"), Semver.leer("0.0.0-dev.15"))
        assertEquals(Semver(2, 0, 0), Semver.leer("2.0.0+build.7"))
        assertNull(Semver.leer("nightly"))
        assertNull(Semver.leer("1.2"))
    }

    @Test fun `semver compara números como números, no como texto`() {
        assertTrue(Semver.leer("0.10.0")!! > Semver.leer("0.9.0")!!)
        assertTrue(Semver.leer("1.0.0")!! > Semver.leer("0.99.99")!!)
        assertTrue(Semver.leer("0.9.1")!! > Semver.leer("0.9.0")!!)
        assertEquals(0, Semver.leer("v0.9.0")!!.compareTo(Semver.leer("0.9.0")!!))
    }

    @Test fun `una pre-release es anterior a la versión final`() {
        assertTrue(Semver.leer("1.0.0-beta")!! < Semver.leer("1.0.0")!!)
        assertTrue(Semver.leer("1.0.0-alpha")!! < Semver.leer("1.0.0-beta")!!)
    }

    @Test fun `lee la release de GitHub y elige el apk, no el aab`() {
        val r = ReleaseGitHub.leer(ejemplo)!!
        assertEquals("v1.2.0", r.tag)
        assertEquals("PruebasAndroid-v1.2.0.apk", r.apk!!.name)
        assertEquals(2942897L, r.apk!!.size)
        assertTrue(r.body!!.contains("Más widgets"))
    }

    @Test fun `json roto o sin tag devuelve null`() {
        assertNull(ReleaseGitHub.leer("{ esto no es json"))
        assertNull(ReleaseGitHub.leer("""{"name":"sin tag"}"""))
        assertNull(ReleaseGitHub.leer("""{"message":"API rate limit exceeded"}"""))
    }

    @Test fun `hay versión nueva cuando el tag es mayor que la instalada`() {
        val r = ReleaseGitHub.leer(ejemplo)!!
        val res = Actualizaciones.evaluar("0.9.0", r)
        assertTrue(res is Actualizaciones.Resultado.Nueva)
        assertEquals(Semver(1, 2, 0), (res as Actualizaciones.Resultado.Nueva).version)
    }

    @Test fun `al día con la misma versión o una mayor`() {
        val r = ReleaseGitHub.leer(ejemplo)!!
        assertEquals(Actualizaciones.Resultado.AlDia, Actualizaciones.evaluar("1.2.0", r))
        assertEquals(Actualizaciones.Resultado.AlDia, Actualizaciones.evaluar("1.3.0", r))
    }

    @Test fun `una versión de desarrollo siempre ve la release como nueva`() {
        val r = ReleaseGitHub.leer(ejemplo)!!
        assertTrue(Actualizaciones.evaluar("0.0.0-dev", r) is Actualizaciones.Resultado.Nueva)
        assertTrue(Actualizaciones.evaluar("algo-raro", r) is Actualizaciones.Resultado.Nueva)
    }

    @Test fun `la versión omitida no se ofrece sola, pero sí al buscar a mano`() {
        val r = ReleaseGitHub.leer(ejemplo)!!
        assertEquals(Actualizaciones.Resultado.Omitida, Actualizaciones.evaluar("0.9.0", r, omitida = "v1.2.0"))
        assertTrue(Actualizaciones.evaluar("0.9.0", r, omitida = "v1.2.0", manual = true) is Actualizaciones.Resultado.Nueva)
        // Si sale otra versión después de la omitida, sí se ofrece.
        assertTrue(Actualizaciones.evaluar("0.9.0", r, omitida = "v1.1.0") is Actualizaciones.Resultado.Nueva)
    }

    @Test fun `borradores, pre-releases o releases sin apk no aplican`() {
        val r = ReleaseGitHub.leer(ejemplo)!!
        assertEquals(Actualizaciones.Resultado.NoAplica, Actualizaciones.evaluar("0.9.0", r.copy(prerelease = true)))
        assertEquals(Actualizaciones.Resultado.NoAplica, Actualizaciones.evaluar("0.9.0", r.copy(draft = true)))
        assertEquals(Actualizaciones.Resultado.NoAplica, Actualizaciones.evaluar("0.9.0", r.copy(assets = r.assets.take(1))))
        assertEquals(Actualizaciones.Resultado.NoAplica, Actualizaciones.evaluar("0.9.0", r.copy(tag = "nightly")))
    }

    @Test fun `comprueba como mucho cada 12 horas y solo si está activado`() {
        val ahora = Instant.parse("2026-12-14T12:00:00Z")
        assertTrue(Actualizaciones.tocaComprobar(null, ahora, automatica = true))
        assertFalse(Actualizaciones.tocaComprobar(ahora.minus(Duration.ofHours(11)), ahora, automatica = true))
        assertTrue(Actualizaciones.tocaComprobar(ahora.minus(Duration.ofHours(12)), ahora, automatica = true))
        assertFalse(Actualizaciones.tocaComprobar(null, ahora, automatica = false))
        // Si el reloj del teléfono se atrasó, no se queda bloqueado para siempre.
        assertTrue(Actualizaciones.tocaComprobar(ahora.plus(Duration.ofDays(3)), ahora, automatica = true))
    }
}
