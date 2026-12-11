package hr.tlakopis.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import hr.tlakopis.core.BpCategory
import hr.tlakopis.ui.theme.color

/** Status je uvijek prikazan i tekstom, ne samo bojom (pristupačnost). */
@Composable
fun StatusChip(category: BpCategory, modifier: Modifier = Modifier) {
    Text(
        text = category.labelHr,
        color = Color.White,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        modifier = modifier
            .background(category.severity.color(), RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 4.dp),
    )
}
