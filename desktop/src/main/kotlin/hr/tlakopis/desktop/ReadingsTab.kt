package hr.tlakopis.desktop

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import hr.tlakopis.core.Classifier
import hr.tlakopis.core.Reading
import java.time.format.DateTimeFormatter

val DATE_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy.")
val TIME_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

@Composable
fun ReadingsTab(state: AppState, onEdit: (Reading) -> Unit) {
    if (state.readings.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                "Još nema mjerenja.\nSpoji tlakomjer USB kabelom i klikni \"Preuzmi s tlakomjera\".",
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        return
    }
    val listState = rememberLazyListState()
    Box(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize().padding(end = 12.dp), state = listState) {
            item {
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp)) {
                    Header("Datum", 130.dp); Header("Vrijeme", 80.dp); Header("Doba dana", 110.dp)
                    Header("Tlak", 110.dp); Header("Puls", 70.dp); Header("Status", 230.dp); Header("Napomena", null)
                }
                HorizontalDivider()
            }
            items(state.readings, key = { it.id }) { r ->
                val cat = Classifier.classify(r.systolic, r.diastolic, state.guideline)
                Row(
                    Modifier.fillMaxWidth().clickable { onEdit(r) }.padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Cell(r.measuredAt.format(DATE_FMT), 130.dp)
                    Cell(r.measuredAt.format(TIME_FMT), 80.dp)
                    Cell(r.period.labelHr, 110.dp)
                    Text("${r.systolic}/${r.diastolic}", Modifier.width(110.dp), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    Cell(r.pulse?.toString() ?: "–", 70.dp)
                    Box(Modifier.width(230.dp)) { StatusChip(cat) }
                    Text(r.note ?: "", maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                }
                HorizontalDivider()
            }
        }
        VerticalScrollbar(rememberScrollbarAdapter(listState), Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(10.dp))
    }
}

@Composable
private fun Header(text: String, width: Dp?) = Text(
    text,
    style = MaterialTheme.typography.labelLarge,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier = if (width != null) Modifier.width(width) else Modifier,
)

@Composable
private fun Cell(text: String, width: Dp) = Text(text, Modifier.width(width), style = MaterialTheme.typography.bodyLarge)
