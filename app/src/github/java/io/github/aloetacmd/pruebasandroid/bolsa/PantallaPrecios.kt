package io.github.aloetacmd.pruebasandroid.bolsa

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import io.github.aloetacmd.pruebasandroid.R
import io.github.aloetacmd.pruebasandroid.core.model.Cripto
import io.github.aloetacmd.pruebasandroid.core.model.ListaVigilancia.Alta
import io.github.aloetacmd.pruebasandroid.core.model.ProblemaBolsa
import io.github.aloetacmd.pruebasandroid.core.model.Vigilado
import io.github.aloetacmd.pruebasandroid.core.model.textoCambio
import io.github.aloetacmd.pruebasandroid.core.model.textoPrecio
import io.github.aloetacmd.pruebasandroid.core.ui.R as RUi
import io.github.aloetacmd.pruebasandroid.core.ui.TarjetaVolumen
import io.github.aloetacmd.pruebasandroid.core.ui.TemaHabitos
import io.github.aloetacmd.pruebasandroid.core.ui.notificacionesPermitidas
import java.math.BigDecimal
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** La lista de vigilancia: precios, alta de monedas y alertas. Abierta, pregunta cada 15 segundos. */
class PantallaPrecios : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { TemaHabitos { Contenido(onVolver = ::finish) } }
    }
}

private val SUGERENCIAS = listOf("BTC", "ETH", "SOL", "XRP", "DOGE", "ADA")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Contenido(onVolver: () -> Unit) {
    val context = LocalContext.current
    val precios = remember { Precios.de(context) }
    val lista by precios.repo.lista.collectAsStateWithLifecycle(null)
    val corrutinas = rememberCoroutineScope()
    var problema by remember { mutableStateOf<ProblemaBolsa?>(null) }
    var mensaje by remember { mutableStateOf<Int?>(null) }
    var buscando by remember { mutableStateOf(false) }
    var texto by rememberSaveable { mutableStateOf("") }
    var editando by rememberSaveable { mutableStateOf<String?>(null) }

    val ciclo = LocalLifecycleOwner.current
    LaunchedEffect(Unit) {
        ciclo.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            try {
                while (true) {
                    problema = precios.revisar(forzar = true)
                    delay(15.seconds)
                }
            } finally {
                withContext(NonCancellable) { precios.alDia() }
            }
        }
    }

    fun anadir(que: String) {
        if (buscando || que.isBlank()) return
        buscando = true
        mensaje = null
        corrutinas.launch {
            val alta = precios.repo.anadir(que)
            buscando = false
            if (alta == Alta.HECHO) { texto = ""; precios.alDia() }
            mensaje = when (alta) {
                Alta.HECHO -> null
                Alta.YA_ESTABA -> R.string.precios_ya_estaba
                Alta.LLENA -> R.string.precios_llena
                Alta.NO_VALIDO, Alta.NO_EXISTE -> R.string.precios_no_existe
                Alta.SIN_RESPUESTA -> R.string.precios_sin_conexion
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.precios_titulo)) },
                navigationIcon = { IconButton(onClick = onVolver) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(RUi.string.volver)) } },
            )
        },
    ) { margen ->
        val valores = lista?.valores ?: return@Scaffold
        LazyColumn(
            Modifier.fillMaxSize().padding(margen),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = texto,
                        onValueChange = { texto = it.take(14); mensaje = null },
                        label = { Text(stringResource(R.string.precios_moneda)) },
                        singleLine = true,
                        isError = mensaje != null,
                        supportingText = mensaje?.let { m -> { Text(stringResource(m)) } },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, autoCorrectEnabled = false, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { anadir(texto) }),
                        modifier = Modifier.weight(1f).testTag("moneda"),
                    )
                    Button(onClick = { anadir(texto) }, enabled = texto.isNotBlank() && !buscando) { Text(stringResource(R.string.precios_anadir)) }
                }
                val faltan = SUGERENCIAS.filter { s -> valores.none { Cripto.nombre(it.simbolo) == s } }
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    faltan.forEach { SuggestionChip(onClick = { anadir(it) }, label = { Text(it) }, enabled = !buscando) }
                }
            }
            if (problema != null && valores.isNotEmpty()) {
                item { Text(stringResource(R.string.precios_sin_conexion), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
            }
            if (valores.isEmpty()) item { Text(stringResource(R.string.precios_vacia_larga), style = MaterialTheme.typography.bodyLarge) }
            items(valores, key = { it.simbolo }) { v -> Tarjeta(v) { editando = v.simbolo } }
            item { Text(stringResource(R.string.precios_nota), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        valores.find { it.simbolo == editando }?.let { v ->
            DialogoAlertas(
                v,
                onCerrar = { editando = null },
                onQuitar = { editando = null; corrutinas.launch { precios.repo.quitar(v.simbolo); precios.alDia() } },
                onGuardar = { o, p -> editando = null; corrutinas.launch { precios.repo.alertas(v.simbolo, o, p); precios.alDia() } },
            )
        }
    }
}

@Composable
private fun Tarjeta(v: Vigilado, onClick: () -> Unit) {
    val c = v.ultima
    TarjetaVolumen(Modifier.fillMaxWidth().testTag("valor_${v.simbolo}"), onClick = onClick) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f)) {
                    Text(Cripto.nombre(v.simbolo), Modifier.alignByBaseline(), style = MaterialTheme.typography.titleLarge)
                    Text(" · " + Cripto.contra(v.simbolo), Modifier.alignByBaseline(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(c?.let { textoPrecio(v.simbolo, it.precio) } ?: "—", style = MaterialTheme.typography.titleLarge)
                    if (c != null) Text(textoCambio(c.cambio), style = MaterialTheme.typography.titleSmall, color = colorCambio(c.cambio >= 0))
                }
            }
            val alertas = listOfNotNull(
                v.objetivo?.let { stringResource(R.string.precios_al_llegar, textoPrecio(v.simbolo, it.nivel)) },
                v.porcentaje?.let { stringResource(R.string.precios_al_mover, numero(it)) },
            )
            Text(
                if (alertas.isEmpty()) stringResource(R.string.precios_sin_alertas) else alertas.joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DialogoAlertas(v: Vigilado, onCerrar: () -> Unit, onQuitar: () -> Unit, onGuardar: (Double?, Double?) -> Unit) {
    val context = LocalContext.current
    var objetivo by rememberSaveable { mutableStateOf(v.objetivo?.nivel?.let(::numero).orEmpty()) }
    var porcentaje by rememberSaveable { mutableStateOf(v.porcentaje?.let(::numero).orEmpty()) }
    val o = objetivo.aNumero()
    val p = porcentaje.aNumero()
    // Conteste lo que conteste se guarda: sin permiso, las alertas se apuntan pero no se ven.
    val permiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { onGuardar(o, p) }
    val valido = (objetivo.isBlank() || o != null) && (porcentaje.isBlank() || p != null)
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text(stringResource(R.string.precios_alertas_de, v.simbolo.replace('-', '/'))) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                v.ultima?.let { Text(stringResource(R.string.precios_ahora, textoPrecio(v.simbolo, it.precio)), style = MaterialTheme.typography.bodyLarge) }
                CampoNumero(objetivo, { objetivo = it }, R.string.precios_objetivo, R.string.precios_objetivo_ayuda, Cripto.contra(v.simbolo), "objetivo", objetivo.isNotBlank() && o == null)
                CampoNumero(porcentaje, { porcentaje = it }, R.string.precios_porcentaje, R.string.precios_porcentaje_ayuda, "%", "porcentaje", porcentaje.isNotBlank() && p == null)
                TextButton(onClick = onQuitar) { Text(stringResource(R.string.precios_quitar), color = MaterialTheme.colorScheme.error) }
            }
        },
        dismissButton = { TextButton(onClick = onCerrar) { Text(stringResource(RUi.string.cancelar)) } },
        confirmButton = {
            TextButton(
                enabled = valido,
                onClick = {
                    val pedir = (o != null || p != null) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificacionesPermitidas(context)
                    if (pedir) permiso.launch(Manifest.permission.POST_NOTIFICATIONS) else onGuardar(o, p)
                },
            ) { Text(stringResource(RUi.string.guardar)) }
        },
    )
}

@Composable
private fun CampoNumero(valor: String, onCambio: (String) -> Unit, titulo: Int, ayuda: Int, signo: String, marca: String, error: Boolean) {
    OutlinedTextField(
        value = valor,
        onValueChange = { t -> onCambio(t.replace(',', '.').filter { it.isDigit() || it == '.' }.take(16)) },
        label = { Text(stringResource(titulo)) },
        supportingText = { Text(stringResource(ayuda)) },
        suffix = { Text(signo) },
        singleLine = true,
        isError = error,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth().testTag(marca),
    )
}

private fun String.aNumero(): Double? = toDoubleOrNull()?.takeIf { it.isFinite() && it > 0 }

/** 1500.0 → "1500"; 0.00000319 → "0.00000319" (y no "3.19E-6"). */
private fun numero(d: Double): String = BigDecimal.valueOf(d).stripTrailingZeros().toPlainString()

@Composable
private fun colorCambio(sube: Boolean): Color {
    val claro = MaterialTheme.colorScheme.background.luminance() > 0.5f
    return if (sube) { if (claro) Color(0xFF0B7A4B) else Color(0xFF5FD9A0) } else if (claro) Color(0xFFC0332B) else Color(0xFFFF9E94)
}
