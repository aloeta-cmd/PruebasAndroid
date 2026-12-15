package io.github.aloetacmd.pruebasandroid.feature.habitos

import android.text.format.DateFormat
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import io.github.aloetacmd.pruebasandroid.core.model.Animo
import io.github.aloetacmd.pruebasandroid.core.model.Compania
import io.github.aloetacmd.pruebasandroid.core.model.Habito
import io.github.aloetacmd.pruebasandroid.core.model.Mascota
import io.github.aloetacmd.pruebasandroid.core.model.Ruta
import io.github.aloetacmd.pruebasandroid.core.model.Situacion
import io.github.aloetacmd.pruebasandroid.core.model.Tablero
import io.github.aloetacmd.pruebasandroid.core.ui.ConLlama
import io.github.aloetacmd.pruebasandroid.core.ui.Dibujo
import io.github.aloetacmd.pruebasandroid.core.ui.Pinguino
import io.github.aloetacmd.pruebasandroid.core.ui.R
import io.github.aloetacmd.pruebasandroid.core.ui.coloresRuta
import io.github.aloetacmd.pruebasandroid.core.ui.idiomaActual
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.PI
import kotlin.math.sin

/**
 * La cabecera de «Hoy»: la montaña, la cifra del día, lo que dice el pingüino y la mini-ruta, por la
 * que avanza una parada con cada hábito hecho. Sin hábitos es el «campamento base».
 */
@Composable
fun CabeceraRuta(
    habitos: List<Habito>,
    ahora: LocalDateTime,
    recienMarcado: Boolean,
    marcas: Int,
    onLogros: () -> Unit,
    menu: @Composable () -> Unit,
) {
    val hoy = ahora.toLocalDate()
    val hechos = habitos.count { it.cumplido(hoy) }
    val colores = coloresRuta()
    val vacio = habitos.isEmpty()
    val compania = Mascota.hoy(habitos, hoy, ahora.toLocalTime(), recienMarcado)
    Column(
        Modifier
            .fillMaxWidth()
            .testTag("cabecera")
            .background(colores.cielo)
            .drawBehind { paisaje(colores.montana, colores.nieve) }
            .statusBarsPadding(),
    ) {
        Barra(habitos, hoy, onLogros, menu)
        BoxWithConstraints(Modifier.fillMaxWidth().heightIn(min = ALTO_ESCENA)) {
            // En un móvil estrecho el pingüino encoge un poco y le deja sitio a la frase.
            val escala = (maxWidth / 411.dp).coerceIn(0.72f, 1f)
            val estrecha = maxWidth < 340.dp
            // La imagen trae aire a los lados (para el salto y los brazos abiertos): se deja que sobresalga.
            Box(Modifier.align(Alignment.BottomEnd).size(172.dp * escala, 196.dp * escala).testTag("pinguino"), contentAlignment = Alignment.Center) {
                Pinguino(if (vacio) Animo.SALUDA else compania.animo, Modifier.requiredSize(232.dp * escala), pulso = marcas, entrar = true)
            }
            Column(Modifier.padding(start = 24.dp, end = 176.dp * escala, bottom = if (vacio) 60.dp else 32.dp)) {
                if (vacio) {
                    Text(
                        stringResource(R.string.vacio_titulo),
                        style = MaterialTheme.typography.displaySmall,
                        color = colores.sobreCielo,
                        modifier = Modifier.padding(top = 16.dp, bottom = 8.dp).semantics { heading() },
                    )
                    Text(stringResource(R.string.vacio_texto), style = MaterialTheme.typography.bodyLarge, color = colores.sobreCielo)
                } else {
                    Cifra(hechos, habitos.size)
                    Voz(compania, hoy, hechos, estrecha)
                }
            }
        }
        if (vacio) Spacer(Modifier.height(56.dp)) else MiniRuta(hechos, habitos.size)
    }
}

/** La fecha, la racha global (lleva a Logros) y los ajustes. */
@Composable
private fun Barra(habitos: List<Habito>, hoy: LocalDate, onLogros: () -> Unit, menu: @Composable () -> Unit) {
    val idioma = idiomaActual()
    val blanco = coloresRuta().sobreCielo
    // "lunes 14" / "Monday 14": el orden correcto lo decide Android según el idioma.
    val fecha = hoy.format(DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(idioma, "EEEEd"), idioma)).replaceFirstChar { it.uppercase(idioma) }
    Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(fecha, style = MaterialTheme.typography.titleLarge, color = blanco, modifier = Modifier.weight(1f).semantics { heading() })
        val racha = remember(habitos, hoy) { Tablero.rachaGlobal(habitos, hoy) }
        if (racha > 0) {
            val descripcion = stringResource(R.string.dia_de_racha, pluralStringResource(R.plurals.dias, racha, racha))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .height(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onLogros)
                    .semantics { contentDescription = descripcion }
                    .padding(horizontal = 12.dp),
            ) {
                ConLlama("$racha", Modifier.clearAndSetSemantics { }, MaterialTheme.typography.titleLarge, blanco)
            }
        }
        menu()
    }
}

/** El botón de ajustes con su menú. */
@Composable
fun MenuAjustes(hayHabitos: Boolean, onExportar: () -> Unit, onImportar: () -> Unit, onAcercaDe: () -> Unit) {
    var abierto by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { abierto = true }, modifier = Modifier.testTag("menu")) {
            Icon(Icons.Default.Settings, contentDescription = stringResource(R.string.mas_opciones), tint = coloresRuta().sobreCielo)
        }
        DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            DropdownMenuItem(text = { Text(stringResource(R.string.exportar)) }, onClick = { abierto = false; onExportar() }, enabled = hayHabitos)
            DropdownMenuItem(text = { Text(stringResource(R.string.importar)) }, onClick = { abierto = false; onImportar() })
            DropdownMenuItem(text = { Text(stringResource(R.string.ajustes_y_acerca)) }, onClick = { abierto = false; onAcercaDe() })
        }
    }
}

/** "3/6" en enorme. Al sumar, el número nuevo sube desde abajo. */
@Composable
private fun Cifra(hechos: Int, total: Int) {
    val colores = coloresRuta()
    val descripcion = stringResource(R.string.progreso_ruta, hechos, total)
    AnimatedContent(
        targetState = hechos,
        transitionSpec = { (slideInVertically(spring(0.6f, Spring.StiffnessMediumLow)) { it / 2 } + fadeIn()) togetherWith fadeOut() },
        label = "cifra",
        modifier = Modifier.clearAndSetSemantics { contentDescription = descripcion },
    ) { n ->
        Text(
            buildAnnotatedString {
                append("$n")
                withStyle(SpanStyle(fontSize = 38.sp, color = colores.sobreCielo.copy(alpha = 0.75f))) { append("/$total") }
            },
            style = MaterialTheme.typography.displayLarge,
            fontSize = 88.sp,
            lineHeight = 92.sp,
            color = colores.sobreCielo,
            maxLines = 1,
        )
    }
}

/** Lo que dice el pingüino. Los lectores de pantalla leen la frase nueva cuando cambia. */
@Composable
private fun Voz(compania: Compania, hoy: LocalDate, hechos: Int, estrecha: Boolean) {
    val situacion = Ruta.situacion(compania, hechos)
    val frases = stringArrayResource(frasesDe(situacion))
    val frase = frases[Ruta.variante(hoy, hechos, frases.size)]
    val habito = compania.habito
    Text(
        if (situacion == Situacion.PELIGRO && habito != null) frase.format(idiomaActual(), abreviar(habito.nombre), compania.racha) else frase,
        style = MaterialTheme.typography.titleMedium.let { if (estrecha) it.copy(fontSize = 14.sp, lineHeight = 19.sp) else it },
        color = coloresRuta().sobreCielo,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

/** Un nombre muy largo se acorta dentro de la frase (entero se lee en su tarjeta). */
private fun abreviar(nombre: String) = if (nombre.length <= 20) nombre else nombre.take(19).trimEnd() + "…"

/** Cabe la cifra y una frase de cuatro líneas: así la cabecera mide lo mismo diga lo que diga. */
private val ALTO_ESCENA = 224.dp

private fun frasesDe(s: Situacion): Int = when (s) {
    Situacion.SALIDA_MANANA -> R.array.voz_salida_manana
    Situacion.SALIDA_TARDE -> R.array.voz_salida_tarde
    Situacion.SALIDA_NOCHE -> R.array.voz_salida_noche
    Situacion.RUTA_MANANA -> R.array.voz_ruta_manana
    Situacion.RUTA_TARDE -> R.array.voz_ruta_tarde
    Situacion.RUTA_NOCHE -> R.array.voz_ruta_noche
    Situacion.ULTIMA -> R.array.voz_ultima
    Situacion.CUMBRE -> R.array.voz_cumbre
    Situacion.PELIGRO -> R.array.voz_peligro
    Situacion.NIEBLA -> R.array.voz_niebla
    Situacion.CAMPAMENTO -> R.array.voz_campamento
}

/** La montaña detrás del pingüino y la nieve, que es el fondo de la lista. */
private fun DrawScope.paisaje(montana: androidx.compose.ui.graphics.Color, nieve: androidx.compose.ui.graphics.Color) {
    val suelo = size.height - 104.dp.toPx()
    val cima = Offset(size.width * 0.70f, suelo - 168.dp.toPx())
    val ancho = 190.dp.toPx()
    drawPath(
        Path().apply {
            moveTo(cima.x - ancho, size.height)
            lineTo(cima.x - ancho * 0.06f, cima.y + 8.dp.toPx())
            quadraticTo(cima.x, cima.y - 6.dp.toPx(), cima.x + ancho * 0.06f, cima.y + 8.dp.toPx())
            lineTo(cima.x + ancho, size.height)
            close()
        },
        montana,
    )
    drawPath(
        Path().apply {
            moveTo(0f, suelo + 34.dp.toPx())
            cubicTo(size.width * 0.28f, suelo - 14.dp.toPx(), size.width * 0.55f, suelo + 40.dp.toPx(), size.width, suelo)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        },
        nieve,
    )
}

/** Un tramo del camino: sube de izquierda a derecha con una ondulación suave. */
private fun punto(t: Float, ancho: Float, alto: Float, margen: Float, onda: Float) =
    Offset(margen + (ancho - 2 * margen) * t, alto * (0.74f - 0.40f * t) + sin(t * 2 * PI).toFloat() * onda)

/** El camino de hoy: una parada por hábito, la bandera al final y el pingüino donde vas. */
@Composable
private fun MiniRuta(hechos: Int, total: Int) {
    val avance by animateFloatAsState(hechos.toFloat() / total, spring(0.7f, Spring.StiffnessVeryLow), label = "ruta")
    val esquema = MaterialTheme.colorScheme
    BoxWithConstraints(Modifier.fillMaxWidth().height(84.dp).clearAndSetSemantics { }) {
        val densidad = LocalDensity.current
        val ancho = constraints.maxWidth.toFloat()
        val alto = constraints.maxHeight.toFloat()
        val margen = with(densidad) { 40.dp.toPx() }
        val onda = with(densidad) { 7.dp.toPx() }
        Canvas(Modifier.fillMaxSize()) {
            fun tramo(desde: Float, hasta: Float) = Path().apply {
                for (i in 0..40) {
                    val p = punto(desde + (hasta - desde) * i / 40f, ancho, alto, margen, onda)
                    if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
                }
            }
            val grosor = 5.dp.toPx()
            drawPath(tramo(0f, 1f), esquema.outlineVariant, style = Stroke(grosor, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(0.1f, grosor * 2.1f))))
            if (avance > 0f) drawPath(tramo(0f, avance.coerceAtMost(1f)), esquema.secondary, style = Stroke(grosor, cap = StrokeCap.Round, join = StrokeJoin.Round))
            // Con muchos hábitos las paradas se tocarían: entonces solo queda el camino.
            if (total <= 12) {
                for (i in 1 until total) {
                    val t = i.toFloat() / total
                    val p = punto(t, ancho, alto, margen, onda)
                    val hecha = t <= avance + 0.001f
                    drawCircle(esquema.background, 8.dp.toPx(), p)
                    drawCircle(if (hecha) esquema.secondary else esquema.outline, 6.dp.toPx(), p, style = if (hecha) androidx.compose.ui.graphics.drawscope.Fill else Stroke(2.5.dp.toPx()))
                }
            }
        }
        fun Modifier.en(t: Float, dx: Float, dy: Float) = offset {
            val p = punto(t, ancho, alto, margen, onda)
            IntOffset((p.x - dx.dp.toPx()).toInt(), (p.y - dy.dp.toPx()).toInt())
        }
        Dibujo("✅", 40.dp, Modifier.en(1f, 6f, 46f))
        // El pingüino en su moneda.
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.en(avance, 18f, 18f).size(36.dp).clip(CircleShape).background(esquema.primaryContainer).border(2.5.dp, esquema.secondary, CircleShape),
        ) {
            Image(painterResource(R.drawable.mascota_se_anima), contentDescription = null, modifier = Modifier.requiredSize(96.dp).offset(y = 18.dp))
        }
    }
}

/** Mientras se ve la cabecera azul, la hora y la batería van en blanco; al salir, como estaban. */
@Composable
fun IconosDeEstadoClaros() {
    val actividad = LocalActivity.current ?: return
    val claro = MaterialTheme.colorScheme.background.luminance() > 0.5f
    DisposableEffect(actividad, claro) {
        val control = WindowCompat.getInsetsController(actividad.window, actividad.window.decorView)
        control.isAppearanceLightStatusBars = false
        onDispose { control.isAppearanceLightStatusBars = claro }
    }
}
