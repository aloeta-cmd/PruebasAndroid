package io.github.aloetacmd.pruebasandroid.actualizador

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.aloetacmd.pruebasandroid.actualizador.Actualizador.Estado
import io.github.aloetacmd.pruebasandroid.actualizador.Actualizador.TipoError
import io.github.aloetacmd.pruebasandroid.core.data.Preferencias
import io.github.aloetacmd.pruebasandroid.core.ui.R
import kotlinx.coroutines.launch

/**
 * Los diálogos del actualizador según su estado. Se dibuja siempre encima de la app;
 * en el estado Inactivo no muestra nada.
 */
@Composable
fun DialogosActualizacion(actualizador: Actualizador) {
    val estado by actualizador.estado.collectAsState()
    val corrutinas = rememberCoroutineScope()

    // Al volver de Ajustes (después de dar el permiso), se reintenta la instalación sola.
    LifecycleResumeEffect(estado) {
        if (estado == Estado.FaltaPermiso && actualizador.puedeInstalar()) {
            corrutinas.launch { actualizador.reintentarInstalacion() }
        }
        onPauseOrDispose { }
    }

    when (val e = estado) {
        is Estado.Disponible -> AlertDialog(
            onDismissRequest = { corrutinas.launch { actualizador.omitir() } },
            title = { Text(stringResource(R.string.act_nueva_titulo, e.nueva.release.tag)) },
            text = {
                Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                    Text(stringResource(R.string.act_notas), style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(6.dp))
                    Text(notasLegibles(e.nueva.release.body), style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = {
                TextButton(onClick = { corrutinas.launch { actualizador.actualizar() } }, modifier = Modifier.testTag("actualizar")) {
                    Text(stringResource(R.string.act_actualizar))
                }
            },
            dismissButton = {
                TextButton(onClick = { corrutinas.launch { actualizador.omitir() } }) { Text(stringResource(R.string.act_mas_tarde)) }
            },
        )
        is Estado.Descargando -> AlertDialog(
            onDismissRequest = { },
            title = { Text(stringResource(R.string.act_descargando)) },
            text = {
                val p = e.progreso
                if (p == null) LinearProgressIndicator(Modifier.fillMaxWidth())
                else Column {
                    LinearProgressIndicator(progress = { p }, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    Text("${(p * 100).toInt()} %", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = { },
        )
        Estado.FaltaPermiso -> AlertDialog(
            onDismissRequest = actualizador::descartar,
            title = { Text(stringResource(R.string.act_permiso_titulo)) },
            text = { Text(stringResource(R.string.act_permiso_texto)) },
            confirmButton = {
                TextButton(onClick = { actualizador.abrirPermiso() }) { Text(stringResource(R.string.act_abrir_ajustes)) }
            },
            dismissButton = { TextButton(onClick = actualizador::descartar) { Text(stringResource(R.string.cancelar)) } },
        )
        Estado.Comprobando, Estado.Instalando, Estado.AlDia, is Estado.Error -> {
            val texto = when (e) {
                Estado.Comprobando -> R.string.act_buscando
                Estado.Instalando -> R.string.act_instalando
                Estado.AlDia -> R.string.act_al_dia
                is Estado.Error -> when (e.tipo) {
                    TipoError.SIN_CONEXION -> R.string.act_error_conexion
                    TipoError.FIRMA_DISTINTA -> R.string.act_error_firma
                    TipoError.DESCARGA -> R.string.act_error_descarga
                    TipoError.INSTALACION -> R.string.act_error_instalacion
                }
                else -> R.string.act_buscando
            }
            AlertDialog(
                onDismissRequest = actualizador::descartar,
                title = { Text(stringResource(R.string.act_seccion)) },
                text = {
                    if (e == Estado.Comprobando || e == Estado.Instalando) {
                        Column {
                            Text(stringResource(texto))
                            Spacer(Modifier.height(12.dp))
                            LinearProgressIndicator(Modifier.fillMaxWidth())
                        }
                    } else {
                        Text(stringResource(texto))
                    }
                },
                confirmButton = { TextButton(onClick = actualizador::descartar) { Text(stringResource(R.string.cerrar)) } },
            )
        }
        Estado.Inactivo -> Unit
    }
}

/** Sección «Actualizaciones» del diálogo de ajustes: interruptor automático y botón manual. */
@Composable
fun AjustesActualizacion(actualizador: Actualizador, preferencias: Preferencias) {
    val auto by preferencias.comprobarActualizaciones.collectAsState(initial = true)
    val corrutinas = rememberCoroutineScope()
    Column(Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.act_seccion), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.act_auto), style = MaterialTheme.typography.bodyLarge)
                Text(stringResource(R.string.act_auto_sub), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(
                checked = auto,
                onCheckedChange = { corrutinas.launch { preferencias.cambiarComprobarActualizaciones(it) } },
                modifier = Modifier.testTag("act_auto"),
            )
        }
        OutlinedButton(
            onClick = { corrutinas.launch { actualizador.comprobarAhora() } },
            modifier = Modifier.fillMaxWidth().testTag("act_buscar"),
        ) { Text(stringResource(R.string.act_buscar)) }
    }
}

/** Las notas de la Release vienen en Markdown: se quitan los símbolos para leerlas como texto. */
fun notasLegibles(markdown: String?): String = markdown.orEmpty()
    .lines()
    .joinToString("\n") { linea ->
        linea.trimEnd()
            .replace(Regex("^#{1,6}\\s*"), "")
            .replace(Regex("^\\s*[-*]\\s+"), "• ")
            .replace("**", "")
            .replace(Regex("\\[([^]]+)]\\([^)]+\\)"), "$1")
            .replace("`", "")
    }
    .replace(Regex("\n{3,}"), "\n\n")
    .trim()
