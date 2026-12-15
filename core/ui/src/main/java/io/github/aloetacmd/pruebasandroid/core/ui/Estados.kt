package io.github.aloetacmd.pruebasandroid.core.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.aloetacmd.pruebasandroid.core.model.Animo
import kotlinx.coroutines.delay

/**
 * Estado de carga "educado": si los datos llegan en menos de [retrasoMs] (lo normal), no se ve nada.
 * Así se evita el parpadeo de un indicador que aparece y desaparece en 50 ms. Si tarda más, aparece
 * el pingüino pensando.
 */
@Composable
fun CargandoConRetraso(modifier: Modifier = Modifier, retrasoMs: Long = 400) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(retrasoMs)
        visible = true
    }
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        AnimatedVisibility(visible, enter = fadeIn() + scaleIn()) { Pinguino(Animo.PIENSA, Modifier.size(180.dp)) }
    }
}
