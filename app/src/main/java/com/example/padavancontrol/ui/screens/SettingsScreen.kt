package com.example.padavancontrol.ui.screens

import com.example.padavancontrol.data.t

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.widget.Toast
import com.example.padavancontrol.theme.ArcherTeal
import com.example.padavancontrol.network.LocalNetworkAccess
import com.example.padavancontrol.ui.viewmodels.SettingsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onLogout: () -> Unit,
    onMenuClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var intervalExpanded by remember { mutableStateOf(false) }
    var localNetworkGranted by remember { mutableStateOf(LocalNetworkAccess.isGranted(context)) }
    val localNetworkLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        localNetworkGranted = granted
    }
    val appVersion = remember {
        try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        } catch (e: Exception) {
            null
        } ?: "unknown"
    }

    LaunchedEffect(Unit) {
        viewModel.refreshConnectionInfo()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onMenuClick) {
                        Icon(
                            imageVector = Icons.Default.Menu,
                            contentDescription = "Menu",
                            tint = ArcherTeal
                        )
                    }
                },
                title = { Text(t("Settings"), fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = t("Connection Details"),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = ArcherTeal
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = t("Router Name"),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = uiState.routerName.ifBlank {
                            uiState.hardwareModel.takeIf {
                                it.isNotBlank() && !it.equals("UNKNOWN", ignoreCase = true)
                            } ?: t("Padavan Router")
                        },
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = uiState.routerIp,
                        onValueChange = { viewModel.updateRouterIp(it) },
                        label = { Text(t("Router IP")) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        isError = uiState.routerIpError != null,
                        supportingText = uiState.routerIpError?.let { { Text(it) } }
                    )
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = t("Security"),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = ArcherTeal
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                t("Remember Credentials"),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                            Text(
                                t("Save username and password"),
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = uiState.rememberMe,
                            onCheckedChange = { viewModel.updateRememberMe(it) },
                            colors = SwitchDefaults.colors(checkedTrackColor = ArcherTeal)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = t("HTTPS Certificate Trust"),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = t("Reset after a router reflash or certificate change so the new certificate can be trusted."),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    var certResetError by remember { mutableStateOf<String?>(null) }

                    LaunchedEffect(certResetError) {
                        if (certResetError != null) {
                            Toast.makeText(
                                context,
                                certResetError,
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }

                    TextButton(
                        onClick = {
                            certResetError = null
                            try {
                                viewModel.resetCertificateTrust()
                                Toast.makeText(
                                    context,
                                    t("Trusted HTTPS certificates cleared."),
                                    Toast.LENGTH_SHORT
                                ).show()
                            } catch (e: Exception) {
                                certResetError = "Failed to clear trusted certificates: ${e.message ?: e.javaClass.simpleName}"
                            }
                        }
                    ) {
                        Text(t("Reset trusted certificates"), color = ArcherTeal, fontSize = 13.sp)
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = t("Background Router Monitoring"),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = ArcherTeal
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                t("Enable Monitoring"),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                            Text(
                                t("Regularly poll status in background for router alerts"),
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = uiState.monitoringEnabled,
                            onCheckedChange = { viewModel.updateMonitoringEnabled(it) },
                            colors = SwitchDefaults.colors(checkedTrackColor = ArcherTeal)
                        )
                    }

                    if (uiState.monitoringEnabled) {
                        Spacer(modifier = Modifier.height(16.dp))

                        if (!uiState.rememberMe) {
                            Text(
                                text = t("Background monitoring needs Remember Credentials enabled so the worker can sign in."),
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.error
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        if (LocalNetworkAccess.isRequired() && !localNetworkGranted) {
                            Text(
                                text = t("Local network access is required for background monitoring."),
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.error
                            )
                            TextButton(
                                onClick = {
                                    localNetworkLauncher.launch(LocalNetworkAccess.PERMISSION)
                                }
                            ) {
                                Text(
                                    text = t("GRANT ACCESS"),
                                    color = ArcherTeal,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    t("Check Interval"),
                                    fontWeight = FontWeight.Normal,
                                    fontSize = 13.sp
                                )
                                Text(
                                    t("How often router status is polled in the background"),
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Box {
                                TextButton(onClick = { intervalExpanded = true }) {
                                    Text(
                                        "${uiState.monitorIntervalMinutes} min",
                                        color = ArcherTeal,
                                        fontSize = 13.sp
                                    )
                                }
                                DropdownMenu(
                                    expanded = intervalExpanded,
                                    onDismissRequest = { intervalExpanded = false }
                                ) {
                                    listOf(15, 30, 60).forEach { minutes ->
                                        DropdownMenuItem(
                                            text = { Text("$minutes min") },
                                            onClick = {
                                                viewModel.updateMonitorIntervalMinutes(minutes)
                                                intervalExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = t("Notification Triggers"),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    t("WAN Disconnect Alert"),
                                    fontWeight = FontWeight.Normal,
                                    fontSize = 13.sp
                                )
                                Text(
                                    t("Notify when internet drops or IP changes"),
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = uiState.notifyWanDisconnect,
                                onCheckedChange = { viewModel.updateNotifyWanDisconnect(it) },
                                colors = SwitchDefaults.colors(checkedTrackColor = ArcherTeal),
                                modifier = Modifier.scale(0.85f)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    t("New Device Connected Alert"),
                                    fontWeight = FontWeight.Normal,
                                    fontSize = 13.sp
                                )
                                Text(
                                    t("Alert when a new device connects to LAN"),
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = uiState.notifyNewDevice,
                                onCheckedChange = { viewModel.updateNotifyNewDevice(it) },
                                colors = SwitchDefaults.colors(checkedTrackColor = ArcherTeal),
                                modifier = Modifier.scale(0.85f)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    t("High CPU Temperature Alert"),
                                    fontWeight = FontWeight.Normal,
                                    fontSize = 13.sp
                                )
                                Text(
                                    "Alert if router CPU exceeds ${uiState.highTempThreshold}°C",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = uiState.notifyHighTemp,
                                onCheckedChange = { viewModel.updateNotifyHighTemp(it) },
                                colors = SwitchDefaults.colors(checkedTrackColor = ArcherTeal),
                                modifier = Modifier.scale(0.85f)
                            )
                        }

                        if (uiState.notifyHighTemp) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Slider(
                                value = uiState.highTempThreshold.toFloat(),
                                onValueChange = { viewModel.updateHighTempThreshold(it.toInt()) },
                                valueRange = 60f..95f,
                                steps = 6,
                                colors = SliderDefaults.colors(
                                    thumbColor = ArcherTeal,
                                    activeTrackColor = ArcherTeal
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = t("About"),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = ArcherTeal
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Text("Padavan Control v$appVersion", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(
                        "© 2026 Aljayvee V.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Button(
                onClick = onLogout,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(t("DISCONNECT & LOGOUT"), color = Color.White, fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(30.dp))
        }
    }
}
