package io.github.aloetacmd.pruebasandroid.core.ui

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

/** "9:00" o "9:00 AM", según el idioma. */
fun formatoHora(hora: LocalTime, idioma: Locale): String =
    hora.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(idioma))
