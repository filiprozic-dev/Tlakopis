package hr.tlakopis.desktop

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.Image
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import hr.tlakopis.core.Guideline
import hr.tlakopis.core.Reading
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import java.time.LocalDate

class AppState(val storage: Storage) {
    var readings by mutableStateOf(storage.all())
        private set
    var guideline by mutableStateOf(storage.guideline)
        private set
    var busy by mutableStateOf(false)

    fun reload() { readings = storage.all() }

    fun changeGuideline(g: Guideline) {
        storage.guideline = g
        guideline = g
    }
}

fun main() = application {
    val state = remember { AppState(Storage()) }
    Window(
        onCloseRequest = ::exitApplication,
        title = "Tlakopis",
        icon = painterResource("tlakopis.png"),
        state = rememberWindowState(size = DpSize(1150.dp, 800.dp)),
    ) {
        MaterialTheme(colorScheme = AppColors) {
            App(state, window)
        }
    }
}

@Composable
fun App(state: AppState, frame: Frame) {
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var tab by remember { mutableIntStateOf(0) }
    var showAdd by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Reading?>(null) }

    fun message(text: String) = scope.launch { snackbar.showSnackbar(text) }

    fun downloadFromDevice() {
        state.busy = true
        scope.launch {
            try {
                val (download, added) = withContext(Dispatchers.IO) {
                    val d = DeviceImport.download()
                    d to state.storage.insertAll(
                        DeviceImport.toReadings(d, state.storage.boundaries),
                        source = "microlife",
                        deviceUser = d.userId.ifEmpty { null },
                    )
                }
                state.reload()
                message(
                    "Na tlakomjeru ${download.readings.size} mjerenja" +
                        (if (download.userId.isNotEmpty()) " (korisnik ${download.userId})" else "") +
                        ", novih spremljeno: $added.",
                )
            } catch (e: Throwable) {
                message(e.message ?: "Greška pri preuzimanju: ${e::class.simpleName}")
            } finally {
                state.busy = false
            }
        }
    }

    fun exportCsv() {
        val dialog = FileDialog(frame, "Izvezi mjerenja", FileDialog.SAVE).apply {
            file = "tlakopis-${LocalDate.now()}.csv"
            isVisible = true
        }
        val name = dialog.file ?: return
        val file = File(dialog.directory, if (name.endsWith(".csv", true)) name else "$name.csv")
        runCatching { CsvExport.write(file, state.readings, state.guideline) }
            .onSuccess { message("Spremljeno: ${file.absolutePath}") }
            .onFailure { message("Izvoz nije uspio: ${it.message}") }
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Surface(color = MaterialTheme.colorScheme.primaryContainer) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Image(painterResource("tlakopis.png"), null, Modifier.size(40.dp))
                    Text("Tlakopis", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = BrandTeal)
                    Spacer(Modifier.weight(1f))
                    Button(onClick = ::downloadFromDevice, enabled = !state.busy) {
                        if (state.busy) {
                            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                            Spacer(Modifier.width(8.dp))
                        }
                        Text("Preuzmi s tlakomjera")
                    }
                    OutlinedButton(onClick = { showAdd = true }) { Text("Dodaj ručno") }
                    OutlinedButton(onClick = ::exportCsv, enabled = state.readings.isNotEmpty()) { Text("Izvezi CSV") }
                }
            }
            PrimaryTabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Mjerenja") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Mjesečni pregled") })
                Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Postavke") })
            }
            when (tab) {
                0 -> ReadingsTab(state, onEdit = { editing = it })
                1 -> MonthTab(state)
                else -> SettingsTab(state)
            }
        }
    }

    if (showAdd) {
        AddReadingDialog(
            boundaries = state.storage.boundaries,
            onDismiss = { showAdd = false },
            onSave = { r ->
                val added = state.storage.insertAll(listOf(r), source = "manual")
                state.reload()
                showAdd = false
                message(if (added == 1) "Mjerenje spremljeno." else "Isto mjerenje već postoji.")
            },
        )
    }
    editing?.let { r ->
        EditReadingDialog(
            reading = r,
            onDismiss = { editing = null },
            onSaveNote = { note -> state.storage.updateNote(r.id, note); state.reload(); editing = null },
            onDelete = { state.storage.delete(r.id); state.reload(); editing = null; message("Mjerenje obrisano.") },
        )
    }
}

@Composable
private fun SettingsTab(state: AppState) {
    Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Smjernice za procjenu tlaka", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            GuidelineButton("Europske (ESC/ESH)", Guideline.ESC_ESH, state)
            GuidelineButton("Američke (AHA)", Guideline.AHA, state)
        }
        Spacer(Modifier.size(12.dp))
        Text("Podaci", style = MaterialTheme.typography.titleMedium)
        Text("Mjerenja se spremaju samo na ovo računalo: ${Storage.defaultFile().absolutePath}")
        Spacer(Modifier.size(12.dp))
        Text(
            "Tlakopis nije medicinski uređaj i ne zamjenjuje savjet liječnika. Komunikacija s Microlife tlakomjerom temelji se na " +
                "otvorenom kodu projekata joergmlpts/blood-pressure-monitor i phako/bpm (MIT licenca).",
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun GuidelineButton(label: String, g: Guideline, state: AppState) {
    if (state.guideline == g) Button(onClick = {}) { Text(label) }
    else OutlinedButton(onClick = { state.changeGuideline(g) }) { Text(label) }
}

@Composable
fun SmallTextButton(text: String, onClick: () -> Unit) = TextButton(onClick = onClick) { Text(text) }
