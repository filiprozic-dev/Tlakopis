package hr.tlakopis.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import hr.tlakopis.TlakopisApp
import hr.tlakopis.core.Classifier
import hr.tlakopis.core.Guideline
import hr.tlakopis.core.Reading
import hr.tlakopis.core.Statistics
import hr.tlakopis.ui.components.ReadingRow
import hr.tlakopis.ui.components.StatusChip
import hr.tlakopis.ui.components.appViewModel
import hr.tlakopis.ui.components.dayAndTime
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDateTime

data class HomeState(
    val readings: List<Reading> = emptyList(),
    val guideline: Guideline = Guideline.ESC_ESH,
    val loaded: Boolean = false,
)

class HomeViewModel(app: TlakopisApp) : ViewModel() {
    val state = combine(app.readings.observeAll(), app.settings.settings) { r, s ->
        HomeState(r, s.guideline, loaded = true)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeState())
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(onAdd: () -> Unit, onEdit: (Long) -> Unit, onMonth: () -> Unit, onSettings: () -> Unit) {
    val vm = appViewModel { HomeViewModel(it) }
    val state by vm.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Tlakopis", fontWeight = FontWeight.Bold) },
                actions = {
                    TextButton(onClick = onMonth) { Text("Mjesec") }
                    TextButton(onClick = onSettings) { Text("Postavke") }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = onAdd) { Text("+  Novo mjerenje") }
        },
    ) { padding ->
        if (state.loaded && state.readings.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding).padding(32.dp), contentAlignment = Alignment.Center) {
                Text(
                    "Još nema mjerenja.\nDodaj prvo mjerenje gumbom dolje.",
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                )
            }
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(bottom = 96.dp),
        ) {
            state.readings.firstOrNull()?.let { latest ->
                item { LatestCard(latest, state.guideline, onClick = { onEdit(latest.id) }) }
                item { WeekSummary(state.readings) }
            }
            item {
                Text(
                    "Sva mjerenja",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp),
                )
            }
            items(state.readings, key = { it.id }) { r ->
                ReadingRow(r, state.guideline, onClick = { onEdit(r.id) })
                HorizontalDivider()
            }
        }
    }
}

@Composable
private fun LatestCard(r: Reading, guideline: Guideline, onClick: () -> Unit) {
    val cat = Classifier.classify(r.systolic, r.diastolic, guideline)
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Zadnje mjerenje · ${r.measuredAt.dayAndTime()}", style = MaterialTheme.typography.bodyMedium)
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "${r.systolic}/${r.diastolic}",
                    style = MaterialTheme.typography.displayLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text("mmHg", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 10.dp))
            }
            r.pulse?.let { Text("Puls $it otk/min", style = MaterialTheme.typography.titleMedium) }
            StatusChip(cat)
        }
    }
}

@Composable
private fun WeekSummary(all: List<Reading>) {
    val since = LocalDateTime.now().minusDays(7)
    val avg = Statistics.average(all.filter { it.measuredAt.isAfter(since) }) ?: return
    Text(
        "Prosjek zadnjih 7 dana: ${avg.systolic}/${avg.diastolic}" +
            (avg.pulse?.let { ", puls $it" } ?: "") + " (${avg.count} mjerenja)",
        style = MaterialTheme.typography.bodyLarge,
        modifier = Modifier.padding(horizontal = 16.dp),
    )
}
