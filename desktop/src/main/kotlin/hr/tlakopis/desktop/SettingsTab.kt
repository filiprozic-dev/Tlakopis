package hr.tlakopis.desktop

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import hr.tlakopis.core.Guideline

@Composable
fun SettingsPage(state: AppState, actions: AppActions) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 32.dp, end = 32.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        SettingsCard(tr("Tlakomjer", "Monitor"), "usb", tr("Microlife BP A6 PC spojen USB kabelom. Stari Microlife program mora biti zatvoren.", "Microlife BP A6 PC connected by USB cable. The old Microlife software must be closed.")) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = actions.setClock, enabled = !state.busy, colors = ButtonDefaults.buttonColors(containerColor = BrandTeal)) {
                    AppIcon("clock", Modifier.size(18.dp), tint = androidx.compose.ui.graphics.Color.White)
                    Spacer(Modifier.size(8.dp))
                    Text(tr("Postavi sat tlakomjera", "Set monitor clock"))
                }
                OutlinedButton(onClick = actions.diagnostics, enabled = !state.busy) { Text(tr("Spremi sirove podatke…", "Save raw data…")) }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = state.autoSetClock, onCheckedChange = state::changeAutoSetClock)
                Text(tr("Kod svakog preuzimanja postavi sat tlakomjera prema računalu", "Set the monitor clock from this computer on every download"))
            }
            Text(
                tr("Sirovi podaci služe za dekodiranje polja koja još nisu poznata (AFIB, MAM, baterija). Datoteku možeš poslati za analizu.", "Raw data helps decode fields that are not known yet (AFIB, MAM, battery). You can send the file for analysis."),
                style = MaterialTheme.typography.bodySmall,
                color = Muted,
            )
        }

        SettingsCard(
            tr("Sinkronizacija s Google Sheetsom", "Google Sheets sync"),
            "cloud-upload",
            tr("Kod pokretanja i nakon svake promjene program zapiše sva mjerenja u odabranu datoteku u Google Drive mapi. Skripta u tvom Google Sheetu je zatim učita.", "On start and after every change, the app writes all readings to the chosen file in your Google Drive folder. A script in your Google Sheet then loads it."),
        ) {
            Text(tr("Datoteka", "File") + ": ${state.syncFile?.absolutePath ?: tr("nije odabrana", "not selected")}", style = MaterialTheme.typography.bodyMedium)
            state.lastSync?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = Muted) }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = actions.chooseSyncFile) { Text(if (state.syncFile == null) tr("Odaberi datoteku…", "Choose file…") else tr("Promijeni…", "Change…")) }
                if (state.syncFile != null) {
                    OutlinedButton(onClick = { state.sync() }) { Text(tr("Izvezi sada", "Export now")) }
                    TextButton(onClick = { state.changeSyncFile(null) }) { Text(tr("Isključi", "Turn off")) }
                }
            }
        }

        SettingsCard(tr("Jezik", "Language"), "settings", null) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Lang.entries.forEach { l ->
                    if (I18n.lang == l) Button(onClick = {}, colors = ButtonDefaults.buttonColors(containerColor = BrandTeal)) { Text(l.label) }
                    else OutlinedButton(onClick = { state.changeLanguage(l) }) { Text(l.label) }
                }
            }
        }

        SettingsCard(tr("Procjena tlaka", "Blood pressure rating"), "heart-pulse", tr("Prema kojim se smjernicama određuje status mjerenja.", "Which guidelines are used to rate each reading.")) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GuidelineButton(tr("Europske (ESC/ESH)", "European (ESC/ESH)"), Guideline.ESC_ESH, state)
                GuidelineButton(tr("Američke (AHA)", "American (AHA)"), Guideline.AHA, state)
            }
        }

        SettingsCard(tr("Podaci i napomena", "Data and disclaimer"), "settings", null) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = actions.exportXlsx, enabled = state.readings.isNotEmpty()) { Text(tr("Izvezi u Excel (list po godini)…", "Export to Excel (sheet per year)…")) }
                OutlinedButton(onClick = actions.exportCsv, enabled = state.readings.isNotEmpty()) { Text(tr("Izvezi CSV…", "Export CSV…")) }
            }
            Text(tr("Mjerenja se spremaju samo na ovo računalo", "Readings are stored only on this computer") + ": ${Storage.defaultFile().absolutePath}", style = MaterialTheme.typography.bodyMedium)
            Text(
                tr(
                    "Tlakopis nije medicinski uređaj i ne zamjenjuje savjet liječnika. Komunikacija s tlakomjerom temelji se na otvorenom kodu " +
                        "projekata joergmlpts/blood-pressure-monitor i phako/bpm (MIT). Ikone: Lucide (ISC). Font: Figtree (OFL).",
                    "Tlakopis is not a medical device and does not replace a doctor's advice. Communication with the monitor is based on the open-source " +
                        "projects joergmlpts/blood-pressure-monitor and phako/bpm (MIT). Icons: Lucide (ISC). Font: Figtree (OFL).",
                ),
                style = MaterialTheme.typography.bodySmall,
                color = Muted,
            )
        }
    }
}

@Composable
private fun SettingsCard(title: String, icon: String, description: String?, content: @Composable () -> Unit) {
    AppCard(Modifier.fillMaxWidth().widthIn(max = 900.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AppIcon(icon, tint = BrandTeal)
            Text(title, style = MaterialTheme.typography.titleMedium)
        }
        description?.let {
            Spacer(Modifier.height(6.dp))
            Text(it, style = MaterialTheme.typography.bodyMedium, color = Muted)
        }
        Spacer(Modifier.height(14.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { content() }
    }
}

@Composable
private fun GuidelineButton(label: String, g: Guideline, state: AppState) {
    if (state.guideline == g) Button(onClick = {}, colors = ButtonDefaults.buttonColors(containerColor = BrandTeal)) { Text(label) }
    else OutlinedButton(onClick = { state.changeGuideline(g) }) { Text(label) }
}
