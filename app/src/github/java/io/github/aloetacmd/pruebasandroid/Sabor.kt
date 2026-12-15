package io.github.aloetacmd.pruebasandroid

import android.content.Intent
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import io.github.aloetacmd.pruebasandroid.bolsa.PantallaClaves
import io.github.aloetacmd.pruebasandroid.bolsa.PantallaPrecios
import io.github.aloetacmd.pruebasandroid.bolsa.ReceptorWidgetPrecios
import io.github.aloetacmd.pruebasandroid.btc.PantallaBtc
import io.github.aloetacmd.pruebasandroid.btc.ReceptorWidgetBtc
import kotlin.reflect.KClass

// Lo que la versión de GitHub trae de más. La de Play tiene este mismo archivo, vacío.

val receptoresDelSabor: List<KClass<out GlanceAppWidgetReceiver>> = listOf(ReceptorWidgetBtc::class, ReceptorWidgetPrecios::class)

/** En «Ajustes y acerca de»: las pantallas que solo trae esta versión. */
@Composable
fun AjustesDelSabor() {
    val context = LocalContext.current
    listOf(
        R.string.btc_titulo to PantallaBtc::class.java,
        R.string.precios_titulo to PantallaPrecios::class.java,
        R.string.bolsa_titulo to PantallaClaves::class.java,
    ).forEach { (titulo, pantalla) ->
        OutlinedButton(onClick = { context.startActivity(Intent(context, pantalla)) }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(titulo)) }
    }
    Spacer(Modifier.height(16.dp))
}
