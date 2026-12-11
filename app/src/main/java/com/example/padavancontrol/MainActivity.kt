package com.example.padavancontrol

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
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
import com.example.padavancontrol.network.LocalNetworkAccess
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
        private const val REQUEST_CODE_RUNTIME_PERMISSIONS = 101
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Ask once per launch. A configuration change (rotation) must not
        // re-open the permission prompt over an in-progress login form.
        if (savedInstanceState == null) {
            requestRuntimePermissions()
        }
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

    /**
     * Android 13+ needs POST_NOTIFICATIONS, and Android 17+ (API 37) gates
     * access to LAN devices behind the dangerous ACCESS_LOCAL_NETWORK
     * permission. Without it, HTTP connections to 192.168.x.x are blocked.
     */
    private fun requestRuntimePermissions() {
        val missing = mutableListOf<String>()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            missing.add(Manifest.permission.POST_NOTIFICATIONS)
        }

        if (LocalNetworkAccess.isRequired() && !LocalNetworkAccess.isGranted(this)) {
            missing.add(LocalNetworkAccess.PERMISSION)
        }

        if (missing.isNotEmpty()) {
            ActivityCompat.requestPermissions(
                this,
                missing.toTypedArray(),
                REQUEST_CODE_RUNTIME_PERMISSIONS
            )
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != REQUEST_CODE_RUNTIME_PERMISSIONS) return

        val localNetworkIndex = permissions.indexOf(LocalNetworkAccess.PERMISSION)
        if (localNetworkIndex >= 0 &&
            grantResults.getOrNull(localNetworkIndex) != PackageManager.PERMISSION_GRANTED
        ) {
            Toast.makeText(
                this,
                "Local network access is required to reach the router.",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}
