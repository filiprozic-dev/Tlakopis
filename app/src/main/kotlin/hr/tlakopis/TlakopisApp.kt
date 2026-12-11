package hr.tlakopis

import android.app.Application
import hr.tlakopis.data.AppDatabase
import hr.tlakopis.data.ReadingRepository
import hr.tlakopis.data.SettingsRepository

/** Jednostavan ručni DI: jedna instanca baze i repozitorija za cijelu aplikaciju. */
class TlakopisApp : Application() {
    val readings: ReadingRepository by lazy { ReadingRepository(AppDatabase.get(this).readingDao()) }
    val settings: SettingsRepository by lazy { SettingsRepository(this) }
}
