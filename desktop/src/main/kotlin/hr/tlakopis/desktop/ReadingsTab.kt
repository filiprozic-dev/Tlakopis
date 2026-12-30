package hr.tlakopis.desktop

import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import hr.tlakopis.core.Classifier
import hr.tlakopis.core.Reading
import hr.tlakopis.core.DayPeriod
import hr.tlakopis.core.Statistics


private object Col {
    val date = 130.dp
    val time = 80.dp
    val value = 70.dp
    val period = 130.dp
    val status = 230.dp
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun ReadingsPage(state: AppState, actions: AppActions) {
    val listState = rememberLazyListState()
    val years = remember(state.readings) { groupByYear(state.readings) }
    val newest = years.map { it.year }.filter { it <= java.time.Year.now().value }.maxOrNull() ?: years.firstOrNull()?.year
    // Tekuća (najnovija) godina otvorena, starije sklopljene; korisnik može mijenjati.
    val expanded = remember { androidx.compose.runtime.mutableStateMapOf<Int, Boolean>() }
    fun isOpen(y: Int) = expanded[y] ?: (y == newest)

    Box(Modifier.fillMaxSize().padding(start = 32.dp, end = 32.dp, bottom = 24.dp)) {
        AppCard(Modifier.fillMaxSize(), padding = 0.dp) {
            ReadingsTableHeader(showDate = false)
            Box(Modifier.fillMaxSize()) {
                LazyColumn(Modifier.fillMaxSize().padding(end = 10.dp), state = listState) {
                    state.futureYears.forEach { year ->
                        item(key = "fix$year") {
                            Box(Modifier.padding(16.dp)) { YearFixBanner(year, state.readings.count { it.measuredAt.year == year }, actions.fixYear) }
                        }
                    }
                    if (state.readings.isEmpty()) {
                        item { Text(tr("Još nema mjerenja.", "No readings yet."), color = Muted, modifier = Modifier.padding(24.dp)) }
                    }
                    years.forEach { y ->
                        stickyHeader(key = "y${y.year}") {
                            YearHeader(y, state, open = isOpen(y.year)) { expanded[y.year] = !isOpen(y.year) }
                        }
                        if (isOpen(y.year)) {
                            y.months.forEach { m ->
                                item(key = "m${m.month}") { MonthHeader(m, state) }
                                m.days.forEach { d ->
                                    item(key = "d${d.date}") { DayHeader(d, state) }
                                    items(d.readings, key = { it.id }) { r -> ReadingRow(r, state, actions.edit, showDate = false) }
                                }
                            }
                        }
                    }
                }
                VerticalScrollbar(rememberScrollbarAdapter(listState), Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(8.dp))
            }
        }
    }
}

class DayGroup(val date: java.time.LocalDate, val readings: List<Reading>) {
    val average = Statistics.average(readings)!!
}
class MonthGroup(val month: java.time.YearMonth, val days: List<DayGroup>) {
    val average = Statistics.average(days.flatMap { it.readings })!!
}
class YearGroup(val year: Int, val months: List<MonthGroup>) {
    val average = Statistics.average(months.flatMap { m -> m.days.flatMap { it.readings } })!!
}

/** Godine i mjeseci od najnovijeg, mjerenja unutar dana od jutra prema večeri. */
fun groupByYear(readings: List<Reading>): List<YearGroup> =
    readings.groupBy { it.measuredAt.year }.toSortedMap(compareByDescending { it }).map { (year, inYear) ->
        YearGroup(
            year,
            inYear.groupBy { java.time.YearMonth.from(it.measuredAt) }.toSortedMap(compareByDescending { it }).map { (month, inMonth) ->
                MonthGroup(
                    month,
                    inMonth.groupBy { it.measuredAt.toLocalDate() }.toSortedMap(compareByDescending { it })
                        .map { (date, inDay) -> DayGroup(date, inDay.sortedBy { it.measuredAt }) },
                )
            },
        )
    }

@Composable
private fun YearHeader(y: YearGroup, state: AppState, open: Boolean, onToggle: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(Color.White).clickable(onClick = onToggle).pointerHoverIcon(PointerIcon.Hand)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AppIcon(if (open) "chevron-down" else "chevron-right", tint = BrandTeal)
        Text("${y.year}.".let { if (I18n.lang == Lang.EN) it.dropLast(1) else it }, style = MaterialTheme.typography.headlineSmall, color = Ink)
        Text(
            "${y.average.count} " + tr("mjerenja", "readings") + " · " + tr("prosjek", "average") + " ${y.average.systolic}/${y.average.diastolic}",
            style = MaterialTheme.typography.bodyMedium, color = Muted, modifier = Modifier.weight(1f),
        )
        StatusChip(Classifier.classify(y.average.systolic, y.average.diastolic, state.guideline))
    }
    HorizontalDivider(color = Line)
}

@Composable
private fun MonthHeader(m: MonthGroup, state: AppState) {
    Row(
        Modifier.fillMaxWidth().background(TealSoft.copy(alpha = 0.5f)).padding(start = 52.dp, end = 20.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(m.month.label(), style = MaterialTheme.typography.titleSmall, color = BrandTeal, modifier = Modifier.weight(1f))
        Text(
            "${m.average.count} " + tr("mjerenja", "readings") + " · ${m.days.size} " + tr("dana", "days") + " · " + tr("prosjek", "average") + " ${m.average.systolic}/${m.average.diastolic}",
            style = MaterialTheme.typography.bodySmall, color = BrandTeal,
        )
    }
    HorizontalDivider(color = Line)
}

/** Zaglavlje dana: datum, dan u tjednu, broj mjerenja i dnevni prosjek. */
@Composable
private fun DayHeader(d: DayGroup, state: AppState) {
    val a = d.average
    Row(
        Modifier.fillMaxWidth().background(Color(0xFFF7FAFB)).padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            d.date.dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, I18n.lang.locale).replaceFirstChar { it.uppercase() } + ", " + d.date.format(DATE_FMT),
            style = MaterialTheme.typography.titleSmall, color = Ink, modifier = Modifier.weight(1f),
        )
        if (d.readings.size > 1) {
            Text(tr("Prosjek dana", "Day average") + "  ", style = MaterialTheme.typography.bodySmall, color = Muted)
            Text("${a.systolic}/${a.diastolic}", style = MaterialTheme.typography.titleSmall, color = Ink)
            Text("  · ${a.count}×   ", style = MaterialTheme.typography.bodySmall, color = Muted)
            StatusChip(Classifier.classify(a.systolic, a.diastolic, state.guideline))
        }
    }
}

@Composable
fun ReadingsTableHeader(showDate: Boolean = true) {
    Row(
        Modifier.fillMaxWidth().background(Color(0xFFF7FAFB)).padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showDate) Header(tr("Datum", "Date"), Col.date)
        Header(tr("Vrijeme", "Time"), Col.time)
        Header(tr("Doba dana", "Time of day"), Col.period)
        Header("SYS", Col.value); Header("DIA", Col.value); Header(tr("Puls", "Pulse"), Col.value)
        Header("Status", Col.status); Header(tr("Napomena", "Note"), null)
    }
    HorizontalDivider(color = Line)
}

private val DayPeriod.icon get() = when (this) {
    DayPeriod.NIGHT -> "moon-star"
    DayPeriod.MORNING -> "sunrise"
    DayPeriod.AFTERNOON -> "sun"
    DayPeriod.EVENING -> "moon"
}

/** Doba dana kao neutralna pločica s ikonom – boja ostaje rezervirana za visinu tlaka. */
@Composable
fun PeriodTag(p: DayPeriod) = Row(
    Modifier.background(Color(0xFFF0F5F6), androidx.compose.foundation.shape.RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(6.dp),
) {
    AppIcon(p.icon, Modifier.size(15.dp), tint = Muted)
    Text(p.label, style = MaterialTheme.typography.labelMedium, color = Ink)
}

@Composable
fun ReadingRow(r: Reading, state: AppState, onEdit: (Reading) -> Unit, showDate: Boolean = true) {
    val cat = Classifier.classify(r.systolic, r.diastolic, state.guideline)
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Row(
        Modifier
            .fillMaxWidth()
            .background(if (hovered) Color(0xFFF3F8F9) else Color.Transparent)
            .hoverable(interaction)
            .clickable { onEdit(r) }
            .pointerHoverIcon(PointerIcon.Hand)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showDate) Text(r.measuredAt.format(DATE_FMT), Modifier.width(Col.date), style = MaterialTheme.typography.bodyLarge)
        Text(r.measuredAt.format(TIME_FMT), Modifier.width(Col.time), style = MaterialTheme.typography.bodyLarge, color = Muted)
        Box(Modifier.width(Col.period)) { PeriodTag(r.period) }
        Text("${r.systolic}", Modifier.width(Col.value), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text("${r.diastolic}", Modifier.width(Col.value), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(r.pulse?.toString() ?: "–", Modifier.width(Col.value), style = MaterialTheme.typography.bodyLarge)
        Box(Modifier.width(Col.status)) { StatusChip(cat) }
        Text(r.note ?: "", maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f), color = Muted)
        if (hovered) AppIcon("pencil", Modifier.size(16.dp))
    }
    HorizontalDivider(color = Line)
}

@Composable
private fun Header(text: String, width: Dp?) = Text(
    text.uppercase(),
    style = MaterialTheme.typography.labelSmall,
    color = Muted,
    modifier = if (width != null) Modifier.width(width) else Modifier,
)

/** Upozorenje za mjerenja s godinom u budućnosti (krivo podešen sat tlakomjera) s ispravkom godine. */
@Composable
fun YearFixBanner(year: Int, count: Int, onFix: (Int, Int) -> Unit) {
    var target by remember { mutableStateOf(java.time.Year.now().value.toString()) }
    Row(
        Modifier.fillMaxWidth().background(Color(0xFFFDF2D6), androidx.compose.foundation.shape.RoundedCornerShape(14.dp)).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        AppIcon("clock", Modifier.size(22.dp), tint = Color(0xFF8A5A00))
        androidx.compose.foundation.layout.Column(Modifier.weight(1f)) {
            Text(tr("$count mjerenja ima godinu $year", "$count readings have the year $year"), style = MaterialTheme.typography.titleSmall, color = Color(0xFF5C3D00))
            Text(tr("Sat tlakomjera vjerojatno je bio krivo podešen. Ispravak vrijedi i za sljedeća preuzimanja.", "The monitor clock was probably set wrong. The correction also applies to future downloads."), style = MaterialTheme.typography.bodySmall, color = Color(0xFF5C3D00))
        }
        Text(tr("Ispravi u", "Change to"), style = MaterialTheme.typography.bodyMedium, color = Color(0xFF5C3D00))
        OutlinedTextField(target, { target = it.filter(Char::isDigit).take(4) }, singleLine = true, modifier = Modifier.width(96.dp))
        Button(
            onClick = { target.toIntOrNull()?.takeIf { it in 2000..2100 && it != year }?.let { onFix(year, it) } },
            colors = ButtonDefaults.buttonColors(containerColor = BrandTeal),
        ) { Text(tr("Ispravi", "Fix")) }
        Spacer(Modifier.width(0.dp))
    }
}
