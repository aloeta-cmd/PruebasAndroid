package io.github.aloetacmd.pruebasandroid.feature.estadisticas

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.aloetacmd.pruebasandroid.core.model.Calendario
import io.github.aloetacmd.pruebasandroid.core.model.Habito
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import android.text.format.DateFormat
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.aloetacmd.pruebasandroid.core.ui.R
import io.github.aloetacmd.pruebasandroid.core.ui.ClavesCompartidas
import io.github.aloetacmd.pruebasandroid.core.ui.IconoHabito
import io.github.aloetacmd.pruebasandroid.core.ui.colorHabito
import io.github.aloetacmd.pruebasandroid.core.ui.compartido
import io.github.aloetacmd.pruebasandroid.core.ui.Vibraciones
import io.github.aloetacmd.pruebasandroid.core.ui.vibracion
import io.github.aloetacmd.pruebasandroid.core.ui.formatoHora
import io.github.aloetacmd.pruebasandroid.core.ui.idiomaActual
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

private const val SEMANAS_HISTORIAL = 16

/** Estadísticas e historial de un hábito; permite corregir días pasados. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaDetalle(
    habito: Habito,
    hoy: LocalDate,
    puedeSubir: Boolean,
    puedeBajar: Boolean,
    onVolver: () -> Unit,
    onEditar: () -> Unit,
    onSumar: (dia: LocalDate, delta: Int) -> Unit,
    onMover: (direccion: Int) -> Unit,
) {
    val color = colorHabito(habito.color)
    // El día elegido en el calendario (como texto, para que sobreviva a un giro de pantalla).
    var diaElegidoTexto by rememberSaveable { mutableStateOf(hoy.toString()) }
    val diaElegido = LocalDate.parse(diaElegidoTexto)
    var menu by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(habito.nombre, maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.volver))
                    }
                },
                actions = {
                    IconButton(onClick = onEditar) { Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.editar)) }
                    Box {
                        IconButton(onClick = { menu = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.mas_opciones))
                        }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.subir)) },
                                leadingIcon = { Icon(Icons.Default.KeyboardArrowUp, null) },
                                enabled = puedeSubir,
                                onClick = { onMover(-1); menu = false },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.bajar)) },
                                leadingIcon = { Icon(Icons.Default.KeyboardArrowDown, null) },
                                enabled = puedeBajar,
                                onClick = { onMover(+1); menu = false },
                            )
                        }
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Cabecera(habito, hoy, color)
            Estadisticas(habito, hoy)
            Historial(habito, hoy, color, diaElegido, onElegir = { diaElegidoTexto = it.toString() })
            CorregirDia(habito, diaElegido, hoy, color, onSumar)
        }
    }
}

@Composable
private fun Cabecera(habito: Habito, hoy: LocalDate, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        // Mismo icono y misma clave que en la tarjeta: Compose anima el paso de uno a otro.
        IconoHabito(
            emoji = habito.emoji,
            color = color,
            progreso = habito.progreso(hoy),
            cumplido = habito.cumplido(hoy),
            tamano = 88.dp,
            modifier = Modifier.compartido(ClavesCompartidas.icono(habito.id)),
        )
        Spacer(Modifier.width(16.dp))
        Column {
            Text(
                habito.nombre,
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.compartido(ClavesCompartidas.nombre(habito.id)),
            )
            Text(
                pluralStringResource(R.plurals.meta_veces, habito.meta, habito.meta),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            habito.horaRecordatorio()?.let { hora ->
                Text(
                    stringResource(R.string.recordatorio_a, formatoHora(hora, idiomaActual())),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun Estadisticas(habito: Habito, hoy: LocalDate) {
    val racha = habito.rachaActual(hoy)
    val mejor = habito.mejorRacha()
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Dato("🔥", stringResource(R.string.racha_actual), dias(racha), Modifier.weight(1f))
            Dato("🏆", stringResource(R.string.mejor_racha), dias(mejor), Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Dato("✅", stringResource(R.string.dias_cumplidos), "${habito.diasCumplidos().size}", Modifier.weight(1f))
            Dato(
                "📈",
                stringResource(R.string.ultimos_30),
                stringResource(R.string.porcentaje, (habito.constancia(hoy, 30) * 100).toInt()),
                Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun dias(n: Int) = pluralStringResource(R.plurals.dias, n, n)

@Composable
private fun Dato(emoji: String, etiqueta: String, valor: String, modifier: Modifier = Modifier) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = modifier,
    ) {
        Column(Modifier.padding(16.dp)) {
            Text("$emoji $etiqueta", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(valor, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        }
    }
}

/** Cuadrícula estilo GitHub: una columna por semana, una fila por día (lunes arriba). */
@Composable
private fun Historial(
    habito: Habito,
    hoy: LocalDate,
    color: Color,
    elegido: LocalDate,
    onElegir: (LocalDate) -> Unit,
) {
    val semanas = Calendario.semanas(hoy, SEMANAS_HISTORIAL)
    val vacio = MaterialTheme.colorScheme.surfaceVariant
    OutlinedCard {
        Column(Modifier.padding(16.dp)) {
            Text(stringResource(R.string.historial), style = MaterialTheme.typography.titleMedium)
            Text(
                pluralStringResource(R.plurals.historial_sub, SEMANAS_HISTORIAL, SEMANAS_HISTORIAL),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                // Columna de letras de los días
                Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f)) {
                    // Solo lunes, miércoles, viernes y domingo, para no saturar (L X V D / M W F S).
                    val idioma = idiomaActual()
                    DayOfWeek.entries.map {
                        if (it.value % 2 == 1) it.getDisplayName(TextStyle.NARROW, idioma).uppercase(idioma) else ""
                    }.forEach { letra ->
                        Box(Modifier.fillMaxWidth().aspectRatio(1f), contentAlignment = Alignment.Center) {
                            Text(letra, fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                for (semana in semanas) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f)) {
                        for (dia in semana) {
                            Celda(habito, dia, color, vacio, dia == elegido, dia == hoy, onElegir)
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.align(Alignment.End)) {
                Text(stringResource(R.string.menos) + " ", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                listOf(0f, 0.33f, 0.66f, 1f).forEach { p ->
                    Box(
                        Modifier
                            .padding(horizontal = 1.5.dp)
                            .size(11.dp)
                            .background(colorCelda(p, color, vacio), RoundedCornerShape(2.dp)),
                    )
                }
                Text(" " + stringResource(R.string.mas), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private fun colorCelda(progreso: Float, color: Color, vacio: Color): Color =
    if (progreso <= 0f) vacio else color.copy(alpha = 0.3f + 0.7f * progreso)

@Composable
private fun Celda(
    habito: Habito,
    dia: LocalDate?,
    color: Color,
    vacio: Color,
    elegido: Boolean,
    esHoy: Boolean,
    onElegir: (LocalDate) -> Unit,
) {
    val forma = RoundedCornerShape(3.dp)
    val idioma = idiomaActual()
    val base = Modifier.fillMaxWidth().aspectRatio(1f)
    if (dia == null) {
        Spacer(base) // día futuro
        return
    }
    val borde = when {
        elegido -> MaterialTheme.colorScheme.onSurface
        esHoy -> color
        else -> Color.Transparent
    }
    val descripcion = stringResource(R.string.dia_cuenta, formatoDia(dia, idioma), habito.cuenta(dia), habito.meta)
    Box(
        base
            .background(colorCelda(habito.progreso(dia), color, vacio), forma)
            .border(if (elegido) 2.dp else 1.dp, borde, forma)
            .clickable { onElegir(dia) }
            .semantics { contentDescription = descripcion },
    )
}

/** "Domingo, 13 de diciembre" / "Sunday, December 13", según el idioma. */
private fun formatoDia(dia: LocalDate, idioma: Locale): String =
    dia.format(DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(idioma, "EEEEdMMMM"), idioma))
        .replaceFirstChar { it.uppercase(idioma) }

/** Permite sumar o restar en el día elegido (útil si se olvidó marcar ayer). */
@Composable
private fun CorregirDia(
    habito: Habito,
    dia: LocalDate,
    hoy: LocalDate,
    color: Color,
    onSumar: (LocalDate, Int) -> Unit,
) {
    val vib = vibracion()
    val cuenta = habito.cuenta(dia)
    Card(colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.12f))) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    if (dia == hoy) stringResource(R.string.hoy) else formatoDia(dia, idiomaActual()),
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    stringResource(R.string.cuenta_de_meta, cuenta, habito.meta) + if (habito.cumplido(dia)) " ✓" else "",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            FilledTonalIconButton(onClick = { Vibraciones.restar(vib); onSumar(dia, -1) }, enabled = cuenta > 0) {
                Text("−", fontSize = 20.sp)
            }
            Spacer(Modifier.width(8.dp))
            FilledIconButton(
                onClick = { Vibraciones.sumar(vib); onSumar(dia, +1) },
                colors = IconButtonDefaults.filledIconButtonColors(containerColor = color, contentColor = Color.White),
            ) { Text("+", fontSize = 20.sp) }
        }
    }
}
