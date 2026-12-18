package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import com.example.game.MatchSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.carromDataStore: DataStore<Preferences> by preferencesDataStore(name = "dispool_device_settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val AIM_GUIDE_ENABLED = booleanPreferencesKey("aim_guide_enabled")
    }

    val settingsFlow: Flow<MatchSettings> = context.carromDataStore.data.map { prefs ->
        MatchSettings(
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            aimGuideEnabled = prefs[Keys.AIM_GUIDE_ENABLED] ?: true
        )
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.carromDataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.carromDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setAimGuideEnabled(enabled: Boolean) {
        context.carromDataStore.edit { it[Keys.AIM_GUIDE_ENABLED] = enabled }
    }
}
