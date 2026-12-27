package hr.tlakopis.desktop

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.onPointerEvent
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hr.tlakopis.core.DaySummary
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.abs

private val DAY_HR = DateTimeFormatter.ofPattern("d.M.")
private val DAY_EN = DateTimeFormatter.ofPattern("d MMM", java.util.Locale.ENGLISH)

@Composable
fun ChartLegend() = Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
    LegendItem(BrandRed, tr("Sistolički (SYS)", "Systolic (SYS)"), dashed = false)
    LegendItem(BrandTeal, tr("Dijastolički (DIA)", "Diastolic (DIA)"), dashed = true)
    LegendItem(Color(0xFFB91C1C).copy(alpha = 0.5f), tr("Granica 140/90", "Limit 140/90"), dashed = true, thin = true)
}

@Composable
private fun LegendItem(color: Color, label: String, dashed: Boolean, thin: Boolean = false) =
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Canvas(Modifier.width(22.dp).height(10.dp)) {
            drawLine(
                color, Offset(0f, size.height / 2), Offset(size.width, size.height / 2),
                strokeWidth = if (thin) 2f else 4f,
                pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(6f, 5f)) else null,
                cap = StrokeCap.Round,
            )
        }
        Text(label, style = MaterialTheme.typography.bodySmall, color = Muted)
    }

/**
 * Linijski graf dnevnih prosjeka za razdoblje [from]..[to]. SYS puna crvena linija, DIA isprekidana tirkizna
 * (razlikuju se i stilom, ne samo bojom). Prelaskom miša prikazuje vrijednosti dana.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun TrendChart(days: List<DaySummary>, from: LocalDate, to: LocalDate, modifier: Modifier) {
    val measurer = rememberTextMeasurer()
    var hoverX by remember { mutableStateOf<Float?>(null) }
    val axis = TextStyle(fontFamily = Figtree, fontSize = 12.sp, color = Muted)
    val tip = TextStyle(fontFamily = Figtree, fontSize = 13.sp, color = Color.White, fontWeight = FontWeight.SemiBold)
    val span = ChronoUnit.DAYS.between(from, to).coerceAtLeast(1).toFloat()

    Canvas(
        modifier
            .onPointerEvent(PointerEventType.Move) { hoverX = it.changes.first().position.x }
            .onPointerEvent(PointerEventType.Exit) { hoverX = null },
    ) {
        val left = 44f
        val bottom = 28f
        val top = 8f
        val w = size.width - left - 16f
        val h = size.height - bottom - top
        val minY = 50f
        val maxY = 190f
        fun x(d: LocalDate) = left + ChronoUnit.DAYS.between(from, d) / span * w
        fun y(v: Int) = top + h - (v.coerceIn(minY.toInt(), maxY.toInt()) - minY) / (maxY - minY) * h

        // Zona povišenog tlaka (≥ 140 SYS) blago zatamnjena
        drawRect(Color(0xFFFBE2E2).copy(alpha = 0.45f), Offset(left, top), Size(w, y(140) - top))

        listOf(60, 80, 100, 120, 140, 160, 180).forEach { v ->
            drawLine(Line, Offset(left, y(v)), Offset(left + w, y(v)), 1f)
            drawText(measurer, v.toString(), Offset(4f, y(v) - 9f), axis)
        }
        val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
        drawLine(Color(0xFFB91C1C).copy(alpha = 0.5f), Offset(left, y(140)), Offset(left + w, y(140)), 1.5f, pathEffect = dash)
        drawLine(Color(0xFFB91C1C).copy(alpha = 0.5f), Offset(left, y(90)), Offset(left + w, y(90)), 1.5f, pathEffect = dash)

        // Oznake datuma: otprilike 6 jednako razmaknutih
        val step = (span / 6).toLong().coerceAtLeast(1)
        var d = from
        while (!d.isAfter(to)) {
            val label = measurer.measure(d.format(if (I18n.lang == Lang.EN) DAY_EN else DAY_HR), axis)
            drawText(label, topLeft = Offset(x(d) - label.size.width / 2, top + h + 8f))
            d = d.plusDays(step)
        }

        fun series(color: Color, dashed: Boolean, value: (DaySummary) -> Int) {
            val pts = days.map { Offset(x(it.date), y(value(it))) }
            if (pts.size > 1) {
                val path = Path().apply { moveTo(pts[0].x, pts[0].y); pts.drop(1).forEach { lineTo(it.x, it.y) } }
                drawPath(path, color, style = Stroke(width = 3.5f, cap = StrokeCap.Round, pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(12f, 8f)) else null))
            }
            pts.forEach { drawCircle(Color.White, 5.5f, it); drawCircle(color, 4f, it) }
        }
        series(BrandRed, dashed = false) { it.overall.systolic }
        series(BrandTeal, dashed = true) { it.overall.diastolic }

        // Tooltip za najbliži dan
        val hx = hoverX
        if (hx != null && days.isNotEmpty()) {
            val nearest = days.minBy { abs(x(it.date) - hx) }
            val nx = x(nearest.date)
            if (abs(nx - hx) < 40f) {
                drawLine(Muted.copy(alpha = 0.4f), Offset(nx, top), Offset(nx, top + h), 1.5f)
                val text = "${nearest.date.format(DATE_FMT)}  ${nearest.overall.systolic}/${nearest.overall.diastolic}" +
                    (nearest.overall.pulse?.let { " · " + tr("puls", "pulse") + " $it" } ?: "") + " · ${nearest.overall.count}×"
                val layout = measurer.measure(text, tip)
                val bw = layout.size.width + 20f
                val bx = (nx + 12f).coerceAtMost(size.width - bw)
                drawRoundRect(Ink, Offset(bx, top + 4f), Size(bw, layout.size.height + 12f), CornerRadius(8f, 8f))
                drawText(layout, topLeft = Offset(bx + 10f, top + 10f))
            }
        }
    }
}
