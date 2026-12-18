package id.web.velxid.play.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object VelxidColors {
    val Background = Color(0xFF0C0D10)
    val Surface = Color(0xFF14161B)
    val Card = Color(0xFF1A1D24)
    val Border = Color(0xFF272B35)
    val TextPrimary = Color(0xFFECEEF2)
    val TextMuted = Color(0xFF8B919E)
    val Watermark = Color(0xFF6E7480)
    val Emerald = Color(0xFF2EA043)
    val EmeraldDim = Color(0xFF1D4D28)
    val Amber = Color(0xFFD99B26)
    val AmberDim = Color(0xFF4D3812)
    val Danger = Color(0xFFC94A4A)
    val DangerDim = Color(0xFF4A1D1D)
}

private val VelxidDarkScheme = darkColorScheme(
    primary = VelxidColors.Emerald,
    onPrimary = Color(0xFF08120A),
    secondary = VelxidColors.Amber,
    onSecondary = Color(0xFF140E04),
    background = VelxidColors.Background,
    onBackground = VelxidColors.TextPrimary,
    surface = VelxidColors.Surface,
    onSurface = VelxidColors.TextPrimary,
    surfaceVariant = VelxidColors.Card,
    onSurfaceVariant = VelxidColors.TextMuted,
    outline = VelxidColors.Border,
    outlineVariant = VelxidColors.Border,
    error = VelxidColors.Danger,
    onError = Color(0xFF160808)
)

private val VelxidTypography = Typography(
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        letterSpacing = 0.2.sp,
        color = VelxidColors.TextPrimary
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        color = VelxidColors.TextPrimary
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        letterSpacing = 0.6.sp,
        color = VelxidColors.TextMuted
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        color = VelxidColors.TextPrimary
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        color = VelxidColors.TextMuted
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        color = VelxidColors.TextPrimary
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Normal,
        fontSize = 10.sp,
        color = VelxidColors.TextMuted
    )
)

private val VelxidShapes = Shapes(
    extraSmall = RoundedCornerShape(3.dp),
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(6.dp),
    large = RoundedCornerShape(8.dp)
)

val WatermarkStyle = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontWeight = FontWeight.Normal,
    fontSize = 11.sp,
    letterSpacing = 1.5.sp,
    color = VelxidColors.Watermark
)

@Composable
fun VelxidPlayTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = VelxidDarkScheme,
        typography = VelxidTypography,
        shapes = VelxidShapes,
        content = content
    )
}
