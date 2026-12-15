package io.github.aloetacmd.pruebasandroid.feature.estadisticas

import android.text.format.DateFormat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.aloetacmd.pruebasandroid.core.model.Banda
import io.github.aloetacmd.pruebasandroid.core.model.Calendario
import io.github.aloetacmd.pruebasandroid.core.model.Habito
import io.github.aloetacmd.pruebasandroid.core.model.Tablero
import io.github.aloetacmd.pruebasandroid.core.ui.ClavesCompartidas
import io.github.aloetacmd.pruebasandroid.core.ui.ConLlama
import io.github.aloetacmd.pruebasandroid.core.ui.IconoHabito
import io.github.aloetacmd.pruebasandroid.core.ui.R
import io.github.aloetacmd.pruebasandroid.core.ui.TarjetaVolumen
import io.github.aloetacmd.pruebasandroid.core.ui.Tonos
import io.github.aloetacmd.pruebasandroid.core.ui.Vibraciones
import io.github.aloetacmd.pruebasandroid.core.ui.compartido
import io.github.aloetacmd.pruebasandroid.core.ui.formatoHora
import io.github.aloetacmd.pruebasandroid.core.ui.idiomaActual
import io.github.aloetacmd.pruebasandroid.core.ui.tonosHabito
import io.github.aloetacmd.pruebasandroid.core.ui.vibracion
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

private const val SEMANAS_HISTORIAL = 20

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
    val tonos = tonosHabito(habito.color)
    // El día elegido en el calendario (como texto, para que sobreviva a un giro de pantalla).
    var diaElegidoTexto by rememberSaveable { mutableStateOf(hoy.toString()) }
    val diaElegido = LocalDate.parse(diaElegidoTexto)
    var menu by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { } /* el nombre ya sale en grande debajo */,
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
            Cabecera(habito, hoy, tonos)
            Estadisticas(habito, hoy)
            CalendarioMes(habito, hoy, tonos, diaElegido, onElegir = { diaElegidoTexto = it.toString() })
            CorregirDia(habito, diaElegido, hoy, tonos, onSumar)
            MapaDeCalor(habito, hoy, tonos)
        }
    }
}

@Composable
private fun Cabecera(habito: Habito, hoy: LocalDate, tonos: Tonos) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        // Mismo icono y misma clave que en la tarjeta: Compose anima el paso de uno a otro.
        IconoHabito(
            emoji = habito.emoji,
            cumplido = habito.cumplido(hoy),
            tamano = 120.dp,
            modifier = Modifier.compartido(ClavesCompartidas.icono(habito.id)),
        )
        Spacer(Modifier.height(10.dp))
        Text(
            habito.nombre,
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.compartido(ClavesCompartidas.nombre(habito.id)).semantics { heading() },
        )
        Spacer(Modifier.height(8.dp))
        // "Todos los días · 21:30" o "Meta: 8 veces al día · 21:30".
        val frecuencia = if (habito.meta == 1) stringResource(R.string.todos_los_dias) else pluralStringResource(R.plurals.meta_veces, habito.meta, habito.meta)
        val hora = habito.horaRecordatorio()?.let { " · " + formatoHora(it, idiomaActual()) }.orEmpty()
        Text(
            frecuencia + hora,
            style = MaterialTheme.typography.labelLarge,
            color = tonos.texto,
            modifier = Modifier.background(tonos.fondo, CircleShape).padding(horizontal = 16.dp, vertical = 7.dp),
        )
    }
}

@Composable
private fun Estadisticas(habito: Habito, hoy: LocalDate) {
    val racha = habito.rachaActual(hoy)
    val mejor = habito.mejorRacha()
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.height(IntrinsicSize.Min)) {
        Dato("$racha", stringResource(R.string.racha_actual), dias(racha), Modifier.weight(1f), MaterialTheme.colorScheme.tertiary, llama = racha > 0)
        Dato("$mejor", stringResource(R.string.mejor_racha), dias(mejor), Modifier.weight(1f))
        val porcentaje = stringResource(R.string.porcentaje, (habito.constancia(hoy, 30) * 100).roundToInt())
        Dato(porcentaje, stringResource(R.string.ultimos_30), porcentaje, Modifier.weight(1f))
    }
}

@Composable
private fun dias(n: Int) = pluralStringResource(R.plurals.dias, n, n)

/** Una cifra grande. TalkBack la lee entera: "Racha actual: 12 días". */
@Composable
private fun Dato(valor: String, etiqueta: String, leido: String, modifier: Modifier, color: Color = MaterialTheme.colorScheme.onSurface, llama: Boolean = false) {
    TarjetaVolumen(modifier.fillMaxHeight().clearAndSetSemantics { contentDescription = "$etiqueta: $leido" }, forma = MaterialTheme.shapes.medium) {
        Column(Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            if (llama) ConLlama(valor, estilo = MaterialTheme.typography.headlineMedium, color = color) else Text(valor, style = MaterialTheme.typography.headlineMedium, color = color, maxLines = 1)
            Text(etiqueta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
    }
}

/** El mes, con los días seguidos unidos por una banda de color. Se toca un día para corregirlo. */
@Composable
private fun CalendarioMes(habito: Habito, hoy: LocalDate, tonos: Tonos, elegido: LocalDate, onElegir: (LocalDate) -> Unit) {
    var mesTexto by rememberSaveable { mutableStateOf(YearMonth.from(hoy).toString()) }
    val mes = YearMonth.parse(mesTexto)
    val idioma = idiomaActual()
    val esquema = MaterialTheme.colorScheme
    val esActual = mes == YearMonth.from(hoy)
    TarjetaVolumen(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    val patron = if (mes.year == hoy.year) "LLLL" else DateFormat.getBestDateTimePattern(idioma, "LLLLyyyy")
                    Text(
                        mes.atDay(1).format(DateTimeFormatter.ofPattern(patron, idioma)).replaceFirstChar { it.uppercase(idioma) },
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(stringResource(R.string.toca_para_corregir), style = MaterialTheme.typography.bodySmall, color = esquema.onSurfaceVariant)
                }
                IconButton(onClick = { mesTexto = mes.minusMonths(1).toString() }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = stringResource(R.string.mes_anterior))
                }
                IconButton(onClick = { mesTexto = mes.plusMonths(1).toString() }, enabled = !esActual) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = stringResource(R.string.mes_siguiente))
                }
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp).clearAndSetSemantics { }) {
                DayOfWeek.entries.forEach {
                    Text(
                        it.getDisplayName(TextStyle.NARROW, idioma).uppercase(idioma),
                        style = MaterialTheme.typography.labelMedium,
                        color = esquema.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            for (fila in Calendario.mes(mes)) {
                val bandas = Calendario.bandas(fila, habito::cumplido)
                Row(Modifier.fillMaxWidth()) {
                    fila.forEachIndexed { i, dia ->
                        if (dia == null) Spacer(Modifier.weight(1f)) else DiaDelMes(habito, dia, hoy, bandas[i], tonos, dia == elegido, onElegir, Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun DiaDelMes(
    habito: Habito,
    dia: LocalDate,
    hoy: LocalDate,
    banda: Banda?,
    tonos: Tonos,
    elegido: Boolean,
    onElegir: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val esquema = MaterialTheme.colorScheme
    val futuro = dia.isAfter(hoy)
    val idioma = idiomaActual()
    val descripcion = stringResource(R.string.dia_cuenta, formatoDia(dia, idioma), habito.cuenta(dia), habito.meta)
    val hoyCumplido = dia == hoy && banda != null
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(42.dp)
            .drawBehind {
                val alto = 34.dp.toPx()
                val y = (size.height - alto) / 2
                val r = alto / 2
                if (banda != null) {
                    // La banda llega al borde de la celda donde sigue, y acaba redonda donde se corta.
                    val x1 = if (banda.unidaAntes) 0f else size.width / 2 - r
                    val x2 = if (banda.unidaDespues) size.width else size.width / 2 + r
                    val izq = CornerRadius(if (banda.unidaAntes) 0f else r)
                    val der = CornerRadius(if (banda.unidaDespues) 0f else r)
                    drawPath(
                        Path().apply { addRoundRect(RoundRect(Rect(x1, y, x2, y + alto), izq, der, der, izq)) },
                        tonos.fondo,
                    )
                } else if (!futuro && habito.cuenta(dia) > 0) {
                    drawCircle(tonos.fondo, r, style = Stroke(2.dp.toPx())) // empezado, sin llegar a la meta
                }
                if (hoyCumplido) drawCircle(tonos.profundo, r)
                if (elegido) drawCircle(esquema.onSurface, r - 1.dp.toPx(), style = Stroke(2.dp.toPx()))
                else if (dia == hoy) drawCircle(tonos.fuerte, r - 1.dp.toPx(), style = Stroke(2.dp.toPx()))
            }
            .clip(CircleShape)
            .clickable(enabled = !futuro) { onElegir(dia) }
            .semantics {
                contentDescription = descripcion
                selected = elegido
            },
    ) {
        Text(
            "${dia.dayOfMonth}",
            style = MaterialTheme.typography.labelLarge,
            color = when {
                futuro -> esquema.onSurfaceVariant.copy(alpha = 0.5f)
                hoyCumplido -> Color.White
                banda != null -> tonos.texto
                else -> esquema.onSurface
            },
            modifier = Modifier.clearAndSetSemantics { },
        )
    }
}

/** Las últimas 20 semanas de un vistazo (estilo GitHub): una columna por semana, lunes arriba. */
@Composable
private fun MapaDeCalor(habito: Habito, hoy: LocalDate, tonos: Tonos) {
    val niveles = remember(habito, hoy) { Tablero.mapaCalor(listOf(habito), hoy, SEMANAS_HISTORIAL, habito.id) }
    val esquema = MaterialTheme.colorScheme
    val colores = List(Tablero.NIVEL_MAX + 1) { n -> if (n == 0) esquema.surfaceVariant else lerp(tonos.fondo, tonos.fuerte, n / 4f) }
    TarjetaVolumen(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    pluralStringResource(R.plurals.ultimas_semanas, SEMANAS_HISTORIAL, SEMANAS_HISTORIAL),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                val cumplidos = niveles.flatten().count { it == Tablero.NIVEL_MAX }
                Text(dias(cumplidos), style = MaterialTheme.typography.labelLarge, color = esquema.onSurfaceVariant)
            }
            Spacer(Modifier.height(12.dp))
            Canvas(Modifier.fillMaxWidth().aspectRatio(SEMANAS_HISTORIAL / 7f)) {
                val paso = size.width / SEMANAS_HISTORIAL
                val celda = paso * 0.82f
                niveles.forEachIndexed { x, semana ->
                    semana.forEachIndexed { y, nivel ->
                        if (nivel != null) {
                            drawRoundRect(colores[nivel], Offset(x * paso, y * paso), Size(celda, celda), CornerRadius(celda * 0.3f))
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.align(Alignment.End).clearAndSetSemantics { }) {
                Text(stringResource(R.string.menos) + " ", style = MaterialTheme.typography.labelSmall, color = esquema.onSurfaceVariant)
                colores.forEach { c -> Box(Modifier.padding(horizontal = 1.5.dp).size(12.dp).background(c, RoundedCornerShape(4.dp))) }
                Text(" " + stringResource(R.string.mas), style = MaterialTheme.typography.labelSmall, color = esquema.onSurfaceVariant)
            }
        }
    }
}

/** "Domingo, 13 de diciembre" / "Sunday, December 13", según el idioma. */
private fun formatoDia(dia: LocalDate, idioma: Locale): String =
    dia.format(DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(idioma, "EEEEdMMMM"), idioma))
        .replaceFirstChar { it.uppercase(idioma) }

/** Permite sumar o restar en el día elegido (útil si se olvidó marcar ayer). */
@Composable
private fun CorregirDia(habito: Habito, dia: LocalDate, hoy: LocalDate, tonos: Tonos, onSumar: (LocalDate, Int) -> Unit) {
    val vib = vibracion()
    val cuenta = habito.cuenta(dia)
    TarjetaVolumen(Modifier.fillMaxWidth(), fondo = tonos.fondo) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(if (dia == hoy) stringResource(R.string.hoy) else formatoDia(dia, idiomaActual()), style = MaterialTheme.typography.titleSmall, color = tonos.texto)
                Text(
                    stringResource(R.string.cuenta_de_meta, cuenta, habito.meta) + if (habito.cumplido(dia)) " ✓" else "",
                    style = MaterialTheme.typography.titleMedium,
                    color = tonos.texto,
                )
            }
            val colores = IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                contentColor = MaterialTheme.colorScheme.onSurface,
            )
            val restar = stringResource(R.string.restar_uno)
            FilledIconButton(
                onClick = { Vibraciones.restar(vib); onSumar(dia, -1) },
                enabled = cuenta > 0,
                colors = colores,
                modifier = Modifier.semantics { contentDescription = restar },
            ) { Text("−", fontSize = 20.sp) }
            Spacer(Modifier.width(8.dp))
            val sumar = stringResource(R.string.sumar_uno)
            FilledIconButton(
                onClick = { Vibraciones.sumar(vib); onSumar(dia, +1) },
                colors = colores,
                modifier = Modifier.semantics { contentDescription = sumar },
            ) { Text("+", fontSize = 20.sp) }
        }
    }
}
