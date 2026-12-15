package io.github.aloetacmd.pruebasandroid.btc

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.text.format.DateFormat
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import io.github.aloetacmd.pruebasandroid.R
import io.github.aloetacmd.pruebasandroid.core.model.ParBtc
import io.github.aloetacmd.pruebasandroid.core.model.PrecioBtc
import io.github.aloetacmd.pruebasandroid.core.ui.R as RUi
import io.github.aloetacmd.pruebasandroid.core.ui.TarjetaVolumen
import io.github.aloetacmd.pruebasandroid.core.ui.TemaHabitos
import io.github.aloetacmd.pruebasandroid.core.ui.notificacionesPermitidas
import java.util.Date
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/**
 * El gráfico de 24 horas y los ajustes. También es lo que se abre al añadir el widget (por eso el botón
 * «Añadir widget»): así se elige el modo en vivo con la app delante, que es cuando Android deja arrancarlo.
 */
class PantallaBtc : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val idWidget = if (intent.action == AppWidgetManager.ACTION_APPWIDGET_CONFIGURE) {
            intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        } else {
            AppWidgetManager.INVALID_APPWIDGET_ID
        }
        val anadiendo = idWidget != AppWidgetManager.INVALID_APPWIDGET_ID
        val resultado = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, idWidget)
        if (anadiendo) setResult(RESULT_CANCELED, resultado)
        setContent {
            TemaHabitos {
                Contenido(
                    onVolver = ::finish,
                    onAnadir = if (!anadiendo) null else { enVivo ->
                        if (enVivo) ServicioBtc.encender(this)
                        setResult(RESULT_OK, resultado)
                        finish()
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Contenido(onVolver: () -> Unit, onAnadir: ((enVivo: Boolean) -> Unit)?) {
    val context = LocalContext.current
    val motor = remember { MotorBtc.de(context) }
    val estado by motor.estado.collectAsStateWithLifecycle()
    val corrutinas = rememberCoroutineScope()
    val activo by ServicioBtc.activo.collectAsStateWithLifecycle()
    var quiere by rememberSaveable { mutableStateOf(true) } // al añadir el widget, encendido salvo que se quite
    var alResponder by remember { mutableStateOf({}) }
    val permiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { alResponder() }
    // Conteste lo que conteste se sigue: sin permiso todo funciona, solo que no se ven las notificaciones.
    fun conPermiso(hacer: () -> Unit) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || notificacionesPermitidas(context)) return hacer()
        alResponder = hacer
        permiso.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    // Con esta pantalla abierta el precio siempre va en vivo; si el servicio ya escucha, no se abre otra conexión.
    val ciclo = LocalLifecycleOwner.current
    LaunchedEffect(activo) {
        motor.cargar()
        if (activo) return@LaunchedEffect
        ciclo.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            try {
                motor.escuchar()
            } finally {
                kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) { if (!ServicioBtc.activo.value) motor.parar(Conexion.APAGADO) }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.btc_titulo)) },
                navigationIcon = {
                    IconButton(onClick = onVolver) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(RUi.string.volver)) }
                },
            )
        },
        bottomBar = {
            if (onAnadir != null) {
                Button(
                    onClick = { if (quiere) conPermiso { onAnadir(true) } else onAnadir(false) },
                    modifier = Modifier.fillMaxWidth().padding(24.dp).height(56.dp).testTag("anadir"),
                ) { Text(stringResource(R.string.btc_anadir)) }
            }
        },
    ) { margen ->
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(margen).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        ) {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                ParBtc.entries.forEachIndexed { i, par ->
                    SegmentedButton(
                        selected = estado.par == par,
                        onClick = { corrutinas.launch { motor.elegirPar(par) } },
                        shape = SegmentedButtonDefaults.itemShape(i, ParBtc.entries.size),
                        modifier = Modifier.testTag("par_${par.name}"),
                    ) { Text(par.nombre) }
                }
            }
            Precio(estado)
            TarjetaVolumen(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(stringResource(R.string.btc_vivo_titulo), style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.btc_vivo_texto), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = if (onAnadir != null && !activo) quiere else activo,
                        onCheckedChange = { si ->
                            when {
                                onAnadir != null && !activo -> quiere = si
                                si -> conPermiso { ServicioBtc.encender(context) }
                                else -> { quiere = false; ServicioBtc.detener(context) }
                            }
                        },
                        modifier = Modifier.testTag("en_vivo"),
                    )
                }
            }
            if (onAnadir == null) key(estado.par) { Alerta(motor, estado.par, estado.precio, ::conPermiso) }
            Text(stringResource(R.string.btc_fuentes), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun Precio(e: EstadoBtc) {
    val context = LocalContext.current
    val serie = e.serie
    var tocado by remember { mutableStateOf<Int?>(null) }
    val elegido = tocado?.coerceAtMost(serie.lastIndex)?.takeIf { it in serie.indices }
    val claro = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val sube = e.precio?.sube != false
    val color = if (sube) { if (claro) Color(0xFF0B7A4B) else Color(0xFF5FD9A0) } else if (claro) Color(0xFFC0332B) else Color(0xFFFF9E94)
    Column {
        Text(e.par.etiqueta, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            if (elegido != null) e.par.precio(serie[elegido]) else e.textoPrecio ?: "—",
            style = MaterialTheme.typography.displayMedium,
            maxLines = 1,
        )
        val hora = DateFormat.getTimeFormat(context)
        Text(
            when {
                // Cada punto son 15 minutos; el último es ahora.
                elegido != null -> hora.format(Date(System.currentTimeMillis() - (serie.lastIndex - elegido) * 15 * 60_000L))
                e.precio != null -> stringResource(R.string.btc_cambio_24h, e.precio.textoCambio)
                else -> ""
            },
            style = MaterialTheme.typography.titleMedium,
            color = if (elegido != null) MaterialTheme.colorScheme.onSurfaceVariant else color,
        )
        Text(
            if (e.conexion == Conexion.EN_VIVO || e.precio == null) stringResource(textoConexion(e.conexion))
            else stringResource(R.string.btc_actualizado, stringResource(textoConexion(e.conexion)), hora.format(Date(e.precio.hora))),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(16.dp))
        if (serie.size > 1) {
            val min = serie.min()
            val max = serie.max()
            val descripcion = stringResource(R.string.btc_grafica_leida, e.par.precio(min), e.par.precio(max))
            val guia = MaterialTheme.colorScheme.outline
            Canvas(
                Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .semantics { contentDescription = descripcion }
                    .pointerInput(serie.size) {
                        fun indice(x: Float) = (x / size.width * (serie.size - 1)).roundToInt().coerceIn(0, serie.size - 1)
                        detectTapGestures(onPress = { tocado = indice(it.x); tryAwaitRelease(); tocado = null })
                    }
                    .pointerInput(serie.size) {
                        fun indice(x: Float) = (x / size.width * (serie.size - 1)).roundToInt().coerceIn(0, serie.size - 1)
                        detectHorizontalDragGestures(onDragEnd = { tocado = null }, onDragCancel = { tocado = null }) { cambio, _ -> tocado = indice(cambio.position.x) }
                    },
            ) {
                val rango = (max - min).coerceAtLeast(1e-9)
                fun punto(i: Int) = Offset(size.width * i / (serie.size - 1), size.height * (0.04f + 0.92f * (1 - ((serie[i] - min) / rango).toFloat())))
                val linea = Path().apply { serie.indices.forEach { i -> punto(i).let { if (i == 0) moveTo(it.x, it.y) else lineTo(it.x, it.y) } } }
                val relleno = Path().apply { addPath(linea); lineTo(size.width, size.height); lineTo(0f, size.height); close() }
                drawPath(relleno, Brush.verticalGradient(listOf(color.copy(alpha = 0.28f), color.copy(alpha = 0f))))
                drawPath(linea, color, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                val marca = punto(elegido ?: serie.lastIndex)
                if (elegido != null) drawLine(guia, Offset(marca.x, 0f), Offset(marca.x, size.height), 1.dp.toPx())
                drawCircle(color, 5.dp.toPx(), marca)
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                val estilo = MaterialTheme.typography.bodyMedium
                Text(stringResource(R.string.btc_min, e.par.precio(min)), style = estilo, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(stringResource(R.string.btc_max, e.par.precio(max)), style = estilo, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** «Avísame si cruza $X»: avisa una vez y se borra sola. */
@Composable
private fun Alerta(motor: MotorBtc, par: ParBtc, precio: PrecioBtc?, conPermiso: (() -> Unit) -> Unit) {
    val alertas by motor.alertas.collectAsStateWithLifecycle()
    val corrutinas = rememberCoroutineScope()
    var texto by rememberSaveable { mutableStateOf("") }
    TarjetaVolumen(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(stringResource(R.string.btc_alerta_de, par.nombre), style = MaterialTheme.typography.titleMedium)
            val puesto = alertas[par]
            if (puesto != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.btc_alerta_puesta, par.precio(puesto)), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    TextButton(onClick = { corrutinas.launch { motor.fijarAlerta(par, null) } }) { Text(stringResource(R.string.btc_quitar)) }
                }
            } else {
                Text(stringResource(R.string.btc_alerta_texto), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = texto,
                        onValueChange = { t -> texto = t.filter(Char::isDigit).take(8) },
                        suffix = { Text(par.moneda) },
                        label = { Text(stringResource(R.string.btc_nivel)) },
                        placeholder = { precio?.let { Text("${(it.valor / 1000).roundToInt() * 1000}") } },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f).testTag("nivel"),
                    )
                    Button(
                        enabled = (texto.toDoubleOrNull() ?: 0.0) > 0,
                        onClick = {
                            val elegido = texto.toDouble()
                            conPermiso { corrutinas.launch { motor.fijarAlerta(par, elegido); texto = "" } }
                        },
                    ) { Text(stringResource(R.string.btc_avisar)) }
                }
            }
            alertas.filterKeys { it != par }.forEach { (otro, n) ->
                Text(
                    stringResource(R.string.btc_alerta_otro, otro.nombre, otro.precio(n)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
