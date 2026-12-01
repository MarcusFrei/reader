package com.example.bookreader.data.repository

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.bookreader.core.settings.ReaderSettings
import com.example.bookreader.core.settings.ReaderSettingsJson
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Глобальные настройки чтения (по умолчанию для всех книг). */
interface SettingsRepository {
    val settings: Flow<ReaderSettings>

    /** Атомарно меняет настройки: чтение и запись выполняются в одной транзакции, обновления не теряются. */
    suspend fun update(transform: (ReaderSettings) -> ReaderSettings)
}

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

class DataStoreSettingsRepository(context: Context) : SettingsRepository {
    private val store = context.applicationContext.settingsDataStore
    private val key = stringPreferencesKey("reader_settings")

    override val settings: Flow<ReaderSettings> = store.data.map { ReaderSettingsJson.decode(it[key]) }

    override suspend fun update(transform: (ReaderSettings) -> ReaderSettings) {
        store.edit { prefs ->
            prefs[key] = ReaderSettingsJson.encode(transform(ReaderSettingsJson.decode(prefs[key])))
        }
    }
}
