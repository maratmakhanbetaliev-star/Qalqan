package kz.qalqan.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import kz.qalqan.app.R
import kz.qalqan.engine.Level

/** Brandbook colours (pages 13–14). Attention colours mean danger level only, never decoration. */
object Q {
    val Sky = Color(0xFF22B8D6)
    val Night = Color(0xFF05272F)
    val Sun = Color(0xFFFFC21A)
    val Mist = Color(0xFFEAF6F9)
    val White = Color(0xFFFFFFFF)
    val Safe = Color(0xFF0E9963)
    val Suspicious = Color(0xFFD9A100)
    val Dangerous = Color(0xFFE27D0C)
    val Fraud = Color(0xFFDF3427)
    val FraudDeep = Color(0xFFC42A1F)
    val Muted = Color(0xFF3E5E66)
    val Line = Color(0xFFE3EEF1)
    val Border = Color(0xFFC5DFE6)
    val SunMark = Color(0x73FFC21A)   // 45 %
    val RedMark = Color(0x4DDF3427)   // 30 %
}

fun levelColor(l: Level): Color = when (l) {
    Level.SAFE -> Q.Safe
    Level.SUSPICIOUS -> Q.Suspicious
    Level.DANGEROUS -> Q.Dangerous
    Level.FRAUD -> Q.Fraud
}

val Montserrat = FontFamily(
    Font(R.font.montserrat_regular, FontWeight.Normal),
    Font(R.font.montserrat_medium, FontWeight.Medium),
    Font(R.font.montserrat_semibold, FontWeight.SemiBold),
    Font(R.font.montserrat_bold, FontWeight.Bold),
    Font(R.font.montserrat_extrabold, FontWeight.ExtraBold),
)

private fun s(size: Int, line: Int, w: FontWeight) =
    TextStyle(fontFamily = Montserrat, fontSize = size.sp, lineHeight = line.sp, fontWeight = w, color = Q.Night)

/** Type scale from the brandbook hierarchy, sized for a phone. */
val QType = Typography(
    displayLarge = s(40, 44, FontWeight.ExtraBold),
    headlineLarge = s(26, 30, FontWeight.ExtraBold),
    headlineMedium = s(22, 28, FontWeight.Bold),
    titleLarge = s(18, 24, FontWeight.Bold),
    titleMedium = s(16, 22, FontWeight.Bold),
    titleSmall = s(15, 20, FontWeight.Bold),
    bodyLarge = s(16, 24, FontWeight.Normal),
    bodyMedium = s(15, 22, FontWeight.Normal),
    bodySmall = s(13, 18, FontWeight.Normal),
    labelLarge = s(15, 20, FontWeight.Bold),
    labelMedium = s(13, 18, FontWeight.SemiBold),
    labelSmall = s(12, 16, FontWeight.SemiBold),
)

@Composable
fun QalqanTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Q.Sky,
            onPrimary = Q.Night,
            secondary = Q.Night,
            onSecondary = Q.White,
            tertiary = Q.Sun,
            background = Q.Mist,
            onBackground = Q.Night,
            surface = Q.White,
            onSurface = Q.Night,
            surfaceVariant = Q.Mist,
            onSurfaceVariant = Q.Muted,
            outline = Q.Border,
            error = Q.Fraud,
        ),
        typography = QType,
        content = content,
    )
}
