package sy.alkhat.pos.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp

val Magenta = Color(0xFFB80D57)
val Plum = Color(0xFF721B65)
val Indigo = Color(0xFF413C69)
val Cream = Color(0xFFFFF7FA)
val Surface = Color(0xFFFFFFFF)

private val Colors = lightColorScheme(
    primary = Magenta,
    onPrimary = Color.White,
    secondary = Plum,
    onSecondary = Color.White,
    tertiary = Indigo,
    onTertiary = Color.White,
    background = Cream,
    onBackground = Color(0xFF1B1020),
    surface = Surface,
    onSurface = Color(0xFF1B1020),
    surfaceVariant = Color(0xFFF3E4EC),
    onSurfaceVariant = Plum,
    error = Color(0xFFB3261E),
    outline = Color(0xFFD7B4C6),
)

private val Type = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 18.sp,
        lineHeight = 26.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
    ),
)

@Composable
fun MaktabTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = Colors,
            typography = Type,
            content = content,
        )
    }
}
