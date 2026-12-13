package io.github.aloetacmd.pruebasandroid.core.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

// Colores propios para teléfonos sin "color dinámico" (Android 11 o anterior).
private val Claro = lightColorScheme(
    primary = Color(0xFF00696B),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF9CF1F2),
    onPrimaryContainer = Color(0xFF002020),
    secondary = Color(0xFF4A6363),
    tertiary = Color(0xFF4B607C),
    background = Color(0xFFF4FBFA),
    surface = Color(0xFFF4FBFA),
)

private val Oscuro = darkColorScheme(
    primary = Color(0xFF80D4D6),
    onPrimary = Color(0xFF003738),
    primaryContainer = Color(0xFF004F51),
    onPrimaryContainer = Color(0xFF9CF1F2),
    secondary = Color(0xFFB0CCCB),
    tertiary = Color(0xFFB3C8E8),
    background = Color(0xFF0E1515),
    surface = Color(0xFF0E1515),
)

/**
 * Tema de la app: en Android 12+ toma los colores del fondo de pantalla ("Material You");
 * sigue el modo oscuro del sistema.
 */
@Composable
fun TemaHabitos(content: @Composable () -> Unit) {
    val oscuro = isSystemInDarkTheme()
    val contexto = LocalContext.current
    val esquema = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (oscuro) dynamicDarkColorScheme(contexto) else dynamicLightColorScheme(contexto)
        oscuro -> Oscuro
        else -> Claro
    }
    MaterialTheme(colorScheme = esquema, content = content)
}

/** Paleta para distinguir hábitos. Cada hábito guarda el índice de su color. */
val PaletaHabitos = listOf(
    Color(0xFF26A69A), // verde azulado
    Color(0xFF42A5F5), // azul
    Color(0xFF7E57C2), // violeta
    Color(0xFFEC407A), // rosa
    Color(0xFFEF5350), // rojo
    Color(0xFFFF9800), // naranja
    Color(0xFFFFCA28), // amarillo
    Color(0xFF66BB6A), // verde
)

fun colorHabito(indice: Int): Color = PaletaHabitos[indice.mod(PaletaHabitos.size)]

/** Emojis sugeridos al crear un hábito. */
val EmojisHabitos = listOf(
    "💧", "📚", "🏃", "🧘", "🥗", "😴", "💪", "🚶",
    "🎸", "✍️", "🧹", "💊", "🌱", "🚭", "📵", "✅",
)
