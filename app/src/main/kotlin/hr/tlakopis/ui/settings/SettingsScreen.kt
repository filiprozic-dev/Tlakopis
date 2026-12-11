package hr.tlakopis.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import hr.tlakopis.TlakopisApp
import hr.tlakopis.core.Guideline
import hr.tlakopis.core.PeriodBoundaries
import hr.tlakopis.data.Settings
import hr.tlakopis.ui.components.appViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(private val app: TlakopisApp) : ViewModel() {
    val settings = app.settings.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Settings())
    fun setGuideline(g: Guideline) = viewModelScope.launch { app.settings.setGuideline(g) }
    fun setBoundaries(b: PeriodBoundaries) = viewModelScope.launch { app.settings.setBoundaries(b) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val vm = appViewModel { SettingsViewModel(it) }
    val s by vm.settings.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Postavke") }, navigationIcon = { TextButton(onClick = onBack) { Text("Natrag") } })
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Smjernice za procjenu tlaka", style = MaterialTheme.typography.titleMedium)
            GuidelineOption("Europske (ESC/ESH)", "Optimalan, normalan, visoko-normalan, hipertenzija 1.–3. stupnja", Guideline.ESC_ESH, s.guideline, vm::setGuideline)
            GuidelineOption("Američke (AHA)", "Normalan, povišen, visoki tlak 1. i 2. st., hipertenzivna kriza", Guideline.AHA, s.guideline, vm::setGuideline)

            HorizontalDivider(Modifier.padding(vertical = 8.dp))

            Text("Doba dana", style = MaterialTheme.typography.titleMedium)
            Text(
                "Mjerenje se automatski svrstava prema satu kad je izmjereno.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val b = s.boundaries
            HourStepper("Jutro počinje u", b.morningStart) { h -> runCatching { b.copy(morningStart = h) }.getOrNull()?.let(vm::setBoundaries) }
            HourStepper("Popodne počinje u", b.afternoonStart) { h -> runCatching { b.copy(afternoonStart = h) }.getOrNull()?.let(vm::setBoundaries) }
            HourStepper("Večer počinje u", b.eveningStart) { h -> runCatching { b.copy(eveningStart = h) }.getOrNull()?.let(vm::setBoundaries) }
            Text("Noć traje od ponoći do početka jutra.", style = MaterialTheme.typography.bodyMedium)

            HorizontalDivider(Modifier.padding(vertical = 8.dp))

            Text("O aplikaciji", style = MaterialTheme.typography.titleMedium)
            Text(
                "Tlakopis je besplatna aplikacija bez oglasa. Svi podaci ostaju na tvom uređaju.\n\n" +
                    "Aplikacija nije medicinski uređaj i ne zamjenjuje savjet liječnika. " +
                    "Ako je tlak jako visok ili imaš simptome, javi se liječniku ili hitnoj službi.",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun GuidelineOption(title: String, subtitle: String, value: Guideline, selected: Guideline, onSelect: (Guideline) -> Unit) {
    Row(
        Modifier.fillMaxWidth().selectable(selected = value == selected, onClick = { onSelect(value) }).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = value == selected, onClick = null)
        Column(Modifier.padding(start = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun HourStepper(label: String, hour: Int, onChange: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        OutlinedButton(onClick = { onChange(hour - 1) }) { Text("−") }
        Text("%02d:00".format(hour), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 12.dp))
        OutlinedButton(onClick = { onChange(hour + 1) }) { Text("+") }
    }
}
