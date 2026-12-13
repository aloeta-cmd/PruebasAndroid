package io.github.aloetacmd.pruebasandroid.ui

import android.content.Context
import android.net.Uri
import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.aloetacmd.pruebasandroid.BuildConfig
import io.github.aloetacmd.pruebasandroid.R
import io.github.aloetacmd.pruebasandroid.datos.Copias
import io.github.aloetacmd.pruebasandroid.datos.Habito
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** Hábitos que se ofrecen con un toque cuando la lista está vacía (el nombre sale del idioma actual). */
private class Sugerencia(val nombre: Int, val emoji: String, val color: Int, val meta: Int = 1)

private val Sugerencias = listOf(
    Sugerencia(R.string.sug_agua, "💧", color = 1, meta = 8),
    Sugerencia(R.string.sug_leer, "📚", color = 2),
    Sugerencia(R.string.sug_ejercicio, "🏃", color = 5),
    Sugerencia(R.string.sug_meditar, "🧘", color = 0),
    Sugerencia(R.string.sug_caminar, "🚶", color = 7),
)

/** Raíz de la app: decide si se ve la lista o el detalle de un hábito, y muestra los diálogos. */
@Composable
fun PantallaHabitos(vm: HabitosViewModel = viewModel()) {
    val habitos by vm.habitos.collectAsStateWithLifecycle()

    // "Hoy" se recalcula al volver a la app (por si pasó la medianoche).
    var hoy by remember { mutableStateOf(LocalDate.now()) }
    LifecycleResumeEffect(Unit) {
        hoy = LocalDate.now()
        onPauseOrDispose { }
    }

    var detalleId by rememberSaveable { mutableStateOf<Long?>(null) }
    var creando by rememberSaveable { mutableStateOf(false) }
    var editandoId by rememberSaveable { mutableStateOf<Long?>(null) }
    var acercaDe by rememberSaveable { mutableStateOf(false) }

    // --- Copia de seguridad con el Storage Access Framework (SAF) ---
    // El sistema muestra su selector de archivos y nos da permiso SOLO para el archivo elegido:
    // no hace falta ningún permiso de almacenamiento en el manifiesto.
    val context = LocalContext.current
    val avisos = remember { SnackbarHostState() }
    val corrutinas = rememberCoroutineScope()
    var aImportar by remember { mutableStateOf<List<Habito>?>(null) }
    // LocalResources (y no context.getString) para que el texto siga el idioma si cambia con la app abierta.
    val recursos = LocalResources.current
    fun avisar(texto: Int) = corrutinas.launch { avisos.showSnackbar(recursos.getString(texto)) }

    val exportar = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        val datos = habitos ?: return@rememberLauncherForActivityResult
        if (uri == null) return@rememberLauncherForActivityResult // el usuario canceló
        corrutinas.launch {
            val ok = escribir(context, uri, Copias.exportar(datos, LocalDateTime.now()))
            avisar(if (ok) R.string.copia_guardada else R.string.copia_error_guardar)
        }
    }
    val importar = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        corrutinas.launch {
            when (val r = Copias.importar(leer(context, uri).orEmpty())) {
                is Copias.Resultado.Ok -> aImportar = r.habitos // se confirma en un diálogo
                is Copias.Resultado.Fallo -> avisar(
                    if (r.error == Copias.Error.VERSION_NUEVA) R.string.copia_version_nueva else R.string.copia_invalida,
                )
            }
        }
    }

    val lista = habitos
    val detalle = lista?.find { it.id == detalleId }
    // El gesto/botón "atrás" vuelve del detalle a la lista.
    BackHandler(enabled = detalle != null) { detalleId = null }

    AnimatedContent(
        targetState = detalle?.id,
        transitionSpec = {
            val haciaDetalle = targetState != null
            (slideInHorizontally { if (haciaDetalle) it / 4 else -it / 4 } + fadeIn()) togetherWith fadeOut()
        },
        label = "navegacion",
    ) { id ->
        val habito = lista?.find { it.id == id }
        if (habito == null || lista == null) {
            PantallaLista(
                habitos = lista,
                hoy = hoy,
                onSumar = { h, delta -> vm.sumar(h.id, hoy, delta) },
                onAbrir = { detalleId = it.id },
                onCrear = { creando = true },
                onSugerencia = vm::crear,
                onAcercaDe = { acercaDe = true },
                onExportar = { exportar.launch(Copias.nombreArchivo(hoy)) },
                // Algunos gestores marcan los .json como text/plain u octet-stream: aceptamos esos también.
                onImportar = { importar.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) },
                avisos = avisos,
            )
        } else {
            val indice = lista.indexOf(habito)
            PantallaDetalle(
                habito = habito,
                hoy = hoy,
                puedeSubir = indice > 0,
                puedeBajar = indice < lista.lastIndex,
                onVolver = { detalleId = null },
                onEditar = { editandoId = habito.id },
                onSumar = { dia, delta -> vm.sumar(habito.id, dia, delta) },
                onMover = { vm.mover(habito.id, it) },
            )
        }
    }

    if (creando) {
        EditorHabito(
            inicial = null,
            // Cada hábito nuevo toma el siguiente color de la paleta, para distinguirlos.
            colorSugerido = (lista?.size ?: 0) % PaletaHabitos.size,
            onGuardar = { vm.crear(it); creando = false },
            onBorrar = null,
            onCerrar = { creando = false },
        )
    }
    val editando = lista?.find { it.id == editandoId }
    if (editando != null) {
        EditorHabito(
            inicial = editando,
            onGuardar = { vm.guardar(it); editandoId = null },
            onBorrar = { vm.borrar(editando.id); editandoId = null; detalleId = null },
            onCerrar = { editandoId = null },
        )
    }
    if (acercaDe) DialogoAcercaDe(onCerrar = { acercaDe = false })
    aImportar?.let { nuevos ->
        AlertDialog(
            onDismissRequest = { aImportar = null },
            title = { Text(stringResource(R.string.importar_titulo)) },
            text = { Text(stringResource(R.string.importar_texto, lista?.size ?: 0, nuevos.size)) },
            confirmButton = {
                TextButton(onClick = {
                    vm.reemplazarTodo(nuevos)
                    aImportar = null
                    detalleId = null
                    avisar(R.string.importar_ok)
                }) { Text(stringResource(R.string.importar_reemplazar)) }
            },
            dismissButton = { TextButton(onClick = { aImportar = null }) { Text(stringResource(R.string.cancelar)) } },
        )
    }
}

private suspend fun escribir(context: Context, uri: Uri, texto: String): Boolean = withContext(Dispatchers.IO) {
    runCatching {
        // "wt" = escribir truncando (si el archivo ya existía, se reemplaza entero).
        context.contentResolver.openOutputStream(uri, "wt")!!.bufferedWriter().use { it.write(texto) }
    }.isSuccess
}

private suspend fun leer(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
    runCatching {
        context.contentResolver.openInputStream(uri)!!.bufferedReader().use { it.readText() }
    }.getOrNull()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PantallaLista(
    habitos: List<Habito>?,
    hoy: LocalDate,
    onSumar: (Habito, Int) -> Unit,
    onAbrir: (Habito) -> Unit,
    onCrear: () -> Unit,
    onSugerencia: (Habito) -> Unit,
    onAcercaDe: () -> Unit,
    onExportar: () -> Unit,
    onImportar: () -> Unit,
    avisos: SnackbarHostState,
) {
    var menu by remember { mutableStateOf(false) }
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text(stringResource(R.string.mis_habitos)) },
                actions = {
                    IconButton(onClick = { menu = true }, modifier = Modifier.testTag("menu")) {
                        Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.mas_opciones))
                    }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.exportar)) },
                            onClick = { menu = false; onExportar() },
                            enabled = !habitos.isNullOrEmpty(),
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.importar)) },
                            onClick = { menu = false; onImportar() },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.acerca_de)) },
                            onClick = { menu = false; onAcercaDe() },
                        )
                    }
                },
                scrollBehavior = scroll,
            )
        },
        snackbarHost = { SnackbarHost(avisos) },
        floatingActionButton = {
            val nuevo = stringResource(R.string.nuevo_habito)
            ExtendedFloatingActionButton(
                onClick = onCrear,
                // Nombre explícito para lectores de pantalla (el emulador lo marcaba como botón sin nombre).
                modifier = Modifier.semantics { contentDescription = nuevo }.testTag("nuevo"),
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text(nuevo) },
            )
        },
    ) { padding ->
        when {
            habitos == null -> Unit // cargando (es casi instantáneo)
            habitos.isEmpty() -> EstadoVacio(onSugerencia = onSugerencia, modifier = Modifier.padding(padding))
            else -> LazyColumn(
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = padding.calculateTopPadding() + 8.dp,
                    bottom = padding.calculateBottomPadding() + 96.dp, // hueco para el botón flotante
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "resumen") { ResumenDelDia(habitos, hoy) }
                items(habitos, key = { it.id }) { habito ->
                    TarjetaHabito(
                        habito = habito,
                        hoy = hoy,
                        onSumar = { onSumar(habito, +1) },
                        onRestar = { onSumar(habito, -1) },
                        onAbrir = { onAbrir(habito) },
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        }
    }
}

/** Tarjeta superior: fecha y cuántos hábitos van cumplidos hoy. */
@Composable
private fun ResumenDelDia(habitos: List<Habito>, hoy: LocalDate) {
    val cumplidos = habitos.count { it.cumplido(hoy) }
    val idioma = idiomaActual()
    // "domingo, 13 de diciembre" / "Sunday, December 13": el orden correcto lo decide Android según el idioma.
    val fecha = hoy.format(DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(idioma, "EEEEdMMMM"), idioma))
        .replaceFirstChar { it.uppercase(idioma) }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp)) {
            Text(fecha, style = MaterialTheme.typography.labelLarge)
            Text(
                if (cumplidos == habitos.size) {
                    stringResource(R.string.todo_hecho_hoy)
                } else {
                    stringResource(R.string.resumen_cumplidos, cumplidos, habitos.size)
                },
                style = MaterialTheme.typography.headlineSmall,
            )
            Spacer(Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { cumplidos.toFloat() / habitos.size },
                modifier = Modifier.fillMaxWidth().height(8.dp),
                drawStopIndicator = {},
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EstadoVacio(onSugerencia: (Habito) -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("🌱", fontSize = 64.sp)
            Spacer(Modifier.height(16.dp))
            Text(stringResource(R.string.vacio_titulo), style = MaterialTheme.typography.headlineSmall)
            Text(
                stringResource(R.string.vacio_texto),
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 8.dp),
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            ) {
                for (s in Sugerencias) {
                    val nombre = stringResource(s.nombre)
                    SuggestionChip(
                        onClick = { onSugerencia(Habito(id = 0, nombre = nombre, emoji = s.emoji, color = s.color, meta = s.meta)) },
                        label = { Text("${s.emoji} $nombre") },
                    )
                }
            }
        }
    }
}

@Composable
private fun DialogoAcercaDe(onCerrar: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text(stringResource(R.string.app_name)) },
        text = {
            Text(stringResource(R.string.acerca_texto, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE, BuildConfig.GIT_SHA))
        },
        confirmButton = { TextButton(onClick = onCerrar) { Text(stringResource(R.string.cerrar)) } },
    )
}
