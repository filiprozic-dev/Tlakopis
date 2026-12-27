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
import androidx.compose.material3.Checkbox
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
    var syncFile by mutableStateOf(storage.syncFile)
        private set
    var autoSetClock by mutableStateOf(storage.autoSetClock)
        private set
    var lastSync by mutableStateOf<String?>(null)
        private set
    var busy by mutableStateOf(false)

    init { sync() }

    /** Ponovno učitava mjerenja i, ako je zadana datoteka za sinkronizaciju, osvježava je. */
    fun reload() {
        readings = storage.all()
        sync()
    }

    fun sync() {
        val f = syncFile ?: return
        lastSync = runCatching { SheetSync.write(f, readings) }
            .fold({ "Zadnji izvoz: ${java.time.LocalTime.now().format(TIME_FMT)} (${readings.size} mjerenja)" }, { "Izvoz nije uspio: ${it.message}" })
    }

    fun changeSyncFile(f: File?) {
        storage.syncFile = f
        syncFile = f
        lastSync = null
        sync()
    }

    /** Godine u budućnosti – znak krivo podešenog sata tlakomjera. */
    val futureYears: List<Int> get() = readings.map { it.measuredAt.year }.filter { it > java.time.Year.now().value }.distinct().sorted()

    fun fixYear(from: Int, to: Int): Int = storage.addYearFix(from, to).also { reload() }

    fun changeAutoSetClock(v: Boolean) {
        storage.autoSetClock = v
        autoSetClock = v
    }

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
                    val d = DeviceImport.download(setClockFirst = state.autoSetClock)
                    d to state.storage.insertAll(
                        DeviceImport.toReadings(d, state.storage.boundaries, state.storage.yearFixes()),
                        source = "microlife",
                        deviceUser = d.userId.ifEmpty { null },
                        raws = d.readings.map { it.raw },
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

    fun setClock() {
        state.busy = true
        scope.launch {
            try {
                val t = withContext(Dispatchers.IO) { DeviceImport.setClock() }
                message("Sat tlakomjera postavljen na ${t.format(DATE_FMT)} ${t.format(TIME_FMT)}. Provjeri na zaslonu tlakomjera.")
            } catch (e: Throwable) {
                message(e.message ?: "Postavljanje sata nije uspjelo: ${e::class.simpleName}")
            } finally {
                state.busy = false
            }
        }
    }

    fun saveDiagnostics() {
        val dialog = FileDialog(frame, "Spremi sirove podatke", FileDialog.SAVE).apply {
            file = "tlakopis-sirovi-podaci.txt"
            isVisible = true
        }
        val name = dialog.file ?: return
        val file = File(dialog.directory, name)
        state.busy = true
        scope.launch {
            try {
                withContext(Dispatchers.IO) { file.writeText(DeviceImport.diagnostics()) }
                message("Spremljeno: ${file.absolutePath}")
            } catch (e: Throwable) {
                message(e.message ?: "Greška: ${e::class.simpleName}")
            } finally {
                state.busy = false
            }
        }
    }

    fun chooseSyncFile() {
        val dialog = FileDialog(frame, "Datoteka za Google Sheets (u Google Drive mapi)", FileDialog.SAVE).apply {
            file = "tlakopis-sync.csv"
            isVisible = true
        }
        val name = dialog.file ?: return
        state.changeSyncFile(File(dialog.directory, if (name.endsWith(".csv", true)) name else "$name.csv"))
        message(state.lastSync ?: "")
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
                    OutlinedButton(onClick = ::setClock, enabled = !state.busy) { Text("Postavi sat tlakomjera") }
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
                0 -> ReadingsTab(state, onEdit = { editing = it }, onFixYear = { from, to ->
                    val n = state.fixYear(from, to)
                    message("Ispravljeno $n mjerenja: $from → $to. Ispravak vrijedi i za sljedeća preuzimanja.")
                })
                1 -> MonthTab(state)
                else -> SettingsTab(state, onChooseSyncFile = ::chooseSyncFile, onDiagnostics = ::saveDiagnostics)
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
            onSave = { note, dt ->
                state.storage.updateNote(r.id, note)
                val ok = dt == r.measuredAt || state.storage.updateDateTime(r.id, dt, state.storage.boundaries.periodFor(dt.toLocalTime()))
                state.reload()
                editing = null
                if (!ok) message("Mjerenje s tim datumom i vrijednostima već postoji.")
            },
            onDelete = { state.storage.delete(r.id); state.reload(); editing = null; message("Mjerenje obrisano.") },
        )
    }
}

@Composable
private fun SettingsTab(state: AppState, onChooseSyncFile: () -> Unit, onDiagnostics: () -> Unit) {
    Column(Modifier.padding(24.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Smjernice za procjenu tlaka", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            GuidelineButton("Europske (ESC/ESH)", Guideline.ESC_ESH, state)
            GuidelineButton("Američke (AHA)", Guideline.AHA, state)
        }
        Spacer(Modifier.size(12.dp))
        Text("Tlakomjer", style = MaterialTheme.typography.titleMedium)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = state.autoSetClock, onCheckedChange = state::changeAutoSetClock)
            Text("Kod svakog preuzimanja postavi sat tlakomjera prema računalu")
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = onDiagnostics, enabled = !state.busy) { Text("Spremi sirove podatke s tlakomjera…") }
            Text("Za analizu polja koja još nisu dekodirana (AFIB, MAM).", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.size(12.dp))
        Text("Sinkronizacija s Google Sheetsom", style = MaterialTheme.typography.titleMedium)
        Text(
            "Program kod pokretanja i nakon svake promjene zapiše sva mjerenja u odabranu datoteku. Odaberi datoteku u " +
                "Google Drive mapi – Drive je podigne, a skripta u tvom Google Sheetu je učita.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text("Datoteka: ${state.syncFile?.absolutePath ?: "nije odabrana"}")
        state.lastSync?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = onChooseSyncFile) { Text("Odaberi datoteku…") }
            if (state.syncFile != null) {
                OutlinedButton(onClick = { state.sync() }) { Text("Izvezi sada") }
                TextButton(onClick = { state.changeSyncFile(null) }) { Text("Isključi") }
            }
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
