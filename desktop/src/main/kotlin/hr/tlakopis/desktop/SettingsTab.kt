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
        SettingsCard("Tlakomjer", "usb", "Microlife BP A6 PC spojen USB kabelom. Stari Microlife program mora biti zatvoren.") {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = actions.setClock, enabled = !state.busy, colors = ButtonDefaults.buttonColors(containerColor = BrandTeal)) {
                    AppIcon("clock", Modifier.size(18.dp), tint = androidx.compose.ui.graphics.Color.White)
                    Spacer(Modifier.size(8.dp))
                    Text("Postavi sat tlakomjera")
                }
                OutlinedButton(onClick = actions.diagnostics, enabled = !state.busy) { Text("Spremi sirove podatke…") }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = state.autoSetClock, onCheckedChange = state::changeAutoSetClock)
                Text("Kod svakog preuzimanja postavi sat tlakomjera prema računalu")
            }
            Text(
                "Sirovi podaci služe za dekodiranje polja koja još nisu poznata (AFIB, MAM, baterija). Datoteku možeš poslati za analizu.",
                style = MaterialTheme.typography.bodySmall,
                color = Muted,
            )
        }

        SettingsCard(
            "Sinkronizacija s Google Sheetsom",
            "cloud-upload",
            "Kod pokretanja i nakon svake promjene program zapiše sva mjerenja u odabranu datoteku u Google Drive mapi. Skripta u tvom Google Sheetu je zatim učita.",
        ) {
            Text("Datoteka: ${state.syncFile?.absolutePath ?: "nije odabrana"}", style = MaterialTheme.typography.bodyMedium)
            state.lastSync?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = Muted) }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = actions.chooseSyncFile) { Text(if (state.syncFile == null) "Odaberi datoteku…" else "Promijeni…") }
                if (state.syncFile != null) {
                    OutlinedButton(onClick = { state.sync() }) { Text("Izvezi sada") }
                    TextButton(onClick = { state.changeSyncFile(null) }) { Text("Isključi") }
                }
            }
        }

        SettingsCard("Procjena tlaka", "heart-pulse", "Prema kojim se smjernicama određuje status mjerenja.") {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GuidelineButton("Europske (ESC/ESH)", Guideline.ESC_ESH, state)
                GuidelineButton("Američke (AHA)", Guideline.AHA, state)
            }
        }

        SettingsCard("Podaci i napomena", "settings", null) {
            Text("Mjerenja se spremaju samo na ovo računalo: ${Storage.defaultFile().absolutePath}", style = MaterialTheme.typography.bodyMedium)
            Text(
                "Tlakopis nije medicinski uređaj i ne zamjenjuje savjet liječnika. Komunikacija s tlakomjerom temelji se na otvorenom kodu " +
                    "projekata joergmlpts/blood-pressure-monitor i phako/bpm (MIT). Ikone: Lucide (ISC). Font: Figtree (OFL).",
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
