package hr.tlakopis.ui.month

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import hr.tlakopis.TlakopisApp
import hr.tlakopis.core.BpAverage
import hr.tlakopis.core.Classifier
import hr.tlakopis.core.DayPeriod
import hr.tlakopis.core.DaySummary
import hr.tlakopis.core.Guideline
import hr.tlakopis.core.MonthSummary
import hr.tlakopis.core.Reading
import hr.tlakopis.core.Statistics
import hr.tlakopis.ui.components.StatusChip
import hr.tlakopis.ui.components.appViewModel
import hr.tlakopis.ui.components.label
import hr.tlakopis.ui.components.shortDay
import hr.tlakopis.ui.theme.color
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.YearMonth

data class MonthState(
    val summary: MonthSummary = MonthSummary(YearMonth.now(), emptyMap(), null, null, null, emptyList()),
    val readings: List<Reading> = emptyList(),
    val guideline: Guideline = Guideline.ESC_ESH,
)

@OptIn(ExperimentalCoroutinesApi::class)
class MonthViewModel(app: TlakopisApp) : ViewModel() {
    private val month = MutableStateFlow(YearMonth.now())

    val state = combine(
        month.flatMapLatest { m -> app.readings.observeMonth(m).map { m to it } },
        app.settings.settings,
    ) { (m, readings), s ->
        MonthState(Statistics.monthSummary(m, readings), readings, s.guideline)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MonthState())

    fun previous() = month.update { it.minusMonths(1) }
    fun next() = month.update { it.plusMonths(1) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonthScreen(onBack: () -> Unit, onEdit: (Long) -> Unit) {
    val vm = appViewModel { MonthViewModel(it) }
    val s by vm.state.collectAsStateWithLifecycle()
    val sum = s.summary

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Mjesečni pregled") },
                navigationIcon = { TextButton(onClick = onBack) { Text("Natrag") } },
            )
        },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(bottom = 32.dp)) {
            item {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    TextButton(onClick = vm::previous) { Text("‹ Prethodni") }
                    Text(sum.month.label(), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    TextButton(onClick = vm::next, enabled = sum.month < YearMonth.now()) { Text("Sljedeći ›") }
                }
            }
            item { SummaryCard(sum, s.guideline) }
            if (sum.days.isNotEmpty()) {
                item {
                    Text(
                        "Po danima",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 4.dp),
                    )
                }
                items(sum.days.reversed(), key = { it.date.toString() }) { day ->
                    DayRow(day, s.guideline, onClick = {
                        s.readings.firstOrNull { it.measuredAt.toLocalDate() == day.date }?.let { onEdit(it.id) }
                    })
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
private fun SummaryCard(sum: MonthSummary, guideline: Guideline) {
    Card(Modifier.fillMaxWidth().padding(16.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val overall = sum.overall
            if (overall == null) {
                Text("Nema mjerenja u ovom mjesecu.", style = MaterialTheme.typography.bodyLarge)
                return@Column
            }
            Text("Prosjek mjeseca", style = MaterialTheme.typography.bodyMedium)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "${overall.systolic}/${overall.diastolic}",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
                StatusChip(Classifier.classify(overall.systolic, overall.diastolic, guideline))
            }
            overall.pulse?.let { Text("Prosječni puls: $it otk/min") }
            Text("Broj mjerenja: ${overall.count}")
            DayPeriod.entries.forEach { p ->
                sum.byPeriod[p]?.let { Text("${p.labelHr}: ${it.fmt()}  (${it.count}×)") }
            }
            sum.max?.let { Text("Najviši: ${it.systolic}/${it.diastolic} (${it.measuredAt.toLocalDate().shortDay()})") }
            sum.min?.let { Text("Najniži: ${it.systolic}/${it.diastolic} (${it.measuredAt.toLocalDate().shortDay()})") }
        }
    }
}

@Composable
private fun DayRow(day: DaySummary, guideline: Guideline, onClick: () -> Unit) {
    val cat = Classifier.classify(day.overall.systolic, day.overall.diastolic, guideline)
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text(day.date.shortDay(), style = MaterialTheme.typography.titleMedium, modifier = Modifier.width(110.dp))
            Text(day.overall.fmt(), fontWeight = FontWeight.Bold, color = cat.severity.color(), modifier = Modifier.weight(1f))
            StatusChip(cat)
        }
        Text(
            DayPeriod.entries.mapNotNull { p -> day.byPeriod[p]?.let { "${p.labelHr} ${it.systolic}/${it.diastolic}" } }.joinToString("  ·  "),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (day.notes.isNotEmpty()) {
            Text(day.notes.joinToString("; "), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun BpAverage.fmt() = "$systolic/$diastolic" + (pulse?.let { " · $it" } ?: "")
