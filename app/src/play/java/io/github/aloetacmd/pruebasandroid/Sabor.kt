package io.github.aloetacmd.pruebasandroid

import androidx.compose.runtime.Composable
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import kotlin.reflect.KClass

// Lo que cada versión trae de más: la de Play, nada (sin Internet no hay «BTC en vivo»).

val receptoresDelSabor: List<KClass<out GlanceAppWidgetReceiver>> = emptyList()

@Composable
fun AjustesDelSabor() = Unit
