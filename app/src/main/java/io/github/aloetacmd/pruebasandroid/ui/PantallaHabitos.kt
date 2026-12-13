package io.github.aloetacmd.pruebasandroid.ui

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
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.aloetacmd.pruebasandroid.BuildConfig
import io.github.aloetacmd.pruebasandroid.datos.Habito
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Hábitos que se ofrecen con un toque cuando la lista está vacía. */
private val Sugerencias = listOf(
    Habito(id = 0, nombre = "Beber agua", emoji = "💧", color = 1, meta = 8),
    Habito(id = 0, nombre = "Leer", emoji = "📚", color = 2),
    Habito(id = 0, nombre = "Hacer ejercicio", emoji = "🏃", color = 5),
    Habito(id = 0, nombre = "Meditar", emoji = "🧘", color = 0),
    Habito(id = 0, nombre = "Caminar", emoji = "🚶", color = 7),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaHabitos(vm: HabitosViewModel = viewModel()) {
    val habitos by vm.habitos.collectAsStateWithLifecycle()

    // "Hoy" se recalcula al volver a la app (por si pasó la medianoche).
    var hoy by remember { mutableStateOf(LocalDate.now()) }
    LifecycleResumeEffect(Unit) {
        hoy = LocalDate.now()
        onPauseOrDispose { }
    }

    var creando by rememberSaveable { mutableStateOf(false) }
    var editandoId by rememberSaveable { mutableStateOf<Long?>(null) }
    var acercaDe by rememberSaveable { mutableStateOf(false) }
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text("Mis hábitos") },
                actions = {
                    IconButton(onClick = { acercaDe = true }) {
                        Icon(Icons.Outlined.Info, contentDescription = "Acerca de")
                    }
                },
                scrollBehavior = scroll,
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { creando = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Nuevo hábito") },
            )
        },
    ) { padding ->
        val lista = habitos
        when {
            lista == null -> Unit // cargando (es casi instantáneo)
            lista.isEmpty() -> EstadoVacio(
                onSugerencia = vm::crear,
                modifier = Modifier.padding(padding),
            )
            else -> LazyColumn(
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = padding.calculateTopPadding() + 8.dp,
                    bottom = padding.calculateBottomPadding() + 96.dp, // hueco para el botón flotante
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "resumen") { ResumenDelDia(lista, hoy) }
                items(lista, key = { it.id }) { habito ->
                    TarjetaHabito(
                        habito = habito,
                        hoy = hoy,
                        onSumar = { vm.sumar(habito.id, hoy, +1) },
                        onRestar = { vm.sumar(habito.id, hoy, -1) },
                        onAbrir = { editandoId = habito.id },
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        }
    }

    if (creando) {
        EditorHabito(
            inicial = null,
            onGuardar = { vm.crear(it); creando = false },
            onBorrar = null,
            onCerrar = { creando = false },
        )
    }
    val editando = habitos?.find { it.id == editandoId }
    if (editando != null) {
        EditorHabito(
            inicial = editando,
            onGuardar = { vm.guardar(it); editandoId = null },
            onBorrar = { vm.borrar(editando.id); editandoId = null },
            onCerrar = { editandoId = null },
        )
    }
    if (acercaDe) DialogoAcercaDe(onCerrar = { acercaDe = false })
}

/** Tarjeta superior: fecha y cuántos hábitos van cumplidos hoy. */
@Composable
private fun ResumenDelDia(habitos: List<Habito>, hoy: LocalDate) {
    val cumplidos = habitos.count { it.cumplido(hoy) }
    val fecha = hoy.format(DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", Locale.forLanguageTag("es")))
        .replaceFirstChar { it.uppercase() }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp)) {
            Text(fecha, style = MaterialTheme.typography.labelLarge)
            Text(
                if (cumplidos == habitos.size) "¡Todo hecho hoy! 🎉" else "$cumplidos de ${habitos.size} cumplidos",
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
            Text("Empieza un hábito", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Marca cada día lo que haces y mira crecer tu racha. Prueba con uno de estos:",
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 8.dp),
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            ) {
                for (s in Sugerencias) {
                    SuggestionChip(onClick = { onSugerencia(s) }, label = { Text("${s.emoji} ${s.nombre}") })
                }
            }
        }
    }
}

@Composable
private fun DialogoAcercaDe(onCerrar: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("Hábitos") },
        text = {
            Text(
                "Versión ${BuildConfig.VERSION_NAME} (código ${BuildConfig.VERSION_CODE})\n" +
                    "Commit ${BuildConfig.GIT_SHA}\n\n" +
                    "Hecha con Kotlin y Jetpack Compose. Compilada, firmada y publicada con GitHub Actions.",
            )
        },
        confirmButton = { TextButton(onClick = onCerrar) { Text("Cerrar") } },
    )
}
