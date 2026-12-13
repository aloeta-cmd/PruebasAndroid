package io.github.aloetacmd.pruebasandroid

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                PantallaContador()
            }
        }
    }
}

@Composable
fun PantallaContador() {
    // rememberSaveable conserva el valor al girar la pantalla.
    var valor by rememberSaveable { mutableIntStateOf(0) }
    val contador = Contador(valor)

    Scaffold { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text("${contador.valor}", style = MaterialTheme.typography.displayLarge)
            Spacer(Modifier.height(24.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = { valor = contador.decrementar().valor }) { Text("−1") }
                Button(onClick = { valor = contador.incrementar().valor }) { Text("+1") }
            }
            TextButton(onClick = { valor = contador.reiniciar().valor }) { Text("Reiniciar") }
            Spacer(Modifier.weight(1f))
            InfoVersion()
        }
    }
}

/** Muestra los datos de versión que Gradle mete en BuildConfig al compilar. */
@Composable
fun InfoVersion() {
    Text(
        text = "v${BuildConfig.VERSION_NAME} (código ${BuildConfig.VERSION_CODE}) · commit ${BuildConfig.GIT_SHA}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Preview(showBackground = true)
@Composable
private fun VistaPrevia() {
    MaterialTheme { PantallaContador() }
}
