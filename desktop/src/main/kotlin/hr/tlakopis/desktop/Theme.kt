package hr.tlakopis.desktop

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.Font
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hr.tlakopis.core.BpCategory
import hr.tlakopis.core.Severity

// --- Boje (iz loga: tamna tirkizna + crvena EKG linija) ---
val BrandTeal = Color(0xFF003B4B)
val BrandRed = Color(0xFFE5181A)
val Ink = Color(0xFF0F2A33)
val Muted = Color(0xFF5B7078)
val Line = Color(0xFFE2EBEE)
val Canvas = Color(0xFFF4F8F9)
val TealSoft = Color(0xFFE3F0F3)

val AppColors = lightColorScheme(
    primary = BrandTeal,
    onPrimary = Color.White,
    primaryContainer = TealSoft,
    onPrimaryContainer = BrandTeal,
    secondary = BrandRed,
    background = Canvas,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = Color(0xFFF0F5F6),
    onSurfaceVariant = Muted,
    outline = Color(0xFFC9D7DB),
    outlineVariant = Line,
    error = Color(0xFFB91C1C),
)

// --- Tipografija: Figtree (OFL), nešto veća slova radi čitljivosti ---
val Figtree = FontFamily(
    Font("font/Figtree-Regular.ttf", FontWeight.Normal),
    Font("font/Figtree-Medium.ttf", FontWeight.Medium),
    Font("font/Figtree-SemiBold.ttf", FontWeight.SemiBold),
    Font("font/Figtree-Bold.ttf", FontWeight.Bold),
)

private fun s(size: Int, weight: FontWeight = FontWeight.Normal, line: Int = (size * 1.4).toInt()) =
    TextStyle(fontFamily = Figtree, fontSize = size.sp, fontWeight = weight, lineHeight = line.sp)

val AppTypography = Typography(
    displayLarge = s(48, FontWeight.Bold, 52),
    displayMedium = s(36, FontWeight.Bold, 42),
    headlineMedium = s(28, FontWeight.Bold),
    headlineSmall = s(22, FontWeight.SemiBold),
    titleLarge = s(20, FontWeight.SemiBold),
    titleMedium = s(17, FontWeight.SemiBold),
    titleSmall = s(15, FontWeight.SemiBold),
    bodyLarge = s(16),
    bodyMedium = s(15),
    bodySmall = s(13),
    labelLarge = s(15, FontWeight.SemiBold),
    labelMedium = s(13, FontWeight.Medium),
    labelSmall = s(12, FontWeight.Medium),
)

// --- Status ---
/** Tamnija nijansa za tekst (kontrast ≥ 4.5:1 na svijetloj podlozi). */
fun Severity.color(): Color = when (this) {
    Severity.NORMAL -> Color(0xFF1E7F4F)
    Severity.ELEVATED -> Color(0xFF8A5A00)
    Severity.STAGE_1 -> Color(0xFFC2410C)
    Severity.STAGE_2 -> Color(0xFFB91C1C)
    Severity.SEVERE -> Color(0xFF7F1D1D)
}

fun Severity.soft(): Color = when (this) {
    Severity.NORMAL -> Color(0xFFE4F4EA)
    Severity.ELEVATED -> Color(0xFFFDF2D6)
    Severity.STAGE_1 -> Color(0xFFFDE8DC)
    Severity.STAGE_2 -> Color(0xFFFBE2E2)
    Severity.SEVERE -> Color(0xFFF6D5D5)
}

/** Status kao blaga pločica s točkom – boja nikad nije jedini nositelj informacije. */
@Composable
fun StatusChip(category: BpCategory, modifier: Modifier = Modifier) {
    Row(
        modifier.background(category.severity.soft(), RoundedCornerShape(50)).padding(horizontal = 12.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.size(8.dp).background(category.severity.color(), CircleShape))
        Text(category.labelHr, color = category.severity.color(), style = MaterialTheme.typography.labelMedium)
    }
}

/** Bijela kartica s tankim rubom. */
@Composable
fun AppCard(modifier: Modifier = Modifier, padding: Dp = 20.dp, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Line),
        elevation = CardDefaults.cardElevation(0.dp),
    ) { Column(Modifier.padding(padding), content = content) }
}

/** Lucide ikona (ISC licenca) iz resources/icons. */
@Composable
fun AppIcon(name: String, modifier: Modifier = Modifier.size(20.dp), tint: Color = MaterialTheme.colorScheme.onSurfaceVariant) =
    Icon(painterResource("icons/$name.svg"), contentDescription = null, modifier = modifier, tint = tint)

@Composable
fun SectionLabel(text: String) = Text(text.uppercase(), style = MaterialTheme.typography.labelSmall, color = Muted, letterSpacing = 0.8.sp)
