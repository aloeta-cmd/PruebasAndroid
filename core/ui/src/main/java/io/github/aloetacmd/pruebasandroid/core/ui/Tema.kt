package io.github.aloetacmd.pruebasandroid.core.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * Dirección de arte de "Hábitos"
 * ------------------------------
 * - Color principal: verde bosque (crecer, constancia). Acento: coral cálido (logros, celebraciones).
 * - Fondos ligeramente cálidos (papel), no gris frío: se siente más cercano.
 * - Tipografía: Nunito (licencia OFL, incluida en la app). Redondeada y amable, legible en números.
 * - Formas: esquinas generosas y "formas expresivas" de Material 3 para los iconos de hábito.
 *
 * Antes la app usaba "Material You" (colores del fondo de pantalla). Es bonito, pero cada teléfono
 * veía una app distinta: una marca necesita una identidad reconocible, así que el tema es fijo.
 */

/** Esquemas de color de la marca (públicos para que el widget use los mismos). */
val EsquemaClaro = lightColorScheme(
    primary = Color(0xFF1F6B57),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFB4F0D8),
    onPrimaryContainer = Color(0xFF002118),
    secondary = Color(0xFF4C635A),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCEE9DC),
    onSecondaryContainer = Color(0xFF082018),
    tertiary = Color(0xFFB4492F),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFDBD1),
    onTertiaryContainer = Color(0xFF3B0900),
    background = Color(0xFFFBF8F3),
    onBackground = Color(0xFF1B1C19),
    surface = Color(0xFFFBF8F3),
    onSurface = Color(0xFF1B1C19),
    surfaceVariant = Color(0xFFDDE5DE),
    onSurfaceVariant = Color(0xFF434944),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF6F3EE),
    surfaceContainer = Color(0xFFF0EDE7),
    surfaceContainerHigh = Color(0xFFEAE7E2),
    surfaceContainerHighest = Color(0xFFE4E2DC),
    outline = Color(0xFF737973),
    outlineVariant = Color(0xFFC2C8C2),
    // Los "inversos" se usan en avisos (snackbars): fondo oscuro con el acción en verde claro.
    inverseSurface = Color(0xFF30312E),
    inverseOnSurface = Color(0xFFF2F0EB),
    inversePrimary = Color(0xFF98D5BC),
    surfaceTint = Color(0xFF1F6B57),
)

val EsquemaOscuro = darkColorScheme(
    primary = Color(0xFF98D5BC),
    onPrimary = Color(0xFF00382B),
    primaryContainer = Color(0xFF005140),
    onPrimaryContainer = Color(0xFFB4F0D8),
    secondary = Color(0xFFB3CCC1),
    onSecondary = Color(0xFF1F352D),
    secondaryContainer = Color(0xFF354B43),
    onSecondaryContainer = Color(0xFFCEE9DC),
    tertiary = Color(0xFFFFB4A1),
    onTertiary = Color(0xFF611404),
    tertiaryContainer = Color(0xFF8E3219),
    onTertiaryContainer = Color(0xFFFFDBD1),
    background = Color(0xFF121412),
    onBackground = Color(0xFFE4E2DD),
    surface = Color(0xFF121412),
    onSurface = Color(0xFFE4E2DD),
    surfaceVariant = Color(0xFF414944),
    onSurfaceVariant = Color(0xFFC1C8C2),
    surfaceContainerLowest = Color(0xFF0D0F0D),
    surfaceContainerLow = Color(0xFF1A1C1A),
    surfaceContainer = Color(0xFF1E201E),
    surfaceContainerHigh = Color(0xFF292B28),
    surfaceContainerHighest = Color(0xFF343633),
    outline = Color(0xFF8B928C),
    outlineVariant = Color(0xFF414944),
    inverseSurface = Color(0xFFE4E2DD),
    inverseOnSurface = Color(0xFF30312E),
    inversePrimary = Color(0xFF1F6B57),
    surfaceTint = Color(0xFF98D5BC),
)

/** Nunito es una fuente "variable": un solo archivo con todos los grosores. */
private fun nunito(peso: FontWeight) = Font(
    R.font.nunito,
    weight = peso,
    variationSettings = FontVariation.Settings(FontVariation.weight(peso.weight)),
)

val Nunito = FontFamily(
    nunito(FontWeight.Normal),
    nunito(FontWeight.Medium),
    nunito(FontWeight.SemiBold),
    nunito(FontWeight.Bold),
    nunito(FontWeight.ExtraBold),
    nunito(FontWeight.Black),
)

private val Base = Typography()

private fun TextStyle.con(peso: FontWeight, espaciado: Float? = null) =
    copy(fontFamily = Nunito, fontWeight = peso, letterSpacing = espaciado?.sp ?: letterSpacing)

/** Títulos con más peso y algo más juntos; textos de lectura en Regular. */
private val Tipografia = Typography(
    displayLarge = Base.displayLarge.con(FontWeight.ExtraBold, -0.5f),
    displayMedium = Base.displayMedium.con(FontWeight.ExtraBold, -0.25f),
    displaySmall = Base.displaySmall.con(FontWeight.ExtraBold),
    headlineLarge = Base.headlineLarge.con(FontWeight.ExtraBold, -0.25f),
    headlineMedium = Base.headlineMedium.con(FontWeight.Bold),
    headlineSmall = Base.headlineSmall.con(FontWeight.Bold),
    titleLarge = Base.titleLarge.con(FontWeight.Bold),
    titleMedium = Base.titleMedium.con(FontWeight.Bold, 0f),
    titleSmall = Base.titleSmall.con(FontWeight.Bold),
    bodyLarge = Base.bodyLarge.con(FontWeight.Normal),
    bodyMedium = Base.bodyMedium.con(FontWeight.Normal),
    bodySmall = Base.bodySmall.con(FontWeight.Medium),
    labelLarge = Base.labelLarge.con(FontWeight.Bold),
    labelMedium = Base.labelMedium.con(FontWeight.Bold),
    labelSmall = Base.labelSmall.con(FontWeight.Bold),
)

private val Formas = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

/**
 * Tema de la app: colores, tipografía, formas y movimiento propios. Sigue el modo oscuro del sistema.
 * `MotionScheme.expressive()` hace que los componentes de Material se muevan con muelles (rebotan un poco).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TemaHabitos(oscuro: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialExpressiveTheme(
        colorScheme = if (oscuro) EsquemaOscuro else EsquemaClaro,
        motionScheme = MotionScheme.expressive(),
        shapes = Formas,
        typography = Tipografia,
        content = content,
    )
}

/**
 * Paleta para distinguir hábitos (cada hábito guarda el índice). Tonos afinados para que combinen
 * con el verde y el coral de la marca y tengan contraste suficiente con un icono blanco encima.
 */
val PaletaHabitos = listOf(
    Color(0xFF2A9D8F), // verde azulado
    Color(0xFF3D7DD8), // azul
    Color(0xFF7B5CC4), // violeta
    Color(0xFFD6537E), // frambuesa
    Color(0xFFE0603F), // coral
    Color(0xFFE38B1E), // mandarina
    Color(0xFFC9A227), // mostaza
    Color(0xFF4E9A4A), // hoja
)

fun colorHabito(indice: Int): Color = PaletaHabitos[indice.mod(PaletaHabitos.size)]

/** Emojis sugeridos al crear un hábito. */
val EmojisHabitos = listOf(
    "💧", "📚", "🏃", "🧘", "🥗", "😴", "💪", "🚶",
    "🎸", "✍️", "🧹", "💊", "🌱", "🚭", "📵", "✅",
    "🍎", "🦷", "🧴", "🎨", "🧠", "🙏", "📝", "🌞",
)
