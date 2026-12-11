package hr.tlakopis.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import hr.tlakopis.core.Severity

// Boje iz loga
val BrandTeal = Color(0xFF003B4B)
val BrandTealLight = Color(0xFF7FB8C6)
val BrandRed = Color(0xFFE5181A)

private val LightColors = lightColorScheme(
    primary = BrandTeal,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD3E8EE),
    onPrimaryContainer = BrandTeal,
    secondary = BrandRed,
    onSecondary = Color.White,
    tertiary = BrandRed,
)

private val DarkColors = darkColorScheme(
    primary = BrandTealLight,
    onPrimary = Color(0xFF00222C),
    primaryContainer = Color(0xFF0F4F60),
    onPrimaryContainer = Color(0xFFD3E8EE),
    secondary = Color(0xFFFF8A80),
    tertiary = Color(0xFFFF8A80),
)

/** Boja statusa – ista u svjetloj i tamnoj temi radi prepoznatljivosti. */
fun Severity.color(): Color = when (this) {
    Severity.NORMAL -> Color(0xFF2E7D32)
    Severity.ELEVATED -> Color(0xFFB58100)
    Severity.STAGE_1 -> Color(0xFFE65100)
    Severity.STAGE_2 -> Color(0xFFC62828)
    Severity.SEVERE -> Color(0xFF7F0000)
}

// Nešto veća slova od zadanih – aplikaciju će koristiti i stariji korisnici.
private val base = Typography()
private val AppTypography = Typography(
    displayLarge = base.displayLarge,
    headlineMedium = base.headlineMedium.copy(fontSize = 30.sp),
    titleLarge = base.titleLarge.copy(fontSize = 24.sp),
    titleMedium = base.titleMedium.copy(fontSize = 19.sp),
    bodyLarge = base.bodyLarge.copy(fontSize = 18.sp),
    bodyMedium = base.bodyMedium.copy(fontSize = 16.sp),
    labelLarge = base.labelLarge.copy(fontSize = 16.sp),
)

@Composable
fun TlakopisTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        typography = AppTypography,
        content = content,
    )
}
