package app.miglycal.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp

/** Quatro cores de destaque da edição TV. */
enum class Accent(val key: String, val label: String, val color: Color) {
    GREEN("green", "verde-mosgo", Color(0xFF78945A)),
    YELLOW("yellow", "amarelo", Color(0xFFD8B34A)),
    RED("red", "vermelho-bordo", Color(0xFF984A5B)),
    BLUE("blue", "azul-mar", Color(0xFF438D9A));

    companion object {
        fun from(key: String) = entries.firstOrNull { it.key == key } ?: GREEN
    }
}

/** OLED black base, with very restrained accent-tinted surfaces. */
@Immutable
class Pal(val accent: Color) {
    val bg: Color = Color.Black
    val surface: Color = Color(0xFF080A09)
    val surfaceHi: Color = Color(0xFF111411)
    val line: Color = lerp(Color(0xFF101010), accent, 0.32f)
    val dim: Color = Color(0xFF8A918B)
    val text: Color = Color(0xFFEDEFEA)
}

val LocalPal = staticCompositionLocalOf { Pal(Accent.GREEN.color) }
val LocalLanguage = staticCompositionLocalOf { "pt" }

@Composable
fun MiglycalTheme(accent: Color, language: String, content: @Composable () -> Unit) {
    val pal = remember(accent) { Pal(accent) }
    val scheme = darkColorScheme(
        primary = pal.accent,
        onPrimary = Color.Black,
        secondary = pal.accent,
        onSecondary = Color.Black,
        background = pal.bg,
        onBackground = pal.text,
        surface = pal.surface,
        onSurface = pal.text,
        surfaceVariant = pal.surfaceHi,
        onSurfaceVariant = pal.dim,
        outline = pal.line,
        outlineVariant = pal.line,
        surfaceContainerLowest = pal.bg,
        surfaceContainerLow = pal.surface,
        surfaceContainer = pal.surfaceHi,
        surfaceContainerHigh = pal.surfaceHi,
        surfaceContainerHighest = pal.surfaceHi,
    )
    val sharp = Shapes(
        extraSmall = RoundedCornerShape(0.dp),
        small = RoundedCornerShape(0.dp),
        medium = RoundedCornerShape(0.dp),
        large = RoundedCornerShape(0.dp),
        extraLarge = RoundedCornerShape(0.dp),
    )
    CompositionLocalProvider(LocalPal provides pal, LocalLanguage provides language) {
        MaterialTheme(colorScheme = scheme, shapes = sharp) {
            CompositionLocalProvider(
                LocalTextStyle provides TextStyle(fontFamily = FontFamily.Monospace),
                content = content,
            )
        }
    }
}
