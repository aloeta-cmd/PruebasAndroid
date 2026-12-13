package io.github.aloetacmd.pruebasandroid.baselineprofile

import androidx.benchmark.macro.BaselineProfileMode
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Mide el arranque en frío (app cerrada del todo → primera pantalla dibujada) de dos formas:
 *  - sinPerfil: el código se interpreta/compila "al vuelo" (JIT), como tras instalar un APK sin perfil.
 *  - conPerfil: el código del Baseline Profile se compila antes (AOT), como hace Google Play al instalar.
 *  - todoCompilado: referencia de "lo más rápido posible".
 *
 * Ejecutar: ./gradlew :baselineprofile:connectedBenchmarkReleaseAndroidTest
 */
@RunWith(AndroidJUnit4::class)
class ArranqueBenchmark {
    @get:Rule
    val regla = MacrobenchmarkRule()

    @Test
    fun sinPerfil() = medir(CompilationMode.None())

    @Test
    fun conPerfil() = medir(CompilationMode.Partial(BaselineProfileMode.Require))

    /** Referencia: TODO compilado de antemano (el máximo teórico; ocupa más y tarda más en instalar). */
    @Test
    fun todoCompilado() = medir(CompilationMode.Full())

    private fun medir(modo: CompilationMode) = regla.measureRepeated(
        packageName = PAQUETE,
        metrics = listOf(StartupTimingMetric()),
        compilationMode = modo,
        startupMode = StartupMode.COLD,
        iterations = 20,
        setupBlock = { pressHome() },
    ) {
        startActivityAndWait()
    }
}
