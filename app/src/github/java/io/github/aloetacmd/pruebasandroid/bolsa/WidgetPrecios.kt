package io.github.aloetacmd.pruebasandroid.bolsa

import android.content.Context
import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import io.github.aloetacmd.pruebasandroid.HabitosApp
import io.github.aloetacmd.pruebasandroid.R
import io.github.aloetacmd.pruebasandroid.btc.Baja
import io.github.aloetacmd.pruebasandroid.btc.Sube
import io.github.aloetacmd.pruebasandroid.core.model.Cotizacion
import io.github.aloetacmd.pruebasandroid.core.model.Cripto
import io.github.aloetacmd.pruebasandroid.core.model.ListaVigilancia
import io.github.aloetacmd.pruebasandroid.core.model.Vigilado
import io.github.aloetacmd.pruebasandroid.core.model.textoCambio
import io.github.aloetacmd.pruebasandroid.core.model.textoPrecio
import io.github.aloetacmd.pruebasandroid.widget.Tarjeta
import io.github.aloetacmd.pruebasandroid.widget.TemaWidget
import java.util.Date
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** La lista de precios. Se desliza si no cabe entera y, al tocarla, abre la pantalla de la lista. */
class WidgetPrecios : GlanceAppWidget() {
    override val sizeMode = SizeMode.Single
    override val previewSizeMode = SizeMode.Responsive(setOf(DpSize(250.dp, 110.dp)))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val lista = Precios.de(context).repo.lista
        val primera = lista.first()
        provideContent {
            val actual by lista.collectAsState(primera)
            TemaWidget { ContenidoPrecios(actual) }
        }
    }

    override suspend fun providePreview(context: Context, widgetCategory: Int) {
        val ahora = System.currentTimeMillis()
        val ejemplo = listOf("ETH-USDT" to 1_480.0, "SOL-USDT" to 96.4, "XRP-USDT" to 1.04)
            .mapIndexed { i, (s, p) -> Vigilado(s, ultima = Cotizacion(s, p, p * (0.97 + 0.02 * i), ahora)) }
        provideContent { TemaWidget { ContenidoPrecios(ListaVigilancia(ejemplo)) } }
    }
}

class ReceptorWidgetPrecios : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = WidgetPrecios()

    override fun onEnabled(context: Context) { super.onEnabled(context); alDia(context) }
    override fun onDisabled(context: Context) { super.onDisabled(context); alDia(context) }

    private fun alDia(context: Context) {
        (context.applicationContext as HabitosApp).corrutinas.launch { Precios.de(context).alDia() }
    }
}

@Composable
private fun ContenidoPrecios(lista: ListaVigilancia) {
    val context = LocalContext.current
    val abrir = actionStartActivity<PantallaPrecios>()
    val suave = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = GlanceTheme.colors.onSurfaceVariant)
    Tarjeta(padding = 14.dp) {
        Column(GlanceModifier.fillMaxSize().clickable(abrir)) {
            Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(context.getString(R.string.precios_widget), GlanceModifier.defaultWeight(), suave)
                // La del dato más viejo: es la que dice cuánto puedes fiarte de lo que ves.
                lista.valores.mapNotNull { it.ultima?.hora }.minOrNull()?.let {
                    Text(DateFormat.getTimeFormat(context).format(Date(it)), style = suave.copy(fontSize = 12.sp, fontWeight = FontWeight.Normal))
                }
            }
            Spacer(GlanceModifier.height(4.dp))
            if (lista.valores.isEmpty()) {
                Text(context.getString(R.string.precios_vacia), style = TextStyle(fontSize = 14.sp, color = GlanceTheme.colors.onSurfaceVariant))
            } else {
                LazyColumn { items(lista.valores, itemId = { it.simbolo.hashCode().toLong() }) { Fila(it) } }
            }
        }
    }
}

@Composable
private fun Fila(v: Vigilado) {
    val grande = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold, color = GlanceTheme.colors.onSurface)
    val c = v.ultima
    Row(GlanceModifier.fillMaxWidth().padding(vertical = 4.dp).clickable(actionStartActivity<PantallaPrecios>()), verticalAlignment = Alignment.CenterVertically) {
        Text(Cripto.nombre(v.simbolo), style = grande, maxLines = 1)
        Text(" " + Cripto.contra(v.simbolo), GlanceModifier.defaultWeight(), TextStyle(fontSize = 11.sp, color = GlanceTheme.colors.onSurfaceVariant), maxLines = 1)
        Text(c?.let { textoPrecio(v.simbolo, it.precio) } ?: "—", style = grande, maxLines = 1)
        if (c != null) {
            Text(
                textoCambio(c.cambio),
                GlanceModifier.width(84.dp),
                TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, color = (if (c.cambio >= 0) Sube else Baja).suave(1f)),
                maxLines = 1,
            )
        }
    }
}
