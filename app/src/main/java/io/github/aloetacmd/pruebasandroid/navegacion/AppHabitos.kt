package io.github.aloetacmd.pruebasandroid.navegacion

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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.aloetacmd.pruebasandroid.AjustesDelSabor
import io.github.aloetacmd.pruebasandroid.BuildConfig
import io.github.aloetacmd.pruebasandroid.actualizador.AjustesActualizacion
import io.github.aloetacmd.pruebasandroid.actualizador.DialogosActualizacion
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import io.github.aloetacmd.pruebasandroid.contenedor
import io.github.aloetacmd.pruebasandroid.core.model.Copias
import io.github.aloetacmd.pruebasandroid.core.model.Habito
import io.github.aloetacmd.pruebasandroid.core.ui.R
import io.github.aloetacmd.pruebasandroid.feature.estadisticas.PantallaDetalle
import io.github.aloetacmd.pruebasandroid.feature.bienvenida.PantallaBienvenida
import io.github.aloetacmd.pruebasandroid.feature.logros.PantallaLogros
import io.github.aloetacmd.pruebasandroid.feature.logros.cargarLogros
import io.github.aloetacmd.pruebasandroid.core.model.Logro
import io.github.aloetacmd.pruebasandroid.core.model.Logros
import io.github.aloetacmd.pruebasandroid.core.ui.ConEscenaCompartida
import io.github.aloetacmd.pruebasandroid.core.ui.EscenaCompartida
import io.github.aloetacmd.pruebasandroid.core.ui.Vibraciones
import io.github.aloetacmd.pruebasandroid.core.ui.vibracion
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.fadeOut
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.produceState
import io.github.aloetacmd.pruebasandroid.feature.habitos.EditorHabito
import io.github.aloetacmd.pruebasandroid.feature.habitos.HabitosViewModel
import io.github.aloetacmd.pruebasandroid.feature.habitos.PantallaLista
import io.github.aloetacmd.pruebasandroid.feature.habitos.cargarSugerencias
import io.github.aloetacmd.pruebasandroid.core.ui.PaletaHabitos
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * Raíz de la app. La primera vez muestra la bienvenida; después, la app.
 * Mientras se lee la preferencia (unos milisegundos) no se dibuja nada: la ventana ya tiene el color
 * de fondo de la marca, así que no se nota.
 */
@Composable
fun PantallaHabitos() {
    val contenedor = LocalContext.current.applicationContext.contenedor
    val vista by contenedor.preferencias.bienvenidaVista.collectAsStateWithLifecycle(initialValue = null)
    val corrutinas = rememberCoroutineScope()
    AnimatedContent(targetState = vista, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "bienvenida") { v ->
        when (v) {
            null -> Unit
            false -> PantallaBienvenida(onTerminar = { corrutinas.launch { contenedor.preferencias.marcarBienvenidaVista() } })
            true -> AppPrincipal()
        }
    }
}

/** Qué pantalla se ve. Se guarda como texto para sobrevivir a giros y a la muerte del proceso. */
private sealed interface Destino {
    data object Lista : Destino
    data object Logros : Destino
    data class Detalle(val id: Long) : Destino
}

/** Lista, detalle o logros, con transiciones compartidas, y los diálogos. */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun AppPrincipal() {
    // El ViewModel recibe sus dependencias del contenedor (inyección manual, ver Contenedor.kt).
    val contextoApp = LocalContext.current.applicationContext
    val vm: HabitosViewModel = viewModel(
        factory = viewModelFactory {
            initializer { HabitosViewModel(contextoApp.contenedor.repositorio) { cargarSugerencias(contextoApp) } }
        },
    )
    val habitos by vm.habitos.collectAsStateWithLifecycle()
    val sugerencias by vm.sugerencias.collectAsStateWithLifecycle()

    // La hora se mira al volver a la app y luego cada minuto: cambian el día (a medianoche) y el
    // ánimo del pingüino (por la tarde se preocupa por las rachas pendientes).
    var ahora by remember { mutableStateOf(LocalDateTime.now()) }
    val ciclo = LocalLifecycleOwner.current
    LaunchedEffect(ciclo) {
        ciclo.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                ahora = LocalDateTime.now()
                delay(60_000)
            }
        }
    }
    val hoy = ahora.toLocalDate()

    var detalleId by rememberSaveable { mutableStateOf<Long?>(null) }
    var verLogros by rememberSaveable { mutableStateOf(false) }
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
    val destino: Destino = when {
        detalle != null -> Destino.Detalle(detalle.id)
        verLogros -> Destino.Logros
        else -> Destino.Lista
    }
    // El gesto/botón "atrás" vuelve a la lista.
    BackHandler(enabled = destino != Destino.Lista) { detalleId = null; verLogros = false }

    // --- Logros: se leen del JSON en segundo plano y se evalúan con los hábitos actuales ---
    val contenedor = contextoApp.contenedor
    val catalogoLogros by produceState<List<Logro>?>(null) { value = cargarLogros(contextoApp) }
    val estadosLogros = remember(catalogoLogros, lista) {
        val c = catalogoLogros
        if (c == null || lista == null) null else Logros.evaluar(c, lista)
    }
    val anunciados by contenedor.preferencias.logrosAnunciados.collectAsStateWithLifecycle(initialValue = emptySet())
    val vib = vibracion()
    // Si hay logros conseguidos que aún no se anunciaron: aviso con opción de verlos.
    LaunchedEffect(estadosLogros, anunciados) {
        val nuevos = estadosLogros.orEmpty().filter { it.conseguido && it.logro.id !in anunciados.orEmpty() }
        if (nuevos.isEmpty()) return@LaunchedEffect
        contenedor.preferencias.anunciarLogros(nuevos.map { it.logro.id }.toSet())
        val idioma = recursos.configuration.locales[0].language
        val texto = if (nuevos.size == 1) {
            recursos.getString(R.string.logro_nuevo, nuevos.single().logro.nombreEn(idioma))
        } else {
            recursos.getQuantityString(R.plurals.logros_nuevos, nuevos.size, nuevos.size)
        }
        // OJO: el aviso va en otra corrutina. Al guardar "ya anunciado" cambia `anunciados`, que es
        // la clave de este efecto: Compose lo cancela y relanza, y se llevaría el aviso por delante.
        corrutinas.launch {
            Vibraciones.cumplir(vib)
            val r = avisos.showSnackbar(texto, actionLabel = recursos.getString(R.string.ver), withDismissAction = true)
            if (r == SnackbarResult.ActionPerformed) { detalleId = null; verLogros = true }
        }
    }

    // SharedTransitionLayout es el "escenario" donde el icono puede volar de una pantalla a otra.
    SharedTransitionLayout {
        AnimatedContent(
            targetState = destino,
            transitionSpec = {
                // Entre pestañas (Hoy ↔ Logros), un fundido; al entrar en un hábito, se desliza.
                if (targetState !is Destino.Detalle && initialState !is Destino.Detalle) {
                    return@AnimatedContent fadeIn() togetherWith fadeOut()
                }
                val haciaDentro = targetState is Destino.Detalle
                (slideInHorizontally { if (haciaDentro) it / 5 else -it / 5 } + fadeIn()) togetherWith
                    (slideOutHorizontally { if (haciaDentro) -it / 8 else it / 8 } + fadeOut())
            },
            label = "navegacion",
        ) { d ->
            ConEscenaCompartida(EscenaCompartida(this@SharedTransitionLayout, this@AnimatedContent)) {
                val habito = (d as? Destino.Detalle)?.let { dd -> lista?.find { it.id == dd.id } }
                when {
                    d == Destino.Logros -> PantallaLogros(
                        estados = estadosLogros,
                        habitos = lista.orEmpty(),
                        ahora = ahora,
                        onHoy = { verLogros = false },
                        onCrear = { creando = true },
                    )
                    habito != null && lista != null -> {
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
                    else -> PantallaLista(
                        habitos = lista,
                        ahora = ahora,
                        onSumar = { h, delta -> vm.sumar(h.id, hoy, delta) },
                        onAbrir = { detalleId = it.id },
                        onCrear = { creando = true },
                        sugerencias = sugerencias,
                        onSugerencia = vm::crear,
                        onAcercaDe = { acercaDe = true },
                        onLogros = { verLogros = true },
                        onExportar = { exportar.launch(Copias.nombreArchivo(hoy)) },
                        // Algunos gestores marcan los .json como text/plain u octet-stream: aceptamos esos también.
                        onImportar = { importar.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) },
                        avisos = avisos,
                    )
                }
            }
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

    // Actualizador (solo versión de GitHub): una comprobación al abrir y sus diálogos encima de todo.
    contenedor.actualizador?.let { act ->
        LaunchedEffect(Unit) { act.comprobarAlAbrir() }
        DialogosActualizacion(act)
    }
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

@Composable
private fun DialogoAcercaDe(onCerrar: () -> Unit) {
    val contenedor = LocalContext.current.applicationContext.contenedor
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text(stringResource(R.string.app_name)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                // En la versión de GitHub, arriba van los ajustes del actualizador.
                contenedor.actualizador?.let { act ->
                    AjustesActualizacion(act, contenedor.preferencias)
                    Spacer(Modifier.height(16.dp))
                }
                AjustesDelSabor()
                Text(stringResource(R.string.acerca_texto, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE, BuildConfig.GIT_SHA))
            }
        },
        confirmButton = { TextButton(onClick = onCerrar) { Text(stringResource(R.string.cerrar)) } },
    )
}
