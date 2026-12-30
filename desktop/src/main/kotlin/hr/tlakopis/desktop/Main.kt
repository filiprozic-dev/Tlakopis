package hr.tlakopis.desktop

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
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
import java.time.LocalDateTime

class AppState(val storage: Storage) {
    var readings by mutableStateOf(storage.all())
        private set
    var guideline by mutableStateOf(storage.guideline)
        private set
    var syncFile by mutableStateOf(storage.syncFile)
        private set
    var autoSetClock by mutableStateOf(storage.autoSetClock)
        private set
    var lastDownload by mutableStateOf(storage.lastDownload)
        private set
    var lastSync by mutableStateOf<String?>(null)
        private set
    var busy by mutableStateOf(false)

    init {
        storage.language?.let { I18n.lang = it }
        // Prazna baza, a datoteka za Sheets postoji: vrati mjerenja iz nje umjesto da je prepišemo praznom.
        if (readings.isEmpty()) syncFile?.let { importFrom(it) }
        sync()
    }

    /** Uvozi mjerenja iz postojeće datoteke za sinkronizaciju; vraća broj novih. */
    fun importFrom(f: File): Int {
        if (!f.exists()) return 0
        val added = runCatching { storage.insertAll(SheetSync.read(f, storage.boundaries), source = "sync") }.getOrDefault(0)
        readings = storage.all()
        return added
    }

    fun changeLanguage(l: Lang) {
        storage.language = l
        I18n.lang = l
    }

    /** Ponovno učitava mjerenja i, ako je zadana datoteka za sinkronizaciju, osvježava je. */
    fun reload() {
        readings = storage.all()
        sync()
    }

    fun sync() {
        val f = syncFile ?: return
        // Nikad ne prepisuj datoteku s mjerenjima praznim popisom.
        if (readings.isEmpty() && f.exists() && f.length() > SheetSync.HEADER.length + 2) return
        lastSync = runCatching { SheetSync.write(f, readings) }
            .fold({ tr("Zadnji izvoz u", "Last export at") + " ${java.time.LocalTime.now().format(TIME_FMT)} · ${readings.size} " + tr("mjerenja", "readings") }, { tr("Izvoz nije uspio", "Export failed") + ": ${it.message}" })
    }

    /** Odabir datoteke: ako već postoji, prvo se iz nje učitaju mjerenja koja program nema, pa se tek onda zapisuje. */
    fun changeSyncFile(f: File?): Int {
        storage.syncFile = f
        syncFile = f
        lastSync = null
        val added = f?.let { importFrom(it) } ?: 0
        sync()
        return added
    }

    /** Godine u budućnosti – znak krivo podešenog sata tlakomjera. */
    val futureYears: List<Int> get() = readings.map { it.measuredAt.year }.filter { it > java.time.Year.now().value }.distinct().sorted()

    fun fixYear(from: Int, to: Int): Int = storage.addYearFix(from, to).also { reload() }

    fun markDownloaded() {
        val now = LocalDateTime.now()
        storage.lastDownload = now
        lastDownload = now
    }

    fun changeAutoSetClock(v: Boolean) {
        storage.autoSetClock = v
        autoSetClock = v
    }

    fun changeGuideline(g: Guideline) {
        storage.guideline = g
        guideline = g
    }
}

enum class Page(private val hr: String, private val en: String, val icon: String, private val subHr: String, private val subEn: String) {
    DASHBOARD("Pregled", "Overview", "layout-dashboard", "Zadnje mjerenje i trend", "Latest reading and trend"),
    READINGS("Mjerenja", "Readings", "list", "Sva mjerenja, od najnovijeg", "All readings, newest first"),
    MONTH("Mjesečno", "Monthly", "calendar-days", "Prosjeci i graf po mjesecima", "Averages and chart by month"),
    SETTINGS("Postavke", "Settings", "settings", "Tlakomjer, sinkronizacija i smjernice", "Monitor, sync and guidelines"),
    ;

    val label get() = tr(hr, en)
    val subtitle get() = tr(subHr, subEn)
}

fun main() {
    runCatching { javax.swing.UIManager.setLookAndFeel(javax.swing.UIManager.getSystemLookAndFeelClassName()) }
    app()
}

private fun app() = application {
    val state = remember { AppState(Storage()) }
    Window(
        onCloseRequest = ::exitApplication,
        title = "Tlakopis",
        icon = painterResource("tlakopis.png"),
        state = rememberWindowState(size = DpSize(1240.dp, 840.dp)),
    ) {
        MaterialTheme(colorScheme = AppColors, typography = AppTypography) {
            App(state, window)
        }
    }
}

/** Akcije koje se mogu pokrenuti s više ekrana. */
class AppActions(
    val download: () -> Unit,
    val setClock: () -> Unit,
    val add: () -> Unit,
    val exportCsv: () -> Unit,
    val exportXlsx: () -> Unit,
    val edit: (Reading) -> Unit,
    val fixYear: (Int, Int) -> Unit,
    val chooseSyncFile: () -> Unit,
    val diagnostics: () -> Unit,
)

@Composable
fun App(state: AppState, frame: Frame) {
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var page by remember { mutableStateOf(Page.DASHBOARD) }
    var showAdd by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Reading?>(null) }

    fun message(text: String) = scope.launch { snackbar.showSnackbar(text) }

    fun deviceTask(work: () -> String) {
        state.busy = true
        scope.launch {
            try {
                message(withContext(Dispatchers.IO) { work() })
            } catch (e: Throwable) {
                message(e.message ?: tr("Greška", "Error") + ": ${e::class.simpleName}")
            } finally {
                state.busy = false
            }
        }
    }

    fun exportFile(ext: String, write: (File) -> Unit) {
        val dialog = FileDialog(frame, tr("Izvezi mjerenja", "Export readings"), FileDialog.SAVE).apply {
            file = "tlakopis-${LocalDate.now()}.$ext"
            isVisible = true
        }
        dialog.file?.let { name ->
            val file = File(dialog.directory, if (name.endsWith(".$ext", true)) name else "$name.$ext")
            runCatching { write(file) }
                .onSuccess { message(tr("Spremljeno", "Saved") + ": ${file.absolutePath}") }
                .onFailure { message(tr("Izvoz nije uspio", "Export failed") + ": ${it.message}") }
        }
    }

    val actions = AppActions(
        download = {
            deviceTask {
                val d = DeviceImport.download(setClockFirst = state.autoSetClock)
                val added = state.storage.insertAll(
                    DeviceImport.toReadings(d, state.storage.boundaries, state.storage.yearFixes()),
                    source = "microlife",
                    deviceUser = d.userId.ifEmpty { null },
                    raws = d.readings.map { it.raw },
                )
                state.reload()
                state.markDownloaded()
                tr("Na tlakomjeru", "On the monitor:") + " ${d.readings.size} " + tr("mjerenja", "readings") +
                    (if (d.userId.isNotEmpty()) " (" + tr("korisnik", "user") + " ${d.userId})" else "") +
                    ". " + tr("Novih", "New") + ": $added." + (if (state.autoSetClock) " " + tr("Sat tlakomjera postavljen.", "Monitor clock set.") else "")
            }
        },
        setClock = {
            deviceTask {
                val t = DeviceImport.setClock()
                tr("Sat tlakomjera postavljen na", "Monitor clock set to") + " ${t.format(DATE_FMT)} ${t.format(TIME_FMT)}. " + tr("Provjeri na zaslonu tlakomjera.", "Check the monitor display.")
            }
        },
        add = { showAdd = true },
        exportCsv = { exportFile("csv") { CsvExport.write(it, state.readings, state.guideline, I18n.lang) } },
        exportXlsx = { exportFile("xlsx") { XlsxExport.write(it, state.readings, state.guideline, I18n.lang) } },
        edit = { editing = it },
        fixYear = { from, to ->
            val n = state.fixYear(from, to)
            message(tr("Ispravljeno $n mjerenja: $from → $to. Ispravak vrijedi i za sljedeća preuzimanja.", "Corrected $n readings: $from → $to. The correction also applies to future downloads."))
        },
        chooseSyncFile = {
            // JFileChooser umjesto FileDialog(SAVE): postojeća datoteka se učitava, ne nudi se "zamijeni".
            val chooser = javax.swing.JFileChooser(state.syncFile?.parentFile).apply {
                dialogTitle = tr("Datoteka za Google Sheets (u Google Drive mapi)", "File for Google Sheets (in your Google Drive folder)")
                selectedFile = state.syncFile ?: File(currentDirectory, "tlakopis-sync.csv")
                fileFilter = javax.swing.filechooser.FileNameExtensionFilter("CSV", "csv")
            }
            if (chooser.showDialog(frame, tr("Odaberi", "Select")) == javax.swing.JFileChooser.APPROVE_OPTION) {
                val f = chooser.selectedFile.let { if (it.name.endsWith(".csv", true)) it else File(it.parentFile, it.name + ".csv") }
                val added = state.changeSyncFile(f)
                message((if (added > 0) tr("Učitano iz datoteke: $added mjerenja. ", "Loaded from file: $added readings. ") else "") + (state.lastSync ?: ""))
            }
        },
        diagnostics = {
            val dialog = FileDialog(frame, tr("Spremi sirove podatke", "Save raw data"), FileDialog.SAVE).apply {
                file = tr("tlakopis-sirovi-podaci.txt", "tlakopis-raw-data.txt")
                isVisible = true
            }
            dialog.file?.let { name ->
                val file = File(dialog.directory, name)
                deviceTask {
                    file.writeText(DeviceImport.diagnostics())
                    tr("Spremljeno", "Saved") + ": ${file.absolutePath}"
                }
            }
        },
    )

    Scaffold(snackbarHost = { SnackbarHost(snackbar) }, containerColor = Canvas) { padding ->
        Row(Modifier.fillMaxSize().padding(padding)) {
            Sidebar(page, onSelect = { page = it }, state)
            VerticalDivider(color = Line)
            Column(Modifier.fillMaxSize()) {
                PageHeader(page, state, actions)
                Box(Modifier.fillMaxSize()) {
                    when (page) {
                        Page.DASHBOARD -> DashboardPage(state, actions, onOpenReadings = { page = Page.READINGS })
                        Page.READINGS -> ReadingsPage(state, actions)
                        Page.MONTH -> MonthPage(state)
                        Page.SETTINGS -> SettingsPage(state, actions)
                    }
                }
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
                message(if (added == 1) tr("Mjerenje spremljeno.", "Reading saved.") else tr("Isto mjerenje već postoji.", "The same reading already exists."))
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
                if (!ok) message(tr("Mjerenje s tim datumom i vrijednostima već postoji.", "A reading with this date and values already exists."))
            },
            onDelete = { state.storage.delete(r.id); state.reload(); editing = null; message(tr("Mjerenje obrisano.", "Reading deleted.")) },
        )
    }
}

@Composable
private fun Sidebar(page: Page, onSelect: (Page) -> Unit, state: AppState) {
    Column(
        Modifier.width(236.dp).fillMaxHeight().background(Color.White).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(Modifier.padding(start = 8.dp, top = 4.dp, bottom = 24.dp), verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource("tlakopis.png"), null, Modifier.size(36.dp))
            Spacer(Modifier.width(10.dp))
            Column {
                Text("Tlakopis", style = MaterialTheme.typography.titleLarge, color = BrandTeal, fontWeight = FontWeight.Bold)
                Text(tr("Dnevnik tlaka", "Blood pressure log"), style = MaterialTheme.typography.bodySmall, color = Muted)
            }
        }
        Page.entries.forEach { p ->
            val selected = p == page
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) TealSoft else Color.Transparent)
                    .clickable { onSelect(p) }
                    .pointerHoverIcon(PointerIcon.Hand)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AppIcon(p.icon, tint = if (selected) BrandTeal else Muted)
                Text(
                    p.label,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (selected) BrandTeal else Ink,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                )
            }
        }
        Spacer(Modifier.weight(1f))
        Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppIcon("usb", Modifier.size(16.dp))
                Text("Microlife BP A6 PC", style = MaterialTheme.typography.labelMedium, color = Ink)
            }
            Text(
                state.lastDownload?.let { tr("Preuzeto", "Downloaded") + " ${it.format(DATE_FMT)} " + tr("u", "at") + " ${it.format(TIME_FMT)}" } ?: tr("Još nije preuzimano", "Not downloaded yet"),
                style = MaterialTheme.typography.bodySmall,
                color = Muted,
            )
            if (state.syncFile != null) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                    AppIcon("cloud-upload", Modifier.size(16.dp))
                    Text(tr("Sheets sinkronizacija", "Sheets sync"), style = MaterialTheme.typography.labelMedium, color = Ink)
                }
                state.lastSync?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = Muted) }
            }
        }
    }
}

@Composable
private fun PageHeader(page: Page, state: AppState, actions: AppActions) {
    Row(
        Modifier.fillMaxWidth().padding(start = 32.dp, end = 32.dp, top = 28.dp, bottom = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(page.label, style = MaterialTheme.typography.headlineMedium, color = Ink)
            Text(page.subtitle, style = MaterialTheme.typography.bodyMedium, color = Muted)
        }
        OutlinedButton(onClick = actions.add, modifier = Modifier.height(44.dp).pointerHoverIcon(PointerIcon.Hand)) {
            AppIcon("plus", Modifier.size(18.dp), tint = BrandTeal)
            Spacer(Modifier.width(8.dp))
            Text(tr("Dodaj ručno", "Add manually"))
        }
        if (page == Page.READINGS || page == Page.MONTH) {
            OutlinedButton(onClick = actions.exportXlsx, enabled = state.readings.isNotEmpty(), modifier = Modifier.height(44.dp).pointerHoverIcon(PointerIcon.Hand)) {
                AppIcon("file-down", Modifier.size(18.dp), tint = BrandTeal)
                Spacer(Modifier.width(8.dp))
                Text(tr("Izvezi u Excel", "Export to Excel"))
            }
        }
        Button(
            onClick = actions.download,
            enabled = !state.busy,
            modifier = Modifier.height(44.dp).pointerHoverIcon(PointerIcon.Hand),
            colors = ButtonDefaults.buttonColors(containerColor = BrandTeal),
        ) {
            if (state.busy) {
                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
            } else {
                AppIcon("download", Modifier.size(18.dp), tint = Color.White)
            }
            Spacer(Modifier.width(8.dp))
            Text(tr("Preuzmi s tlakomjera", "Download from monitor"))
        }
    }
}
