package io.github.aloetacmd.pruebasandroid.core.ui

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalConfiguration
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/**
 * El idioma con el que se está mostrando la app (el del teléfono, o el elegido solo para
 * esta app en Ajustes > Apps > Hábitos > Idioma). Sirve para nombres de días y fechas.
 */
@Composable
@ReadOnlyComposable
fun idiomaActual(): Locale = LocalConfiguration.current.locales[0]

/**
 * El mismo contexto, con los textos en el idioma elegido para la app. Hace falta en widgets y
 * notificaciones: si Android arranca la app sin abrir ninguna pantalla, usa el idioma del teléfono.
 */
fun Context.enIdiomaDeLaApp(): Context {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return this
    val elegidos = getSystemService(LocaleManager::class.java).applicationLocales
    if (elegidos.isEmpty) return this
    return createConfigurationContext(Configuration(resources.configuration).apply { setLocales(elegidos) })
}

/** "9:00" o "9:00 AM", según el idioma. */
fun formatoHora(hora: LocalTime, idioma: Locale): String =
    hora.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(idioma))
