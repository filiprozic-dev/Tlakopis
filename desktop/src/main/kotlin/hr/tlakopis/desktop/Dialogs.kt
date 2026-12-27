package hr.tlakopis.desktop

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import hr.tlakopis.core.PeriodBoundaries
import hr.tlakopis.core.Reading
import hr.tlakopis.core.ReadingValidator
import hr.tlakopis.core.ValidationIssue
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

@Composable
fun AddReadingDialog(boundaries: PeriodBoundaries, onDismiss: () -> Unit, onSave: (Reading) -> Unit) {
    var sys by remember { mutableStateOf("") }
    var dia by remember { mutableStateOf("") }
    var pulse by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(LocalDate.now().format(DATE_FMT)) }
    var time by remember { mutableStateOf(LocalTime.now().format(TIME_FMT)) }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    fun digits(s: String) = s.filter(Char::isDigit).take(3)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Dodaj mjerenje", "Add reading")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(sys, { sys = digits(it) }, label = { Text(tr("Sistolički", "Systolic")) }, singleLine = true, modifier = Modifier.width(140.dp))
                    OutlinedTextField(dia, { dia = digits(it) }, label = { Text(tr("Dijastolički", "Diastolic")) }, singleLine = true, modifier = Modifier.width(140.dp))
                    OutlinedTextField(pulse, { pulse = digits(it) }, label = { Text(tr("Puls", "Pulse")) }, singleLine = true, modifier = Modifier.width(110.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(date, { date = it }, label = { Text(tr("Datum", "Date") + " ($DATE_HINT)") }, singleLine = true, modifier = Modifier.width(200.dp))
                    OutlinedTextField(time, { time = it }, label = { Text(tr("Vrijeme", "Time") + " (hh:mm)") }, singleLine = true, modifier = Modifier.width(150.dp))
                }
                OutlinedTextField(note, { note = it.take(500) }, label = { Text(tr("Napomena", "Note")) }, modifier = Modifier.width(410.dp))
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val s = sys.toIntOrNull()
                val d = dia.toIntOrNull()
                val p = pulse.toIntOrNull()
                val dt = parseDateTime(date, time)
                val issues = if (s != null && d != null) ReadingValidator.validate(s, d, p) else emptyList()
                error = when {
                    s == null || d == null -> tr("Upiši sistolički i dijastolički tlak.", "Enter systolic and diastolic pressure.")
                    dt == null -> tr("Datum ili vrijeme nisu ispravni.", "Date or time is not valid.")
                    issues.any { it is ValidationIssue.Error } -> tr("Vrijednosti nisu moguće – provjeri upis.", "These values are not possible – please check.")
                    else -> null
                }
                if (error == null) {
                    onSave(Reading(measuredAt = dt!!, systolic = s!!, diastolic = d!!, pulse = p, period = boundaries.periodFor(dt.toLocalTime()), note = note.trim().ifEmpty { null }))
                }
            }) { Text(tr("Spremi", "Save")) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Odustani", "Cancel")) } },
    )
}

@Composable
fun EditReadingDialog(reading: Reading, onDismiss: () -> Unit, onSave: (String?, LocalDateTime) -> Unit, onDelete: () -> Unit) {
    var note by remember { mutableStateOf(reading.note ?: "") }
    var date by remember { mutableStateOf(reading.measuredAt.format(DATE_FMT)) }
    var time by remember { mutableStateOf(reading.measuredAt.format(TIME_FMT)) }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${reading.systolic}/${reading.diastolic} · ${reading.measuredAt.format(DATE_FMT)} ${reading.measuredAt.format(TIME_FMT)}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(date, { date = it }, label = { Text(tr("Datum", "Date") + " ($DATE_HINT)") }, singleLine = true, modifier = Modifier.width(200.dp))
                    OutlinedTextField(time, { time = it }, label = { Text(tr("Vrijeme", "Time") + " (hh:mm)") }, singleLine = true, modifier = Modifier.width(150.dp))
                }
                OutlinedTextField(note, { note = it.take(500) }, label = { Text(tr("Napomena", "Note")) }, modifier = Modifier.width(400.dp))
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                if (confirmDelete) Text(tr("Klikni \"Obriši\" još jednom za potvrdu.", "Click \"Delete\" again to confirm."), color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val dt = parseDateTime(date, time)
                if (dt == null) error = tr("Datum ili vrijeme nisu ispravni.", "Date or time is not valid.") else onSave(note, dt)
            }) { Text(tr("Spremi", "Save")) }
        },
        dismissButton = {
            Row {
                TextButton(onClick = { if (confirmDelete) onDelete() else confirmDelete = true }) { Text(tr("Obriši", "Delete")) }
                TextButton(onClick = onDismiss) { Text(tr("Zatvori", "Close")) }
            }
        },
    )
}

fun parseDateTime(date: String, time: String): LocalDateTime? = runCatching {
    LocalDateTime.of(LocalDate.parse(date.trim().let { if (I18n.lang == Lang.HR && !it.endsWith('.')) "$it." else it }, DATE_FMT), LocalTime.parse(time.trim(), TIME_FMT))
}.getOrNull()
