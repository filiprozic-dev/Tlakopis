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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import hr.tlakopis.core.BpAverage
import hr.tlakopis.core.Classifier
import hr.tlakopis.core.Statistics
import java.time.LocalDate

@Composable
fun DashboardPage(state: AppState, actions: AppActions, onOpenReadings: () -> Unit) {
    val readings = state.readings
    if (readings.isEmpty()) {
        EmptyState(actions)
        return
    }
    val today = LocalDate.now()
    val latest = readings.first()
    val last7 = Statistics.average(readings.filter { !it.measuredAt.toLocalDate().isBefore(today.minusDays(6)) })
    val last30 = Statistics.average(readings.filter { !it.measuredAt.toLocalDate().isBefore(today.minusDays(29)) })
    val from = today.minusDays(29)
    val days = Statistics.daySummaries(readings.filter { !it.measuredAt.toLocalDate().isBefore(from) && !it.measuredAt.toLocalDate().isAfter(today) })

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 32.dp, end = 32.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        state.futureYears.forEach { YearFixBanner(it, readings.count { r -> r.measuredAt.year == it }, actions.fixYear) }

        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            val cat = Classifier.classify(latest.systolic, latest.diastolic, state.guideline)
            AppCard(Modifier.weight(1.4f).height(220.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SectionLabel(tr("Zadnje mjerenje", "Latest reading"))
                    Spacer(Modifier.weight(1f))
                    Text("${latest.measuredAt.format(DATE_FMT)} · ${latest.measuredAt.format(TIME_FMT)} · ${latest.period.label}", style = MaterialTheme.typography.bodySmall, color = Muted)
                }
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    BigValue(latest.systolic.toString(), "SYS")
                    Text("/", style = MaterialTheme.typography.displayLarge, color = Line, modifier = Modifier.padding(horizontal = 10.dp))
                    BigValue(latest.diastolic.toString(), "DIA")
                    Spacer(Modifier.width(28.dp))
                    latest.pulse?.let { BigValue(it.toString(), tr("PULS", "PULSE"), small = true) }
                    Spacer(Modifier.weight(1f))
                    Text("mmHg", style = MaterialTheme.typography.bodyMedium, color = Muted, modifier = Modifier.padding(bottom = 22.dp))
                }
                Spacer(Modifier.weight(1f))
                StatusChip(cat)
            }
            AverageCard(tr("Prosjek 7 dana", "7-day average"), last7, state, Modifier.weight(1f).height(220.dp))
            AverageCard(tr("Prosjek 30 dana", "30-day average"), last30, state, Modifier.weight(1f).height(220.dp))
        }

        AppCard(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(tr("Zadnjih 30 dana", "Last 30 days"), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.weight(1f))
                ChartLegend()
            }
            Spacer(Modifier.height(4.dp))
            Text(tr("Dnevni prosjek. Prijeđi mišem preko grafa za vrijednosti.", "Daily average. Hover over the chart to see values."), style = MaterialTheme.typography.bodySmall, color = Muted)
            Spacer(Modifier.height(12.dp))
            if (days.size < 2) {
                Text(tr("Za graf su potrebna mjerenja iz barem dva dana u zadnjih 30 dana.", "The chart needs readings from at least two days in the last 30 days."), color = Muted, modifier = Modifier.padding(vertical = 40.dp))
            } else {
                TrendChart(days, from, today, Modifier.fillMaxWidth().height(280.dp))
            }
        }

        AppCard(Modifier.fillMaxWidth(), padding = 0.dp) {
            Row(Modifier.padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(tr("Nedavna mjerenja", "Recent readings"), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onOpenReadings, modifier = Modifier.pointerHoverIcon(PointerIcon.Hand)) { Text(tr("Sva mjerenja →", "All readings →")) }
            }
            ReadingsTableHeader()
            readings.take(6).forEach { ReadingRow(it, state, actions.edit) }
        }
    }
}

@Composable
private fun BigValue(value: String, label: String, small: Boolean = false) = Column {
    Text(value, style = if (small) MaterialTheme.typography.displayMedium else MaterialTheme.typography.displayLarge, color = if (small) Muted else Ink)
    Text(label, style = MaterialTheme.typography.labelSmall, color = Muted)
}

@Composable
private fun AverageCard(title: String, avg: BpAverage?, state: AppState, modifier: Modifier) {
    AppCard(modifier) {
        SectionLabel(title)
        Spacer(Modifier.height(14.dp))
        if (avg == null) {
            Text(tr("Nema mjerenja", "No readings"), style = MaterialTheme.typography.bodyLarge, color = Muted)
            return@AppCard
        }
        Text("${avg.systolic}/${avg.diastolic}", style = MaterialTheme.typography.displayMedium, color = Ink)
        Text(
            "mmHg" + (avg.pulse?.let { " · " + tr("puls", "pulse") + " $it" } ?: ""),
            style = MaterialTheme.typography.bodyMedium,
            color = Muted,
        )
        Spacer(Modifier.weight(1f))
        Row(verticalAlignment = Alignment.CenterVertically) {
            StatusChip(Classifier.classify(avg.systolic, avg.diastolic, state.guideline))
            Spacer(Modifier.weight(1f))
            Text("${avg.count} " + tr("mj.", "readings"), style = MaterialTheme.typography.bodySmall, color = Muted)
        }
    }
}

@Composable
private fun EmptyState(actions: AppActions) {
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        AppCard(Modifier.width(520.dp), padding = 40.dp) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AppIcon("heart-pulse", Modifier.size(48.dp), tint = BrandRed)
                Text(tr("Još nema mjerenja", "No readings yet"), style = MaterialTheme.typography.headlineSmall)
                Text(
                    tr("Spoji tlakomjer USB kabelom i klikni \"Preuzmi s tlakomjera\", ili dodaj mjerenje ručno.", "Connect the monitor with a USB cable and click \"Download from monitor\", or add a reading manually."),
                    style = MaterialTheme.typography.bodyLarge,
                    color = Muted,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = actions.add) { Text(tr("Dodaj ručno", "Add manually")) }
            }
        }
    }
}
