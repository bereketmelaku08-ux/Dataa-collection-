package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "vault_prefs")

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val WIFI_ONLY = booleanPreferencesKey("wifi_only_collection")
        val OFFLINE_DATA_MODE = booleanPreferencesKey("offline_data_mode_active")
        val READER_FONT_SIZE = floatPreferencesKey("reader_font_size_sp")
    }

    val wifiOnlyCollection: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.WIFI_ONLY] ?: true
    }

    val offlineDataModeActive: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.OFFLINE_DATA_MODE] ?: false
    }

    val readerFontSizeSp: Flow<Float> = context.dataStore.data.map { prefs ->
        prefs[Keys.READER_FONT_SIZE] ?: 17f
    }

    suspend fun setWifiOnlyCollection(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.WIFI_ONLY] = enabled
        }
    }

    suspend fun setOfflineDataModeActive(active: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.OFFLINE_DATA_MODE] = active
        }
    }

    suspend fun setReaderFontSizeSp(sizeSp: Float) {
        context.dataStore.edit { prefs ->
            prefs[Keys.READER_FONT_SIZE] = sizeSp.coerceIn(13f, 26f)
        }
    }
}
