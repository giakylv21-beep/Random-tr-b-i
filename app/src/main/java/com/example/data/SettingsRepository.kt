package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "goi_bai_settings"
)

class SettingsRepository(private val context: Context) {
    private object Keys {
        val CLASS_NAME = stringPreferencesKey("class_name")
        val SUBJECT = stringPreferencesKey("subject")
        val PICK_MODE = stringPreferencesKey("pick_mode")
        val NO_REPEAT = booleanPreferencesKey("no_repeat")
        val ENABLE_ROULETTE = booleanPreferencesKey("enable_roulette")
        val ENABLE_HAPTICS = booleanPreferencesKey("enable_haptics")
        val AUTO_WARMUP = booleanPreferencesKey("auto_warmup")
        val TIMER_SECONDS = intPreferencesKey("timer_seconds")
    }

    val settingsFlow: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        AppSettings(
            className = prefs[Keys.CLASS_NAME].orEmpty(),
            subject = prefs[Keys.SUBJECT] ?: "Tự do",
            pickMode = if (prefs[Keys.PICK_MODE] == PickMode.PAIR.name) PickMode.PAIR else PickMode.SINGLE,
            noRepeatInRound = prefs[Keys.NO_REPEAT] ?: true,
            enableRoulette = prefs[Keys.ENABLE_ROULETTE] ?: true,
            enableHaptics = prefs[Keys.ENABLE_HAPTICS] ?: true,
            autoWarmupQuestion = prefs[Keys.AUTO_WARMUP] ?: false,
            timerSeconds = prefs[Keys.TIMER_SECONDS] ?: 60,
        )
    }

    suspend fun updateClassName(name: String) {
        context.settingsDataStore.edit { it[Keys.CLASS_NAME] = name.trim() }
    }

    suspend fun updateSubject(subject: String) {
        context.settingsDataStore.edit { it[Keys.SUBJECT] = subject }
    }

    suspend fun updatePickMode(mode: PickMode) {
        context.settingsDataStore.edit { it[Keys.PICK_MODE] = mode.name }
    }

    suspend fun updateNoRepeat(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.NO_REPEAT] = enabled }
    }

    suspend fun updateRoulette(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.ENABLE_ROULETTE] = enabled }
    }

    suspend fun updateHaptics(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.ENABLE_HAPTICS] = enabled }
    }

    suspend fun updateAutoWarmup(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.AUTO_WARMUP] = enabled }
    }

    suspend fun updateTimerSeconds(seconds: Int) {
        context.settingsDataStore.edit { it[Keys.TIMER_SECONDS] = seconds.coerceIn(15, 300) }
    }
}
