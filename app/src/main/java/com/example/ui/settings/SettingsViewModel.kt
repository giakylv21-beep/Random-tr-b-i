package com.example.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppSettings
import com.example.data.PickMode
import com.example.data.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val repository: SettingsRepository,
) : ViewModel() {

    val settings: StateFlow<AppSettings> = repository.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = AppSettings()
        )

    fun updateClassName(name: String) {
        viewModelScope.launch { repository.updateClassName(name) }
    }

    fun updateSubject(subject: String) {
        viewModelScope.launch { repository.updateSubject(subject) }
    }

    fun updatePickMode(mode: PickMode) {
        viewModelScope.launch { repository.updatePickMode(mode) }
    }

    fun updateNoRepeat(enabled: Boolean) {
        viewModelScope.launch { repository.updateNoRepeat(enabled) }
    }

    fun updateRoulette(enabled: Boolean) {
        viewModelScope.launch { repository.updateRoulette(enabled) }
    }

    fun updateHaptics(enabled: Boolean) {
        viewModelScope.launch { repository.updateHaptics(enabled) }
    }

    fun updateAutoWarmup(enabled: Boolean) {
        viewModelScope.launch { repository.updateAutoWarmup(enabled) }
    }

    fun updateTimerSeconds(seconds: Int) {
        viewModelScope.launch { repository.updateTimerSeconds(seconds) }
    }
}
