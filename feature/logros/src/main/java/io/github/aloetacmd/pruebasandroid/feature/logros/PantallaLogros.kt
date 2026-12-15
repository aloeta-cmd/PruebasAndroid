package io.github.aloetacmd.pruebasandroid.feature.logros

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.aloetacmd.pruebasandroid.core.model.Animo
import io.github.aloetacmd.pruebasandroid.core.model.EstadoLogro
import io.github.aloetacmd.pruebasandroid.core.model.Habito
import io.github.aloetacmd.pruebasandroid.core.model.Mascota
import io.github.aloetacmd.pruebasandroid.core.model.Racha
import io.github.aloetacmd.pruebasandroid.core.model.Tablero
import io.github.aloetacmd.pruebasandroid.core.ui.Aguamarina
import io.github.aloetacmd.pruebasandroid.core.ui.BarraInferior
import io.github.aloetacmd.pruebasandroid.core.ui.CargandoConRetraso
import io.github.aloetacmd.pruebasandroid.core.ui.PaletaHabitos
import io.github.aloetacmd.pruebasandroid.core.ui.Pestana
import io.github.aloetacmd.pruebasandroid.core.ui.Pinguino
import io.github.aloetacmd.pruebasandroid.core.ui.R
import io.github.aloetacmd.pruebasandroid.core.ui.TarjetaVolumen
import io.github.aloetacmd.pruebasandroid.core.ui.idiomaActual
import io.github.aloetacmd.pruebasandroid.core.ui.tonosHabito
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.TextStyle
import kotlin.random.Random

/**
 * Logros: la racha en grande con el pingüino y, debajo, las insignias. No sabe de dónde salen los
 * datos: recibe los hábitos y la lista de logros ya evaluada (null = cargando).
 */
@Composable
fun PantallaLogros(
    estados: List<EstadoLogro>?,
    habitos: List<Habito>,
    ahora: LocalDateTime,
    onHoy: () -> Unit,
    onCrear: () -> Unit,
) {
    Scaffold(
        bottomBar = { BarraInferior(Pestana.LOGROS, onElegir = { if (it == Pestana.HOY) onHoy() }, onCrear = onCrear) },
    ) { padding ->
        if (estados == null) {
            CargandoConRetraso(Modifier.padding(padding))
            return@Scaffold
        }
        // Primero los conseguidos; luego los pendientes, del más cercano al más lejano.
        val ordenados = remember(estados) {
            estados.sortedWith(compareBy<EstadoLogro> { !it.conseguido }.thenByDescending { it.progreso })
        }
        val todaLaFila: (androidx.compose.foundation.lazy.grid.LazyGridItemSpanScope.() -> GridItemSpan) = { GridItemSpan(maxLineSpan) }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 100.dp),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = padding.calculateTopPadding() + 12.dp,
                bottom = padding.calculateBottomPadding() + 16.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            item(key = "titulo", span = todaLaFila) {
                Text(stringResource(R.string.logros_titulo), style = MaterialTheme.typography.headlineLarge, modifier = Modifier.padding(start = 4.dp).semantics { heading() })
            }
            item(key = "racha", span = todaLaFila) { TarjetaRacha(habitos, ahora) }
            item(key = "insignias", span = todaLaFila) {
                Row(Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.insignias), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f).semantics { heading() })
                    Text(
                        stringResource(R.string.cuenta_de_meta, estados.count { it.conseguido }, estados.size),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(ordenados, key = { it.logro.id }) { Insignia(it, estados.indexOf(it), Modifier.animateItem()) }
        }
    }
}

/** La racha global en grande, los últimos 7 días y el pingüino: abraza la llama, celebra, se preocupa… */
@Composable
private fun TarjetaRacha(habitos: List<Habito>, ahora: LocalDateTime) {
    val hoy = ahora.toLocalDate()
    val racha = remember(habitos, hoy) { Tablero.racha(habitos, hoy, null) }
    val completo = habitos.isNotEmpty() && habitos.all { it.cumplido(hoy) }
    val animo = if (completo) Animo.CELEBRA else Mascota.deRacha(habitos, hoy, ahora.toLocalTime())
    val esquema = MaterialTheme.colorScheme
    val claro = esquema.background.luminance() > 0.5f
    val degradado = Brush.linearGradient(if (claro) listOf(Color(0xFFDDF6F4), Color(0xFFD3ECFF)) else listOf(Color(0xFF15433F), Color(0xFF173C59)))
    TarjetaVolumen(Modifier.fillMaxWidth(), forma = MaterialTheme.shapes.extraLarge) {
        Box(Modifier.background(degradado)) {
            if (completo) Confeti(Modifier.matchParentSize())
            Pinguino(animo, Modifier.align(Alignment.TopEnd).offset(x = 14.dp, y = (-10).dp).size(194.dp))
            Column(Modifier.fillMaxWidth().padding(20.dp)) {
                // El texto deja libre el lado del pingüino.
                Column(Modifier.padding(end = 150.dp)) {
                    Text("${racha.actual}", fontSize = 72.sp, lineHeight = 66.sp, fontWeight = FontWeight.Black, style = MaterialTheme.typography.displayLarge, color = esquema.tertiary, maxLines = 1)
                    Text(stringResource(R.string.widget_dias_seguidos), style = MaterialTheme.typography.titleLarge, color = esquema.tertiary)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        when {
                            animo == Animo.SE_PREOCUPA -> stringResource(R.string.mascota_a_tiempo)
                            racha.actual > 0 && racha.actual == racha.record -> stringResource(R.string.record_ahora)
                            else -> stringResource(R.string.record_vas, pluralStringResource(R.plurals.dias, racha.record, racha.record))
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Spacer(Modifier.height(20.dp))
                SemanaDeRacha(racha, hoy)
            }
        }
    }
}

@Composable
private fun SemanaDeRacha(racha: Racha, hoy: LocalDate) {
    val idioma = idiomaActual()
    val esquema = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        racha.semana.forEachIndexed { i, hecho ->
            val dia = hoy.minusDays(6L - i).dayOfWeek
            val descripcion = stringResource(if (hecho) R.string.dia_cumplido else R.string.dia_no_cumplido, dia.getDisplayName(TextStyle.FULL, idioma))
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.clearAndSetSemantics { contentDescription = descripcion },
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(36.dp).drawBehind {
                        val r = size.minDimension / 2 - 2.dp.toPx()
                        if (hecho) {
                            drawCircle(Color(0xFF0B7A6F), r, center + Offset(0f, 2.dp.toPx()))
                            drawCircle(Brush.verticalGradient(listOf(Aguamarina, Color(0xFF14998C))), r)
                        } else {
                            drawCircle(esquema.surfaceContainerLow, r)
                            // Hoy, si aún falta: borde de puntos ("te espera").
                            val trazo = if (i == 6) PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx())) else null
                            drawCircle(if (i == 6) Aguamarina else esquema.outlineVariant, r, style = Stroke(2.dp.toPx(), pathEffect = trazo))
                        }
                    },
                ) {
                    if (hecho) Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.height(4.dp))
                Text(dia.getDisplayName(TextStyle.NARROW, idioma).uppercase(idioma), style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

/** Papelitos de colores, siempre en el mismo sitio (semilla fija) y solo en la parte de arriba. */
@Composable
private fun Confeti(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val azar = Random(7)
        repeat(26) {
            val x = size.width * (0.47f + 0.51f * azar.nextFloat())
            val y = size.height * 0.55f * azar.nextFloat()
            rotate(azar.nextFloat() * 180f, Offset(x, y)) {
                drawRoundRect(PaletaHabitos[it % PaletaHabitos.size], Offset(x, y), Size(5.dp.toPx(), 11.dp.toPx()), CornerRadius(2.dp.toPx()))
            }
        }
    }
}

/** Una insignia: conseguida, en su forma de color; pendiente, apagada y con un anillo de avance. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun Insignia(estado: EstadoLogro, indice: Int, modifier: Modifier = Modifier) {
    val idioma = idiomaActual().language
    val logro = estado.logro
    val nombre = logro.nombreEn(idioma)
    val descripcion = logro.descripcionEn(idioma)
    val conseguido = estado.conseguido
    val esquema = MaterialTheme.colorScheme
    val textoEstado = if (conseguido) {
        stringResource(R.string.logro_conseguido)
    } else {
        stringResource(R.string.logro_progreso, estado.valor.coerceAtMost(logro.objetivo), logro.objetivo)
    }
    val avance by animateFloatAsState(estado.progreso, label = "avance")
    // TalkBack lee la insignia entera de una vez: "Una semana entera. Mantén... 3 / 7".
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.clearAndSetSemantics { contentDescription = "$nombre. $descripcion. $textoEstado" },
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(84.dp)) {
            if (conseguido) {
                val formas = listOf(
                    MaterialShapes.Cookie9Sided, MaterialShapes.Clover8Leaf, MaterialShapes.Cookie4Sided,
                    MaterialShapes.Cookie12Sided, MaterialShapes.Cookie7Sided, MaterialShapes.Sunny,
                )
                // 6, 7, 1, 2… empieza por los pasteles más alegres.
                Box(Modifier.fillMaxSize().background(tonosHabito(indice * 3 + 6).fondo, formas[indice % formas.size].toShape()))
            } else {
                Box(
                    Modifier.fillMaxSize().padding(3.dp).drawBehind {
                        val g = 5.dp.toPx()
                        drawCircle(esquema.surfaceContainerLow)
                        drawCircle(esquema.surfaceVariant, size.minDimension / 2 - g / 2, style = Stroke(g))
                        drawArc(
                            Aguamarina, -90f, 360f * avance, false, Offset(g / 2, g / 2), Size(size.width - g, size.height - g),
                            style = Stroke(g, cap = StrokeCap.Round),
                        )
                    },
                )
            }
            val apagado = Modifier.alpha(if (conseguido) 1f else 0.4f)
            val dibujo = dibujoPropio(logro.id)
            if (dibujo != null) {
                Image(painterResource(dibujo), contentDescription = null, modifier = apagado.size(44.dp))
            } else {
                Text(logro.emoji, fontSize = 34.sp, modifier = apagado)
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(nombre, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center)
        Text(
            if (conseguido) descripcion else textoEstado,
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
            color = esquema.onSurfaceVariant,
        )
    }
}

/** Insignias con dibujo propio en vez de emoji (null = usa el emoji del catálogo). */
@DrawableRes
private fun dibujoPropio(id: String): Int? = if (id == "racha_7") R.drawable.insignia_semana else null
