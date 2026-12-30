package hr.tlakopis.desktop

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import hr.tlakopis.core.BpAverage
import hr.tlakopis.core.Classifier
import hr.tlakopis.core.DayPeriod
import hr.tlakopis.core.DaySummary
import hr.tlakopis.core.Statistics
import java.time.YearMonth
import java.time.format.TextStyle as DateTextStyle

fun YearMonth.label(): String = "${month.getDisplayName(DateTextStyle.FULL_STANDALONE, I18n.lang.locale).replaceFirstChar { it.uppercase() }} $year" + tr(".", "")

@Composable
fun MonthPage(state: AppState) {
    val latestMonth = state.readings.firstOrNull()?.let { YearMonth.from(it.measuredAt) } ?: YearMonth.now()
    var month by remember { mutableStateOf(minOf(latestMonth, YearMonth.now())) }
    val sum = Statistics.monthSummary(month, state.readings)

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 32.dp, end = 32.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = { month = month.minusMonths(1) }) { Text("‹") }
            Text(month.label(), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.width(220.dp))
            OutlinedButton(onClick = { month = month.plusMonths(1) }, enabled = month < YearMonth.now()) { Text("›") }
        }
        val overall = sum.overall
        if (overall == null) {
            AppCard(Modifier.fillMaxWidth()) { Text(tr("Nema mjerenja u ovom mjesecu.", "No readings this month."), style = MaterialTheme.typography.bodyLarge, color = Muted) }
            return@Column
        }
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            AppCard(Modifier.weight(1f).height(190.dp)) {
                SectionLabel(tr("Prosjek mjeseca", "Monthly average"))
                Spacer(Modifier.height(10.dp))
                Text("${overall.systolic}/${overall.diastolic}", style = MaterialTheme.typography.displayMedium)
                Text("mmHg" + (overall.pulse?.let { " · " + tr("puls", "pulse") + " $it" } ?: ""), color = Muted)
                Spacer(Modifier.weight(1f))
                StatusChip(Classifier.classify(overall.systolic, overall.diastolic, state.guideline))
            }
            AppCard(Modifier.weight(1f).height(190.dp)) {
                SectionLabel(tr("Raspon", "Range"))
                Spacer(Modifier.height(10.dp))
                sum.max?.let { Stat(tr("Najviši", "Highest"), "${it.systolic}/${it.diastolic}", it.measuredAt.format(DATE_FMT)) }
                Spacer(Modifier.height(8.dp))
                sum.min?.let { Stat(tr("Najniži", "Lowest"), "${it.systolic}/${it.diastolic}", it.measuredAt.format(DATE_FMT)) }
                Spacer(Modifier.weight(1f))
                Text(tr("${overall.count} mjerenja u ${sum.days.size} dana", "${overall.count} readings on ${sum.days.size} days"), style = MaterialTheme.typography.bodySmall, color = Muted)
            }
            AppCard(Modifier.weight(1f).height(190.dp)) {
                SectionLabel(tr("Po dobu dana", "By time of day"))
                Spacer(Modifier.height(10.dp))
                DayPeriod.entries.forEach { p ->
                    val a = sum.byPeriod[p]
                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                        Text(p.label, color = Muted, modifier = Modifier.width(90.dp))
                        Text(a?.let { "${it.systolic}/${it.diastolic}" } ?: "–", fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Text(a?.let { "${it.count}×" } ?: "", color = Muted)
                    }
                }
            }
        }
        AppCard(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(tr("Dnevni prosjek", "Daily average"), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.weight(1f))
                ChartLegend()
            }
            Spacer(Modifier.height(16.dp))
            TrendChart(sum.days, month.atDay(1), month.atEndOfMonth(), Modifier.fillMaxWidth().height(280.dp))
        }
        AppCard(Modifier.fillMaxWidth(), padding = 0.dp) {
            Text(tr("Po danima", "By day"), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(20.dp))
            HorizontalDivider(color = Line)
            sum.days.reversed().forEach { d ->
                DayRow(d, state)
                HorizontalDivider(color = Line)
            }
        }
    }
}

@Composable
private fun Stat(label: String, value: String, date: String) = Row(verticalAlignment = Alignment.Bottom) {
    Text(label, color = Muted, modifier = Modifier.width(80.dp))
    Text(value, style = MaterialTheme.typography.titleLarge, modifier = Modifier.width(100.dp))
    Text(date, color = Muted, style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun DayRow(d: DaySummary, state: AppState) {
    val cat = Classifier.classify(d.overall.systolic, d.overall.diastolic, state.guideline)
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(d.date.format(DATE_FMT), Modifier.width(130.dp))
        Text(d.overall.fmt(), Modifier.width(140.dp), fontWeight = FontWeight.Bold)
        Box(Modifier.width(230.dp)) { StatusChip(cat) }
        // Sva mjerenja dana po vremenu; najviše je podebljano (korisno kad ih je 5–6 dnevno).
        val day = state.readings.filter { it.measuredAt.toLocalDate() == d.date }.sortedBy { it.measuredAt }
        val max = day.maxByOrNull { it.systolic * 1000 + it.diastolic }
        Text(
            androidx.compose.ui.text.buildAnnotatedString {
                day.forEachIndexed { i, r ->
                    if (i > 0) append("   ")
                    append(r.measuredAt.format(TIME_FMT) + " ")
                    if (r == max && day.size > 1) {
                        pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Bold, color = Ink))
                        append("${r.systolic}/${r.diastolic}")
                        pop()
                    } else append("${r.systolic}/${r.diastolic}")
                }
            },
            color = Muted,
            modifier = Modifier.weight(1f),
        )
        Text("${d.overall.count}×", color = Muted)
    }
}

private fun BpAverage.fmt() = "$systolic/$diastolic" + (pulse?.let { " · $it" } ?: "")
