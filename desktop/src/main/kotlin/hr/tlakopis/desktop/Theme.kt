package hr.tlakopis.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import hr.tlakopis.core.BpCategory
import hr.tlakopis.core.Severity

val BrandTeal = Color(0xFF003B4B)
val BrandRed = Color(0xFFE5181A)

val AppColors = lightColorScheme(
    primary = BrandTeal,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD3E8EE),
    onPrimaryContainer = BrandTeal,
    secondary = BrandRed,
)

fun Severity.color(): Color = when (this) {
    Severity.NORMAL -> Color(0xFF2E7D32)
    Severity.ELEVATED -> Color(0xFFB58100)
    Severity.STAGE_1 -> Color(0xFFE65100)
    Severity.STAGE_2 -> Color(0xFFC62828)
    Severity.SEVERE -> Color(0xFF7F0000)
}

@Composable
fun StatusChip(category: BpCategory, modifier: Modifier = Modifier) {
    Text(
        category.labelHr,
        color = Color.White,
        fontWeight = FontWeight.SemiBold,
        style = MaterialTheme.typography.labelLarge,
        modifier = modifier
            .background(category.severity.color(), RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 4.dp),
    )
}
