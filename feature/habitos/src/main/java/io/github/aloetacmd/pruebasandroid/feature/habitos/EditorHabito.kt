package io.github.aloetacmd.pruebasandroid.feature.habitos

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.aloetacmd.pruebasandroid.core.model.Habito
import io.github.aloetacmd.pruebasandroid.core.ui.Dibujo
import io.github.aloetacmd.pruebasandroid.core.ui.EmojisHabitos
import io.github.aloetacmd.pruebasandroid.core.ui.PaletaHabitos
import io.github.aloetacmd.pruebasandroid.core.ui.R
import io.github.aloetacmd.pruebasandroid.core.ui.formatoHora
import io.github.aloetacmd.pruebasandroid.core.ui.idiomaActual
import io.github.aloetacmd.pruebasandroid.core.ui.notificacionesPermitidas
import java.time.LocalTime

/**
 * Panel inferior para crear (inicial = null) o editar un hábito.
 * Devuelve un Habito con nombre, emoji, color, meta y recordatorio; los registros no se tocan aquí.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditorHabito(
    inicial: Habito?,
    colorSugerido: Int = 0,
    onGuardar: (Habito) -> Unit,
    onBorrar: (() -> Unit)?,
    onCerrar: () -> Unit,
) {
    var nombre by rememberSaveable { mutableStateOf(inicial?.nombre ?: "") }
    var emoji by rememberSaveable { mutableStateOf(inicial?.emoji ?: "✅") }
    var color by rememberSaveable { mutableIntStateOf(inicial?.color ?: colorSugerido) }
    var meta by rememberSaveable { mutableIntStateOf(inicial?.meta ?: 1) }
    // La hora se guarda como texto "HH:mm" (null = sin recordatorio).
    var recordatorio by rememberSaveable { mutableStateOf(inicial?.horaRecordatorio()?.toString()) }
    var confirmarBorrado by rememberSaveable { mutableStateOf(false) }
    val teclado = LocalSoftwareKeyboardController.current

    ModalBottomSheet(
        onDismissRequest = onCerrar,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            Modifier
                .imePadding() // sube el contenido por encima del teclado
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Guardar arriba: así no queda tapado por el teclado.
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                    stringResource(if (inicial == null) R.string.nuevo_habito else R.string.editar_habito),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = {
                        val base = inicial ?: Habito(id = 0, nombre = "")
                        onGuardar(
                            base.copy(
                                nombre = nombre.trim(),
                                emoji = emoji,
                                color = color,
                                meta = meta,
                                recordatorio = recordatorio,
                            ),
                        )
                    },
                    enabled = nombre.isNotBlank(),
                    modifier = Modifier.testTag("guardar"),
                ) { Text(stringResource(R.string.guardar)) }
            }
            OutlinedTextField(
                value = nombre,
                onValueChange = { nombre = it.take(40) },
                label = { Text(stringResource(R.string.nombre)) },
                placeholder = { Text(stringResource(R.string.nombre_ejemplo)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { teclado?.hide() }),
                modifier = Modifier.fillMaxWidth().testTag("nombre"),
            )

            Titulo(stringResource(R.string.icono))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (e in EmojisHabitos) {
                    val elegido = e == emoji
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .background(
                                if (elegido) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
                                RoundedCornerShape(12.dp),
                            )
                            .clickable { emoji = e }
                            .semantics { selected = elegido },
                    ) { Dibujo(e, 36.dp) }
                }
            }

            Titulo(stringResource(R.string.color))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PaletaHabitos.forEachIndexed { i, c ->
                    val elegido = i == color
                    val descripcion = stringResource(R.string.color_n, i + 1)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(32.dp)
                            .background(c, CircleShape)
                            .border(
                                width = if (elegido) 3.dp else 0.dp,
                                color = if (elegido) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                shape = CircleShape,
                            )
                            .clickable { color = i }
                            .semantics { selected = elegido; contentDescription = descripcion },
                    ) {
                        if (elegido) Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
            }

            Titulo(stringResource(R.string.veces_al_dia))
            Row(verticalAlignment = Alignment.CenterVertically) {
                FilledTonalIconButton(onClick = { if (meta > 1) meta-- }, enabled = meta > 1) {
                    Text("−", fontSize = 20.sp)
                }
                Text(
                    "$meta",
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
                FilledTonalIconButton(onClick = { if (meta < 99) meta++ }, enabled = meta < 99) {
                    Text("+", fontSize = 20.sp)
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    pluralStringResource(R.plurals.veces, meta, meta),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            SeccionRecordatorio(hora = recordatorio, onCambiar = { recordatorio = it })

            if (onBorrar != null) {
                TextButton(onClick = { confirmarBorrado = true }) {
                    Text(stringResource(R.string.borrar_habito), color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }

    if (confirmarBorrado && onBorrar != null) {
        AlertDialog(
            onDismissRequest = { confirmarBorrado = false },
            title = { Text(stringResource(R.string.borrar_titulo, inicial?.nombre.orEmpty())) },
            text = { Text(stringResource(R.string.borrar_texto)) },
            confirmButton = {
                TextButton(onClick = { confirmarBorrado = false; onBorrar() }) {
                    Text(stringResource(R.string.borrar), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmarBorrado = false }) { Text(stringResource(R.string.cancelar)) }
            },
        )
    }
}

/**
 * Interruptor "Recordatorio diario" + la hora.
 * Al activarlo en Android 13+ se pide el permiso de notificaciones (solo la primera vez sale el diálogo
 * del sistema; si el usuario lo niega, mostramos un aviso con un atajo a los ajustes de la app).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SeccionRecordatorio(hora: String?, onCambiar: (String?) -> Unit) {
    val context = LocalContext.current
    var permitidas by rememberSaveable { mutableStateOf(notificacionesPermitidas(context)) }
    // El aviso rojo solo se muestra cuando ya sabemos que no hay permiso (no mientras el diálogo del sistema pregunta).
    var mostrarAviso by rememberSaveable { mutableStateOf(hora != null && !permitidas) }
    var eligiendoHora by rememberSaveable { mutableStateOf(false) }
    val pedirPermiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
        permitidas = concedido && notificacionesPermitidas(context)
        mostrarAviso = !permitidas
    }

    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Titulo(stringResource(R.string.recordatorio), Modifier.weight(1f))
        Switch(
            checked = hora != null,
            onCheckedChange = { activar ->
                if (activar) {
                    onCambiar(hora ?: "20:00")
                    if (!permitidas) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            pedirPermiso.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            mostrarAviso = true // Android 12 o menos: no hay diálogo, solo los ajustes
                        }
                    }
                } else {
                    onCambiar(null)
                }
            },
            modifier = Modifier.testTag("recordatorio"),
        )
    }
    if (hora != null) {
        val horaLocal = LocalTime.parse(hora)
        AssistChip(
            onClick = { eligiendoHora = true },
            label = { Text(stringResource(R.string.recordatorio_hora, formatoHora(horaLocal, idiomaActual()))) },
            leadingIcon = { Icon(Icons.Default.Notifications, contentDescription = null, Modifier.size(18.dp)) },
        )
        if (mostrarAviso && !permitidas) {
            Text(
                stringResource(R.string.permiso_denegado),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
            TextButton(onClick = {
                context.startActivity(
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                )
            }) { Text(stringResource(R.string.abrir_ajustes)) }
        }
        if (eligiendoHora) {
            val estado = rememberTimePickerState(horaLocal.hour, horaLocal.minute)
            AlertDialog(
                onDismissRequest = { eligiendoHora = false },
                title = { Text(stringResource(R.string.elegir_hora)) },
                text = { TimePicker(state = estado) },
                confirmButton = {
                    TextButton(onClick = {
                        onCambiar(LocalTime.of(estado.hour, estado.minute).toString())
                        eligiendoHora = false
                    }) { Text(stringResource(R.string.aceptar)) }
                },
                dismissButton = {
                    TextButton(onClick = { eligiendoHora = false }) { Text(stringResource(R.string.cancelar)) }
                },
            )
        }
    }
}

@Composable
private fun Titulo(texto: String, modifier: Modifier = Modifier) {
    Text(
        texto,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier,
    )
}
