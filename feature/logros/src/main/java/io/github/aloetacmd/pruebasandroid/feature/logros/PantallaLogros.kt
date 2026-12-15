package io.github.aloetacmd.pruebasandroid.feature.logros

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.pluralStringResource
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
import io.github.aloetacmd.pruebasandroid.core.model.Tablero
import io.github.aloetacmd.pruebasandroid.core.ui.Aguamarina
import io.github.aloetacmd.pruebasandroid.core.ui.BarraInferior
import io.github.aloetacmd.pruebasandroid.core.ui.CargandoConRetraso
import io.github.aloetacmd.pruebasandroid.core.ui.Dibujo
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
            if (habitos.isNotEmpty()) item(key = "semana", span = todaLaFila) { PerfilSemana(habitos, ahora.toLocalDate()) }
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
                    Text("${racha.actual}", fontSize = 72.sp, lineHeight = 66.sp, style = MaterialTheme.typography.displayLarge, color = esquema.tertiary, maxLines = 1)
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
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

/**
 * El perfil de la semana: cada día es una cima, tan alta como la parte de tus hábitos que hiciste.
 * Los días completos llevan nieve y la de hoy va en un azul más fuerte.
 */
@Composable
private fun PerfilSemana(habitos: List<Habito>, hoy: LocalDate) {
    val perfil = remember(habitos, hoy) { Tablero.perfilSemana(habitos, hoy) }
    val idioma = idiomaActual()
    val esquema = MaterialTheme.colorScheme
    // Las montañas crecen al entrar.
    var listo by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { listo = true }
    val crece by animateFloatAsState(if (listo) 1f else 0f, spring(0.6f, Spring.StiffnessVeryLow), label = "montañas")
    Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Text(stringResource(R.string.perfil_semana), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 4.dp).semantics { heading() })
        Spacer(Modifier.height(12.dp))
        Canvas(Modifier.fillMaxWidth().height(112.dp)) {
            val paso = size.width / 7
            val maximo = size.height - 14.dp.toPx()
            // De atrás hacia delante: primero las altas, para que las bajas no queden tapadas.
            for (i in perfil.indices.sortedByDescending { perfil[it] }) {
                val cima = Offset(paso * (i + 0.5f), size.height - (8.dp.toPx() + (maximo - 8.dp.toPx()) * perfil[i]) * crece)
                val medio = paso * 0.86f
                fun ladera(bajada: Float) = Offset(medio * bajada / (size.height - cima.y).coerceAtLeast(1f), cima.y + bajada)
                val color = if (i == 6) esquema.primary else lerp(esquema.primary, esquema.background, 0.45f)
                val punta = 5.dp.toPx().coerceAtMost((size.height - cima.y) / 2)
                fun monte(hasta: Float) = Path().apply {
                    val a = ladera(punta)
                    val b = ladera(hasta)
                    moveTo(cima.x - b.x, b.y)
                    lineTo(cima.x - a.x, a.y)
                    quadraticTo(cima.x, cima.y, cima.x + a.x, a.y)
                    lineTo(cima.x + b.x, b.y)
                    close()
                }
                drawPath(monte(size.height - cima.y), color)
                // Un borde del color del fondo separa unas montañas de otras.
                drawPath(monte(size.height - cima.y), esquema.background, style = Stroke(2.dp.toPx(), join = StrokeJoin.Round))
                if (perfil[i] >= 1f) drawPath(monte(24.dp.toPx().coerceAtMost(size.height - cima.y)), if (esquema.background.luminance() > 0.5f) Color(0xFFD7EEFF) else Color(0xFFE6F1FA))
            }
        }
        Row(Modifier.fillMaxWidth()) {
            perfil.forEachIndexed { i, _ ->
                val fecha = hoy.minusDays(6L - i)
                val hechos = habitos.count { it.cumplido(fecha) }
                val descripcion = stringResource(R.string.dia_cuenta, fecha.dayOfWeek.getDisplayName(TextStyle.FULL, idioma), hechos, habitos.size)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f).padding(top = 6.dp).clearAndSetSemantics { contentDescription = descripcion },
                ) {
                    val color = if (i == 6) esquema.primary else esquema.onSurfaceVariant
                    Text("$hechos", style = MaterialTheme.typography.titleMedium, color = color)
                    Text(fecha.dayOfWeek.getDisplayName(TextStyle.NARROW, idioma).uppercase(idioma), style = MaterialTheme.typography.labelMedium, color = color)
                }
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
            val apagado = Modifier.alpha(if (conseguido) 1f else 0.35f)
            Dibujo(logro.emoji, 52.dp, apagado)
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
