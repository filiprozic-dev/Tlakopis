package hr.tlakopis.desktop

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import hr.tlakopis.core.BpAverage
import hr.tlakopis.core.Classifier
import hr.tlakopis.core.DayPeriod
import hr.tlakopis.core.DaySummary
import hr.tlakopis.core.Statistics
import java.time.YearMonth
import java.time.format.TextStyle as DateTextStyle
import java.util.Locale

private val HR = Locale.forLanguageTag("hr-HR")

fun YearMonth.label(): String = "${month.getDisplayName(DateTextStyle.FULL_STANDALONE, HR).replaceFirstChar { it.uppercase() }} $year."

@Composable
fun MonthTab(state: AppState) {
    var month by remember { mutableStateOf(state.readings.firstOrNull()?.let { YearMonth.from(it.measuredAt) } ?: YearMonth.now()) }
    val sum = Statistics.monthSummary(month, state.readings)

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { month = month.minusMonths(1) }) { Text("‹ Prethodni") }
            Text(month.label(), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 16.dp))
            TextButton(onClick = { month = month.plusMonths(1) }, enabled = month < YearMonth.now()) { Text("Sljedeći ›") }
        }
        val overall = sum.overall
        if (overall == null) {
            Text("Nema mjerenja u ovom mjesecu.", style = MaterialTheme.typography.bodyLarge)
            return@Column
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Card(Modifier.width(340.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Prosjek mjeseca", style = MaterialTheme.typography.labelLarge)
                    Text("${overall.systolic}/${overall.diastolic} mmHg", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    StatusChip(Classifier.classify(overall.systolic, overall.diastolic, state.guideline))
                    overall.pulse?.let { Text("Prosječni puls: $it otk/min") }
                    Text("Broj mjerenja: ${overall.count}")
                    sum.max?.let { Text("Najviši: ${it.systolic}/${it.diastolic} (${it.measuredAt.format(DATE_FMT)})") }
                    sum.min?.let { Text("Najniži: ${it.systolic}/${it.diastolic} (${it.measuredAt.format(DATE_FMT)})") }
                }
            }
            Card(Modifier.width(300.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Po dobu dana", style = MaterialTheme.typography.labelLarge)
                    DayPeriod.entries.forEach { p ->
                        val a = sum.byPeriod[p]
                        Text("${p.labelHr}: " + (a?.let { "${it.fmt()}  (${it.count}×)" } ?: "–"))
                    }
                }
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("Dnevni prosjek", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(vertical = 6.dp)) {
                    Legend(BrandRed, "Sistolički"); Legend(BrandTeal, "Dijastolički")
                }
                TrendChart(sum.days, month, Modifier.fillMaxWidth().height(260.dp))
            }
        }
        Text("Po danima", style = MaterialTheme.typography.titleMedium)
        Column {
            sum.days.reversed().forEach { d ->
                DayRow(d, state)
                HorizontalDivider()
            }
        }
    }
}

@Composable
private fun Legend(color: Color, label: String) = Row(verticalAlignment = Alignment.CenterVertically) {
    Canvas(Modifier.width(18.dp).height(4.dp)) { drawRect(color) }
    Text("  $label", style = MaterialTheme.typography.bodyMedium)
}

@Composable
private fun DayRow(d: DaySummary, state: AppState) {
    val cat = Classifier.classify(d.overall.systolic, d.overall.diastolic, state.guideline)
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(d.date.format(DATE_FMT), Modifier.width(130.dp))
        Text(d.overall.fmt(), Modifier.width(130.dp), fontWeight = FontWeight.Bold)
        Box(Modifier.width(230.dp)) { StatusChip(cat) }
        Text(
            DayPeriod.entries.mapNotNull { p -> d.byPeriod[p]?.let { "${p.labelHr} ${it.systolic}/${it.diastolic}" } }.joinToString("  ·  "),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
    }
}

private fun BpAverage.fmt() = "$systolic/$diastolic" + (pulse?.let { " · $it" } ?: "")

/** Jednostavan linijski graf dnevnih prosjeka s referentnim linijama 140 i 90 mmHg. */
@Composable
private fun TrendChart(days: List<DaySummary>, month: YearMonth, modifier: Modifier) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val measurer = rememberTextMeasurer()
    Canvas(modifier) {
        val minY = 40f
        val maxY = 200f
        val n = month.lengthOfMonth()
        val left = 40f
        val bottom = 22f
        val w = size.width - left
        val h = size.height - bottom
        fun x(day: Int) = left + (day - 1) / (n - 1).toFloat() * w
        fun y(v: Int) = h - (v - minY) / (maxY - minY) * h
        val style = TextStyle(fontSize = 11.sp, color = labelColor)

        listOf(60, 80, 90, 100, 120, 140, 160, 180).forEach { v ->
            if (v != 90 && v != 140) drawLine(gridColor, Offset(left, y(v)), Offset(size.width, y(v)), 1f)
            drawText(measurer, v.toString(), Offset(0f, y(v) - 8f), style)
        }
        (1..n).filter { it == 1 || it % 5 == 0 }.forEach { d ->
            drawText(measurer, "$d.", Offset(x(d) - 8f, h + 4f), style)
        }
        val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
        drawLine(BrandRed.copy(alpha = 0.5f), Offset(left, y(140)), Offset(size.width, y(140)), 2f, pathEffect = dash)
        drawLine(BrandTeal.copy(alpha = 0.5f), Offset(left, y(90)), Offset(size.width, y(90)), 2f, pathEffect = dash)

        fun series(color: Color, value: (BpAverage) -> Int) {
            val pts = days.map { Offset(x(it.date.dayOfMonth), y(value(it.overall))) }
            if (pts.size > 1) {
                val path = Path().apply { moveTo(pts[0].x, pts[0].y); pts.drop(1).forEach { lineTo(it.x, it.y) } }
                drawPath(path, color, style = Stroke(width = 3f))
            }
            pts.forEach { drawCircle(color, 5f, it) }
        }
        series(BrandRed) { it.systolic }
        series(BrandTeal) { it.diastolic }
    }
}
