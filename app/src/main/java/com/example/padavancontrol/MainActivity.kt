package com.example.padavancontrol

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.padavancontrol.data.SettingsDataStore
import com.example.padavancontrol.monitoring.RouterMonitoringScheduler
import com.example.padavancontrol.theme.PadavanControlTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.launch

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember

class MainActivity : ComponentActivity() {

    companion object {
        private const val REQUEST_CODE_POST_NOTIFICATIONS = 101
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        requestNotificationPermission()
        observeMonitoringPreferences()

        enableEdgeToEdge()
        setContent {
            val settingsDataStore = remember { com.example.padavancontrol.data.SettingsDataStore(applicationContext) }
            val languageMode by settingsDataStore.getAppLanguageMode().collectAsState(initial = "EN_ALL")
            
            // Apply app-side locale: only ZH_MOBILE_ONLY shows Chinese in the Android UI
            com.example.padavancontrol.data.AppLocale.currentLanguage = when (languageMode) {
                "ZH_MOBILE_ONLY" -> "CN"
                else -> "EN" // EN_ALL and ZH_WEB_ONLY both use English in the mobile app
            }

            PadavanControlTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) { MainNavigation() }
            }
        }
    }

    /**
     * Applies the user's monitoring preferences to WorkManager. Collecting the
     * preferences (instead of scheduling a fixed 15-minute job once) makes the
     * enable switch and interval take effect immediately and cancels the job
     * when monitoring is turned off.
     */
    private fun observeMonitoringPreferences() {
        val settingsDataStore = SettingsDataStore(applicationContext)
        lifecycleScope.launch {
            settingsDataStore.getMonitoringPreferences()
                .retryWhen { _, attempt ->
                    delay(1_000L * (attempt + 1).coerceAtMost(60L))
                    true
                }
                .distinctUntilChanged()
                .collect { preferences ->
                    RouterMonitoringScheduler.apply(applicationContext, preferences)
                }
        }
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    REQUEST_CODE_POST_NOTIFICATIONS
                )
            }
        }
    }
}
