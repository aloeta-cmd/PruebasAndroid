package io.github.aloetacmd.pruebasandroid

import android.content.Intent
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import io.github.aloetacmd.pruebasandroid.btc.PantallaBtc
import io.github.aloetacmd.pruebasandroid.btc.ReceptorWidgetBtc
import kotlin.reflect.KClass

// Lo que la versión de GitHub trae de más. La de Play tiene este mismo archivo, vacío.

val receptoresDelSabor: List<KClass<out GlanceAppWidgetReceiver>> = listOf(ReceptorWidgetBtc::class)

/** En «Ajustes y acerca de»: la entrada a «BTC en vivo». */
@Composable
fun AjustesDelSabor() {
    val context = LocalContext.current
    OutlinedButton(onClick = { context.startActivity(Intent(context, PantallaBtc::class.java)) }, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.btc_titulo))
    }
}
