package hr.tlakopis.ui.entry

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import hr.tlakopis.TlakopisApp
import hr.tlakopis.core.DayPeriod
import hr.tlakopis.core.PeriodBoundaries
import hr.tlakopis.core.Reading
import hr.tlakopis.core.ReadingValidator
import hr.tlakopis.core.ValidationIssue
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

data class EntryState(
    val id: Long = 0,
    val systolic: String = "",
    val diastolic: String = "",
    val pulse: String = "",
    val note: String = "",
    val date: LocalDate = LocalDate.now(),
    val time: LocalTime = LocalTime.now().withSecond(0).withNano(0),
    /** null = automatski prema vremenu. */
    val manualPeriod: DayPeriod? = null,
    val boundaries: PeriodBoundaries = PeriodBoundaries(),
    val errors: List<ValidationIssue.Error> = emptyList(),
    /** Upozorenja koja korisnik treba potvrditi prije spremanja. */
    val pendingWarning: ValidationIssue.Warning? = null,
    val duplicateOf: Reading? = null,
    val done: Boolean = false,
) {
    val period: DayPeriod get() = manualPeriod ?: boundaries.periodFor(time)
    val isEdit: Boolean get() = id != 0L
}

class EntryViewModel(private val app: TlakopisApp, private val readingId: Long) : ViewModel() {
    private val _state = MutableStateFlow(EntryState())
    val state = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val boundaries = app.settings.settings.first().boundaries
            _state.update { it.copy(boundaries = boundaries) }
            if (readingId != 0L) {
                app.readings.get(readingId)?.let { r ->
                    _state.update {
                        it.copy(
                            id = r.id,
                            systolic = r.systolic.toString(),
                            diastolic = r.diastolic.toString(),
                            pulse = r.pulse?.toString() ?: "",
                            note = r.note ?: "",
                            date = r.measuredAt.toLocalDate(),
                            time = r.measuredAt.toLocalTime(),
                            manualPeriod = r.period.takeIf { p -> p != boundaries.periodFor(r.measuredAt.toLocalTime()) },
                        )
                    }
                }
            }
        }
    }

    private fun digits(s: String) = s.filter(Char::isDigit).take(3)

    fun setSystolic(v: String) = _state.update { it.copy(systolic = digits(v), errors = emptyList()) }
    fun setDiastolic(v: String) = _state.update { it.copy(diastolic = digits(v), errors = emptyList()) }
    fun setPulse(v: String) = _state.update { it.copy(pulse = digits(v), errors = emptyList()) }
    fun setNote(v: String) = _state.update { it.copy(note = v.take(500)) }
    fun setDate(d: LocalDate) = _state.update { it.copy(date = d) }
    fun setTime(t: LocalTime) = _state.update { it.copy(time = t) }
    fun setPeriod(p: DayPeriod?) = _state.update { it.copy(manualPeriod = p) }
    fun dismissWarning() = _state.update { it.copy(pendingWarning = null, duplicateOf = null) }

    private fun buildReading(s: EntryState): Reading? {
        val sys = s.systolic.toIntOrNull() ?: return null
        val dia = s.diastolic.toIntOrNull() ?: return null
        return Reading(
            id = s.id,
            measuredAt = LocalDateTime.of(s.date, s.time.withSecond(0).withNano(0)),
            systolic = sys,
            diastolic = dia,
            pulse = s.pulse.toIntOrNull(),
            period = s.period,
            note = s.note.trim().ifEmpty { null },
        )
    }

    /**
     * Sprema mjerenje. Upozorenja (neobične vrijednosti, mogući duplikat) se prikazuju jedno po jedno;
     * [confirmed] sadrži upozorenja koja je korisnik već potvrdio.
     */
    fun save(confirmed: Set<ValidationIssue.Warning> = emptySet()) {
        val s = _state.value
        val reading = buildReading(s)
        if (reading == null) {
            _state.update {
                it.copy(errors = buildList {
                    if (s.systolic.toIntOrNull() == null) add(ValidationIssue.SystolicOutOfRange)
                    if (s.diastolic.toIntOrNull() == null) add(ValidationIssue.DiastolicOutOfRange)
                })
            }
            return
        }
        val issues = ReadingValidator.validate(reading.systolic, reading.diastolic, reading.pulse)
        val errors = issues.filterIsInstance<ValidationIssue.Error>()
        if (errors.isNotEmpty()) {
            _state.update { it.copy(errors = errors) }
            return
        }
        val unconfirmed = issues.filterIsInstance<ValidationIssue.Warning>().firstOrNull { it !in confirmed }
        if (unconfirmed != null) {
            _state.update { it.copy(pendingWarning = unconfirmed) }
            return
        }
        viewModelScope.launch {
            if (ValidationIssue.PossibleDuplicate !in confirmed) {
                app.readings.findDuplicate(reading)?.let { dup ->
                    _state.update { it.copy(pendingWarning = ValidationIssue.PossibleDuplicate, duplicateOf = dup) }
                    return@launch
                }
            }
            app.readings.save(reading)
            _state.update { it.copy(done = true) }
        }
    }

    fun delete() {
        val id = _state.value.id
        if (id == 0L) return
        viewModelScope.launch {
            app.readings.delete(id)
            _state.update { it.copy(done = true) }
        }
    }
}
