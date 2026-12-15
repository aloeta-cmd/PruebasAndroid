package io.github.aloetacmd.pruebasandroid.bolsa

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.aloetacmd.pruebasandroid.R
import io.github.aloetacmd.pruebasandroid.core.ui.R as RUi
import io.github.aloetacmd.pruebasandroid.core.ui.TarjetaVolumen
import io.github.aloetacmd.pruebasandroid.core.ui.TemaHabitos
import java.security.GeneralSecurityException
import java.security.ProviderException
import kotlinx.coroutines.launch

/**
 * El apartado «Bolsa» de Ajustes: crear la cuenta y guardar la clave. Todavía no hay ninguna conexión con
 * estos proveedores; la pantalla lo dice, para que nadie espere precios de acciones.
 */
class PantallaClaves : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Que la clave no salga en capturas ni en la lista de apps recientes.
        window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        enableEdgeToEdge()
        setContent { TemaHabitos { Claves(onVolver = ::finish) } }
    }
}

private class Proveedor(val id: String, val nombre: String, val que: Int, val alta: String)

private val PROVEEDORES = listOf(
    Proveedor("finnhub", "Finnhub", R.string.bolsa_finnhub, "https://finnhub.io/register"),
    Proveedor("databursatil", "DataBursatil", R.string.bolsa_databursatil, "https://databursatil.com/"),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Claves(onVolver: () -> Unit) {
    val context = LocalContext.current
    val almacen = remember { AlmacenClaves.de(context) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.bolsa_titulo)) },
                navigationIcon = { IconButton(onClick = onVolver) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(RUi.string.volver)) } },
            )
        },
    ) { margen ->
        Column(Modifier.padding(margen).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(stringResource(R.string.bolsa_pronto), style = MaterialTheme.typography.bodyLarge)
            PROVEEDORES.forEach { Tarjeta(it, almacen) }
            Text(stringResource(R.string.bolsa_seguridad), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun Tarjeta(p: Proveedor, almacen: AlmacenClaves) {
    val enlaces = LocalUriHandler.current
    val corrutinas = rememberCoroutineScope()
    var guardada by remember { mutableStateOf<Boolean?>(null) }
    val campo = remember { TextFieldState() } // sin rememberTextFieldState: no debe quedar en el estado que guarda Android
    var fallo by remember { mutableStateOf(false) }
    fun abrir(url: String) {
        try {
            enlaces.openUri(url)
        } catch (_: IllegalArgumentException) {
            // No hay navegador en este teléfono.
        }
    }
    LaunchedEffect(p.id) { guardada = almacen.leer(p.id) != null }
    TarjetaVolumen(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(p.nombre, style = MaterialTheme.typography.titleMedium)
            Text(stringResource(p.que), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (guardada == true) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.bolsa_guardada), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    TextButton(onClick = { corrutinas.launch { almacen.borrar(p.id); guardada = false } }) { Text(stringResource(RUi.string.borrar)) }
                }
            } else {
                TextButton(onClick = { abrir(p.alta) }) { Text(stringResource(R.string.bolsa_crear_cuenta)) }
                OutlinedSecureTextField(
                    state = campo,
                    label = { Text(stringResource(R.string.bolsa_pega)) },
                    isError = fallo,
                    supportingText = if (fallo) { { Text(stringResource(R.string.bolsa_fallo)) } } else null,
                    modifier = Modifier.fillMaxWidth().testTag("clave_${p.id}"),
                )
                Button(
                    enabled = campo.text.isNotBlank() && guardada != null,
                    onClick = {
                        corrutinas.launch {
                            // Se comprueba leyéndola: si el Keystore del teléfono falla, mejor saberlo ya.
                            val bien = try {
                                almacen.guardar(p.id, campo.text.toString())
                                almacen.leer(p.id) != null
                            } catch (_: GeneralSecurityException) {
                                false
                            } catch (_: ProviderException) {
                                false
                            }
                            fallo = !bien
                            if (bien) { campo.clearText(); guardada = true }
                        }
                    },
                ) { Text(stringResource(RUi.string.guardar)) }
            }
        }
    }
}
