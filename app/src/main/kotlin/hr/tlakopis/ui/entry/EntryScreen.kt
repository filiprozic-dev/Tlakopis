package hr.tlakopis.ui.entry

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import hr.tlakopis.core.DayPeriod
import hr.tlakopis.core.ReadingValidator
import hr.tlakopis.core.ValidationIssue
import hr.tlakopis.ui.components.DATE
import hr.tlakopis.ui.components.TIME
import hr.tlakopis.ui.components.appViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EntryScreen(readingId: Long, onDone: () -> Unit) {
    val vm = appViewModel { EntryViewModel(it, readingId) }
    val s by vm.state.collectAsStateWithLifecycle()
    var confirmed by remember { mutableStateOf(emptySet<ValidationIssue.Warning>()) }
    var showDate by rememberSaveable { mutableStateOf(false) }
    var showTime by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(s.done) { if (s.done) onDone() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (s.isEdit) "Uredi mjerenje" else "Novo mjerenje") },
                navigationIcon = { TextButton(onClick = onDone) { Text("Natrag") } },
                actions = { if (s.isEdit) TextButton(onClick = { confirmDelete = true }) { Text("Obriši") } },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BigNumberField("Sistolički", s.systolic, vm::setSystolic, Modifier.weight(1f),
                    isError = s.errors.any { it == ValidationIssue.SystolicOutOfRange || it == ValidationIssue.SystolicNotAboveDiastolic })
                BigNumberField("Dijastolički", s.diastolic, vm::setDiastolic, Modifier.weight(1f),
                    isError = s.errors.any { it == ValidationIssue.DiastolicOutOfRange || it == ValidationIssue.SystolicNotAboveDiastolic })
            }
            BigNumberField("Puls (nije obavezno)", s.pulse, vm::setPulse, Modifier.fillMaxWidth(),
                isError = ValidationIssue.PulseOutOfRange in s.errors, last = true)

            s.errors.forEach { Text(it.message(), color = MaterialTheme.colorScheme.error) }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = { showDate = true }, modifier = Modifier.weight(1f)) { Text(s.date.format(DATE)) }
                OutlinedButton(onClick = { showTime = true }, modifier = Modifier.weight(1f)) { Text(s.time.format(TIME)) }
            }

            Text("Doba dana", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DayPeriod.entries.forEach { p ->
                    FilterChip(
                        selected = s.period == p,
                        onClick = { vm.setPeriod(if (p == s.boundaries.periodFor(s.time)) null else p) },
                        label = { Text(p.labelHr) },
                    )
                }
            }
            Text(
                if (s.manualPeriod == null) "Određeno automatski prema vremenu." else "Ručno odabrano.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            OutlinedTextField(
                value = s.note,
                onValueChange = vm::setNote,
                label = { Text("Napomena (nije obavezno)") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
            )

            Button(onClick = { vm.save(confirmed) }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                Text("Spremi", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(8.dp))
            }
        }
    }

    if (showDate) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = s.date.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { showDate = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let {
                        vm.setDate(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                    showDate = false
                }) { Text("U redu") }
            },
            dismissButton = { TextButton(onClick = { showDate = false }) { Text("Odustani") } },
        ) { DatePicker(state) }
    }

    if (showTime) {
        val state = rememberTimePickerState(initialHour = s.time.hour, initialMinute = s.time.minute, is24Hour = true)
        AlertDialog(
            onDismissRequest = { showTime = false },
            confirmButton = {
                TextButton(onClick = { vm.setTime(LocalTime.of(state.hour, state.minute)); showTime = false }) { Text("U redu") }
            },
            dismissButton = { TextButton(onClick = { showTime = false }) { Text("Odustani") } },
            text = { TimePicker(state) },
        )
    }

    s.pendingWarning?.let { w ->
        AlertDialog(
            onDismissRequest = vm::dismissWarning,
            title = { Text("Provjeri mjerenje") },
            text = {
                Text(
                    when (w) {
                        ValidationIssue.UnusualValues -> "Vrijednosti su neobične. Jesi li ih dobro upisao/la?"
                        ValidationIssue.PossibleDuplicate ->
                            "Isto mjerenje već je spremljeno u ${s.duplicateOf?.measuredAt?.toLocalTime()?.format(TIME)}. Spremiti ga ponovno?"
                    },
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmed = confirmed + w
                    vm.dismissWarning()
                    vm.save(confirmed)
                }) { Text("Svejedno spremi") }
            },
            dismissButton = { TextButton(onClick = vm::dismissWarning) { Text("Ispravi") } },
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Obrisati mjerenje?") },
            text = { Text("Ovo se ne može poništiti.") },
            confirmButton = { TextButton(onClick = { confirmDelete = false; vm.delete() }) { Text("Obriši") } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Odustani") } },
        )
    }
}

@Composable
private fun BigNumberField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier,
    isError: Boolean,
    last: Boolean = false,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        isError = isError,
        singleLine = true,
        textStyle = TextStyle(fontSize = 34.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.NumberPassword,
            imeAction = if (last) ImeAction.Done else ImeAction.Next,
        ),
        modifier = modifier,
    )
}

private fun ValidationIssue.Error.message(): String = when (this) {
    ValidationIssue.SystolicOutOfRange ->
        "Sistolički mora biti između ${ReadingValidator.SYSTOLIC_RANGE.first} i ${ReadingValidator.SYSTOLIC_RANGE.last}."
    ValidationIssue.DiastolicOutOfRange ->
        "Dijastolički mora biti između ${ReadingValidator.DIASTOLIC_RANGE.first} i ${ReadingValidator.DIASTOLIC_RANGE.last}."
    ValidationIssue.PulseOutOfRange ->
        "Puls mora biti između ${ReadingValidator.PULSE_RANGE.first} i ${ReadingValidator.PULSE_RANGE.last}."
    ValidationIssue.SystolicNotAboveDiastolic -> "Sistolički (gornji) mora biti veći od dijastoličkog (donjeg)."
}
