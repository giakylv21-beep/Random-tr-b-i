package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.data.AiSpotlightRepository
import com.example.data.AppDatabase
import com.example.data.PickHistoryRepository
import com.example.data.SettingsRepository
import com.example.ui.AppShell
import com.example.ui.history.HistoryViewModel
import com.example.ui.picker.CameraPickerViewModel
import com.example.ui.settings.SettingsViewModel
import com.example.ui.theme.GoiBaiAiTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI, ViewModels, or Firebase operations.
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        val db = AppDatabase.getInstance(applicationContext)
        val historyRepository = PickHistoryRepository(db.pickHistoryDao())
        val settingsRepository = SettingsRepository(applicationContext)
        val aiRepository = AiSpotlightRepository()

        val cameraViewModel = ViewModelProvider(
            this,
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return CameraPickerViewModel(
                        application = application,
                        aiRepository = aiRepository,
                        historyRepository = historyRepository,
                        settingsRepository = settingsRepository,
                    ) as T
                }
            }
        )[CameraPickerViewModel::class.java]

        val historyViewModel = ViewModelProvider(
            this,
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return HistoryViewModel(historyRepository) as T
                }
            }
        )[HistoryViewModel::class.java]

        val settingsViewModel = ViewModelProvider(
            this,
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return SettingsViewModel(settingsRepository) as T
                }
            }
        )[SettingsViewModel::class.java]

        setContent {
            GoiBaiAiTheme {
                AppShell(
                    cameraViewModel = cameraViewModel,
                    historyViewModel = historyViewModel,
                    settingsViewModel = settingsViewModel,
                )
            }
        }
    }
}
