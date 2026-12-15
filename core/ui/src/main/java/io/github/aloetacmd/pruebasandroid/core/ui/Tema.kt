package io.github.aloetacmd.pruebasandroid.core.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * Dirección de arte de "Hábitos" (v1.1, «Vinilo en ruta»)
 * -----------------------------------------------------
 * - Blanco, azul cielo y aguamarina; un pastel por hábito. El naranja se reserva para la racha.
 * - El cielo (#2AA7E0) es para dibujar. Para textos y botones se usa su versión oscura: el blanco
 *   encima del cielo no llega al contraste mínimo de accesibilidad (4,5:1).
 * - Modo oscuro: azul marino (no negro), con las tarjetas un tono más claro que el fondo.
 * - Tipografía: Fredoka para títulos y cifras (gorda y redonda, como el pingüino) y Nunito para leer.
 *   Las dos con licencia OFL e incluidas en la app.
 * - Jerarquía: un solo protagonista con volumen (la «siguiente parada»); lo demás es plano y más pequeño.
 * - Iconos: objetos propios (Objetos.kt). Los emojis solo quedan si el usuario trae uno que no está en el set.
 * - Formas: esquinas generosas, tarjetas con volumen (ver Volumen.kt) y formas expresivas de Material 3.
 */

/** Esquemas de color de la marca (públicos para que el widget use los mismos). */
val EsquemaClaro = lightColorScheme(
    primary = Color(0xFF0F76AD),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD7EEFF),
    onPrimaryContainer = Color(0xFF0B3F5E),
    secondary = Color(0xFF0B7A6F),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD0F3EF),
    onSecondaryContainer = Color(0xFF064841),
    tertiary = Color(0xFFC2512A),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE2D8),
    onTertiaryContainer = Color(0xFF7A2C11),
    background = Color(0xFFF5FAFE),
    onBackground = Color(0xFF16324A),
    surface = Color(0xFFF5FAFE),
    onSurface = Color(0xFF16324A),
    surfaceVariant = Color(0xFFE3EEF6),
    onSurfaceVariant = Color(0xFF4F6A80),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White, // las tarjetas
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color(0xFFEAF3FA),
    surfaceContainerHighest = Color(0xFFDFECF6),
    outline = Color(0xFF6F889C),
    outlineVariant = Color(0xFFCDDDE9),
    inverseSurface = Color(0xFF16324A),
    inverseOnSurface = Color(0xFFEFF7FD),
    inversePrimary = Color(0xFF8AD3F7),
    surfaceTint = Color(0xFF0F76AD),
)

val EsquemaOscuro = darkColorScheme(
    primary = Color(0xFF7CCBF2),
    onPrimary = Color(0xFF00344F),
    primaryContainer = Color(0xFF17496A),
    onPrimaryContainer = Color(0xFFD7EEFF),
    secondary = Color(0xFF6FDCCD),
    onSecondary = Color(0xFF003731),
    secondaryContainer = Color(0xFF12504A),
    onSecondaryContainer = Color(0xFFD0F3EF),
    tertiary = Color(0xFFFFB08A),
    onTertiary = Color(0xFF5A1C05),
    tertiaryContainer = Color(0xFF6B2F18),
    onTertiaryContainer = Color(0xFFFFE2D8),
    background = Color(0xFF0E1B29),
    onBackground = Color(0xFFE6F1FA),
    surface = Color(0xFF0E1B29),
    onSurface = Color(0xFFE6F1FA),
    surfaceVariant = Color(0xFF2A4055),
    onSurfaceVariant = Color(0xFFA9C0D3),
    surfaceContainerLowest = Color(0xFF0A1520),
    surfaceContainerLow = Color(0xFF192B3D), // las tarjetas
    surfaceContainer = Color(0xFF1D3145),
    surfaceContainerHigh = Color(0xFF243A50),
    surfaceContainerHighest = Color(0xFF2C445C),
    outline = Color(0xFF7E97AB),
    outlineVariant = Color(0xFF344E66),
    inverseSurface = Color(0xFFE6F1FA),
    inverseOnSurface = Color(0xFF16324A),
    inversePrimary = Color(0xFF0F76AD),
    surfaceTint = Color(0xFF7CCBF2),
)

/** Aguamarina de las barras de avance y los puntos de racha (igual en claro y oscuro). */
val Aguamarina = Color(0xFF22B8A8)

/** Colores de la ruta: la cabecera es siempre un cielo profundo, de día y de noche. */
@Immutable
data class ColoresRuta(
    val cielo: Color,
    val montana: Color,
    val nieve: Color,
    val sobreCielo: Color = Color.White,
    val sol: Color = Color(0xFFFFC94D), // la tarjeta protagonista y lo ya recorrido
    val sobreSol: Color = Color(0xFF3F2800),
)

private val RutaClara = ColoresRuta(cielo = Color(0xFF0F5F95), montana = Color(0xFF2D83BC), nieve = Color(0xFFF5FAFE))
private val RutaOscura = ColoresRuta(cielo = Color(0xFF123F61), montana = Color(0xFF1F5E8A), nieve = Color(0xFF0E1B29), sol = Color(0xFFF3BC43))

/** La nieve es el color de fondo de la pantalla: la cabecera se funde con la lista. */
@Composable
@ReadOnlyComposable
fun coloresRuta(): ColoresRuta = if (MaterialTheme.colorScheme.background.luminance() > 0.5f) RutaClara else RutaOscura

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

private fun fredoka(peso: FontWeight) = Font(
    R.font.fredoka,
    weight = peso,
    variationSettings = FontVariation.Settings(FontVariation.weight(peso.weight)),
)

/** Para títulos y cifras. Su grosor máximo es 700. */
val Fredoka = FontFamily(fredoka(FontWeight.Medium), fredoka(FontWeight.SemiBold), fredoka(FontWeight.Bold))

private val Base = Typography()

private fun TextStyle.con(peso: FontWeight, espaciado: Float? = null) =
    copy(fontFamily = Nunito, fontWeight = peso, letterSpacing = espaciado?.sp ?: letterSpacing)

private fun TextStyle.titular(peso: FontWeight = FontWeight.SemiBold) =
    copy(fontFamily = Fredoka, fontWeight = peso, letterSpacing = 0.sp)

/** Títulos con más peso y algo más juntos; textos de lectura en Regular. */
private val Tipografia = Typography(
    displayLarge = Base.displayLarge.titular(FontWeight.Bold),
    displayMedium = Base.displayMedium.titular(FontWeight.Bold),
    displaySmall = Base.displaySmall.titular(FontWeight.Bold),
    headlineLarge = Base.headlineLarge.titular(),
    headlineMedium = Base.headlineMedium.titular(),
    headlineSmall = Base.headlineSmall.titular(),
    titleLarge = Base.titleLarge.titular(),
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
 * Los tonos de un hábito: el mismo color en tres intensidades.
 * @property fondo pastel, para formas y bandas. @property fuerte para anillos y botones.
 * @property texto legible sobre [fondo] y sobre la tarjeta. @property profundo para botones con un ✓ blanco encima.
 */
@Immutable
data class Tonos(val fondo: Color, val fuerte: Color, val texto: Color, val profundo: Color = lerp(fuerte, texto, 0.45f))

private val TonosClaros = listOf(
    Tonos(Color(0xFFD0F3EF), Color(0xFF22B8A8), Color(0xFF0B6B61)), // aguamarina
    Tonos(Color(0xFFD7EEFF), Color(0xFF3D9BE9), Color(0xFF14609E)), // cielo
    Tonos(Color(0xFFE7E0FF), Color(0xFF8C6BE0), Color(0xFF5B3BB0)), // lila
    Tonos(Color(0xFFFFDDE9), Color(0xFFE76A9B), Color(0xFFA12A5C)), // rosa
    Tonos(Color(0xFFFFE2D8), Color(0xFFF08A6B), Color(0xFFA1401F)), // melocotón
    Tonos(Color(0xFFFFE7C9), Color(0xFFF0972E), Color(0xFF8A4B00)), // mandarina
    Tonos(Color(0xFFFFF1C7), Color(0xFFE8B52A), Color(0xFF735400)), // mantequilla
    Tonos(Color(0xFFD4F5E9), Color(0xFF2DBE8C), Color(0xFF0D6B4B)), // menta
)

/** Paleta para distinguir hábitos (cada hábito guarda el índice: no cambies el orden ni quites ninguno). */
val PaletaHabitos = TonosClaros.map { it.fuerte }

fun colorHabito(indice: Int): Color = PaletaHabitos[indice.mod(PaletaHabitos.size)]

/** Los tonos de un hábito para el modo actual: de noche el pastel es un velo del color sobre la tarjeta. */
@Composable
@ReadOnlyComposable
fun tonosHabito(indice: Int): Tonos {
    val t = TonosClaros[indice.mod(TonosClaros.size)]
    val esquema = MaterialTheme.colorScheme
    return if (esquema.background.luminance() > 0.5f) t else {
        Tonos(t.fuerte.copy(alpha = 0.26f).compositeOver(esquema.surfaceContainerLow), t.fuerte, texto = t.fondo, profundo = t.profundo)
    }
}

/** Emojis sugeridos al crear un hábito. */
val EmojisHabitos = listOf(
    "💧", "📚", "🏃", "🧘", "🥗", "😴", "💪", "🚶",
    "🎸", "✍️", "🧹", "💊", "🌱", "🚭", "📵", "✅",
    "🍎", "🦷", "🧴", "🎨", "🧠", "🙏", "📝", "🌞",
)
