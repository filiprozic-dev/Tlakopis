package hr.tlakopis.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import hr.tlakopis.core.Guideline
import hr.tlakopis.core.PeriodBoundaries
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "settings")

data class Settings(
    val guideline: Guideline = Guideline.ESC_ESH,
    val boundaries: PeriodBoundaries = PeriodBoundaries(),
)

class SettingsRepository(private val context: Context) {
    private object Keys {
        val guideline = stringPreferencesKey("guideline")
        val morning = intPreferencesKey("morning_start")
        val afternoon = intPreferencesKey("afternoon_start")
        val evening = intPreferencesKey("evening_start")
    }

    val settings: Flow<Settings> = context.dataStore.data.map { p ->
        val default = PeriodBoundaries()
        Settings(
            guideline = p[Keys.guideline]?.let { runCatching { Guideline.valueOf(it) }.getOrNull() } ?: Guideline.ESC_ESH,
            boundaries = runCatching {
                PeriodBoundaries(
                    p[Keys.morning] ?: default.morningStart,
                    p[Keys.afternoon] ?: default.afternoonStart,
                    p[Keys.evening] ?: default.eveningStart,
                )
            }.getOrDefault(default),
        )
    }

    suspend fun setGuideline(g: Guideline) {
        context.dataStore.edit { it[Keys.guideline] = g.name }
    }

    suspend fun setBoundaries(b: PeriodBoundaries) {
        context.dataStore.edit {
            it[Keys.morning] = b.morningStart
            it[Keys.afternoon] = b.afternoonStart
            it[Keys.evening] = b.eveningStart
        }
    }
}
