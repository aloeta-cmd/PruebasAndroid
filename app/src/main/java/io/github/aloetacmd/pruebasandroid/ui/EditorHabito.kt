package io.github.aloetacmd.pruebasandroid.ui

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.aloetacmd.pruebasandroid.datos.Habito

/**
 * Panel inferior para crear (inicial = null) o editar un hábito.
 * Devuelve un Habito con nombre, emoji, color y meta; los registros no se tocan aquí.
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
                    if (inicial == null) "Nuevo hábito" else "Editar hábito",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = {
                        val base = inicial ?: Habito(id = 0, nombre = "")
                        onGuardar(base.copy(nombre = nombre.trim(), emoji = emoji, color = color, meta = meta))
                    },
                    enabled = nombre.isNotBlank(),
                ) { Text("Guardar") }
            }
            OutlinedTextField(
                value = nombre,
                onValueChange = { nombre = it.take(40) },
                label = { Text("Nombre") },
                placeholder = { Text("Ej.: Beber agua") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { teclado?.hide() }),
                modifier = Modifier.fillMaxWidth(),
            )

            Titulo("Icono")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (e in EmojisHabitos) {
                    val elegido = e == emoji
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .background(
                                if (elegido) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
                                RoundedCornerShape(12.dp),
                            )
                            .clickable { emoji = e }
                            .semantics { selected = elegido },
                    ) { Text(e, fontSize = 22.sp) }
                }
            }

            Titulo("Color")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PaletaHabitos.forEachIndexed { i, c ->
                    val elegido = i == color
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
                            .semantics { selected = elegido; contentDescription = "Color ${i + 1}" },
                    ) {
                        if (elegido) Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
            }

            Titulo("Veces al día")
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
                    if (meta == 1) "una vez" else "$meta veces",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (onBorrar != null) {
                TextButton(onClick = { confirmarBorrado = true }) {
                    Text("Borrar hábito", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }

    if (confirmarBorrado && onBorrar != null) {
        AlertDialog(
            onDismissRequest = { confirmarBorrado = false },
            title = { Text("¿Borrar «${inicial?.nombre}»?") },
            text = { Text("Se perderá todo su historial. No se puede deshacer.") },
            confirmButton = {
                TextButton(onClick = { confirmarBorrado = false; onBorrar() }) {
                    Text("Borrar", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmarBorrado = false }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun Titulo(texto: String) {
    Text(texto, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
}
