package com.example.padavancontrol.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.padavancontrol.data.models.AdblockConfig
import com.example.padavancontrol.data.models.AdblockSource
import com.example.padavancontrol.data.models.AdblockStatus
import com.example.padavancontrol.data.t
import com.example.padavancontrol.theme.ArcherTeal
import com.example.padavancontrol.ui.viewmodels.AdvancedAdblockViewModel
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdvancedAdblockScreen(
    viewModel: AdvancedAdblockViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var showPresets by remember { mutableStateOf(true) }
    var showResetDialog by remember { mutableStateOf(false) }
    var pauseMinutes by remember { mutableIntStateOf(60) }
    var scheduleError by remember { mutableStateOf<String?>(null) }
    var sourceError by remember { mutableStateOf<String?>(null) }

    var updateHourText by remember(uiState.config.updateHour) {
        mutableStateOf(uiState.config.updateHour.toString())
    }
    var updateMinuteText by remember(uiState.config.updateMinute) {
        mutableStateOf(uiState.config.updateMinute.toString())
    }

    LaunchedEffect(Unit) {
        viewModel.load()
        viewModel.toastMessage.collect { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    val config = uiState.config
    val nowSeconds = System.currentTimeMillis() / 1000
    val isPaused = uiState.status.pausedUntil > nowSeconds

    fun validateAndSyncConfig(): Boolean {
        val hour = updateHourText.trim().toIntOrNull()
        val minute = updateMinuteText.trim().toIntOrNull()

        scheduleError = when {
            hour == null || hour !in 0..23 -> t("Update hour must be between 0 and 23.")
            minute == null || minute !in 0..59 -> t("Update minute must be between 0 and 59.")
            else -> null
        }

        sourceError = uiState.config.extraSources
            .firstOrNull { source ->
                source.isNotBlank() &&
                    !source.trim().startsWith("http://", ignoreCase = true) &&
                    !source.trim().startsWith("https://", ignoreCase = true)
            }
            ?.let { t("Extra source must start with http:// or https://:") + " $it" }

        // Wildcard entries are passed to the router as-is. Padavan accepts
        // patterns such as example.com, *.example.com and ad*example.com, so
        // client-side domain validation must not block saving the form.
        val valid = scheduleError == null && sourceError == null
        if (valid && hour != null && minute != null) {
            viewModel.updateConfig(
                uiState.config.copy(
                    updateHour = hour,
                    updateMinute = minute
                )
            )
        }
        return valid
    }

    fun saveSettings() {
        if (!validateAndSyncConfig()) {
            Toast.makeText(context, t("Please fix the highlighted settings."), Toast.LENGTH_SHORT).show()
            return
        }
        viewModel.save()
    }

    fun updateList() {
        if (isPaused) {
            Toast.makeText(context, t("Adblock is paused. Resume filtering before updating the list."), Toast.LENGTH_SHORT).show()
            return
        }
        if (!validateAndSyncConfig()) {
            Toast.makeText(context, t("Please fix the highlighted settings."), Toast.LENGTH_SHORT).show()
            return
        }
        viewModel.updateList()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(t("Ad Blocking"), fontWeight = FontWeight.Bold, fontSize = 16.sp) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = t("Back"),
                            tint = ArcherTeal
                        )
                    }
                },
                actions = {
                    if (uiState.isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.dp,
                            color = ArcherTeal
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                    } else if (!uiState.isLoading) {
                        IconButton(onClick = { viewModel.load() }) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = t("Reload"),
                                tint = ArcherTeal
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        modifier = modifier
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when {
                uiState.isLoading && uiState.sources.isEmpty() && uiState.errorMessage == null -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(color = ArcherTeal)
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = t("Loading Adblock settings..."),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 14.sp
                        )
                    }
                }

                uiState.errorMessage != null && uiState.sources.isEmpty() && !uiState.isLoading -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = t("Adblock settings are not available"),
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = uiState.errorMessage ?: "",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = t("This router firmware may not include the padavan-4 Adblock component."),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Button(
                            onClick = { viewModel.load() },
                            colors = ButtonDefaults.buttonColors(containerColor = ArcherTeal)
                        ) {
                            Text(t("Retry"))
                        }
                    }
                }

                else -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        uiState.errorMessage?.let { error ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.errorContainer
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = error,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        AdblockStatusCard(
                            config = config,
                            status = uiState.status,
                            isPaused = isPaused
                        )

                        AdblockPauseCard(
                            isPaused = isPaused,
                            pausedUntil = uiState.status.pausedUntil,
                            pauseMinutes = pauseMinutes,
                            enabled = !uiState.isSaving,
                            onPauseMinutesChange = { pauseMinutes = it },
                            onPause = { viewModel.pause(pauseMinutes) },
                            onResume = { viewModel.resume() }
                        )

                        AdblockSection(title = t("General"), icon = Icons.Default.Tune) {
                            AdblockSwitchRow(
                                title = t("Adblock enabled"),
                                checked = config.enabled,
                                onCheckedChange = {
                                    viewModel.updateConfig(config.copy(enabled = it))
                                }
                            )

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                            AdblockDropdown(
                                label = t("Update interval"),
                                value = intervalLabel(config.interval),
                                options = listOf(
                                    "weekly" to t("Weekly"),
                                    "daily" to t("Daily"),
                                    "12h" to t("Every 12 hours"),
                                    "6h" to t("Every 6 hours"),
                                    "off" to t("Disabled")
                                ),
                                onSelected = {
                                    viewModel.updateConfig(config.copy(interval = it))
                                }
                            )

                            Text(
                                text = t("Update time (router local time)"),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = updateHourText,
                                    onValueChange = { raw ->
                                        updateHourText = raw.filter { it.isDigit() }.take(2)
                                        scheduleError = null
                                    },
                                    label = { Text(t("Hour")) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    isError = scheduleError != null,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(":", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                                OutlinedTextField(
                                    value = updateMinuteText,
                                    onValueChange = { raw ->
                                        updateMinuteText = raw.filter { it.isDigit() }.take(2)
                                        scheduleError = null
                                    },
                                    label = { Text(t("Minute")) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    isError = scheduleError != null,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            scheduleError?.let {
                                Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                            }
                            Text(
                                text = t("Automatic updates use the router's local time."),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 11.sp
                            )
                        }

                        AdblockPresetsCard(
                            sources = uiState.sources,
                            expanded = showPresets,
                            enabled = !uiState.isSaving,
                            onToggleExpanded = { showPresets = !showPresets },
                            onToggleSource = { viewModel.toggleSource(it) },
                            onDefaults = { viewModel.useDefaultPresets() },
                            onClear = { viewModel.clearPresets() }
                        )

                        AdblockSection(title = t("Extra source URLs"), icon = Icons.Default.Link) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = t("Blocklist files to download during an update."),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 12.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = { viewModel.addExtraSource() },
                                    enabled = !uiState.isSaving
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(t("Add"))
                                }
                            }

                            if (config.extraSources.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                            RoundedCornerShape(8.dp)
                                        )
                                        .padding(12.dp)
                                ) {
                                    Text(
                                        text = t("No extra source URLs."),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 12.sp
                                    )
                                }
                            } else {
                                config.extraSources.forEachIndexed { index, source ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedTextField(
                                            value = source,
                                            onValueChange = {
                                                viewModel.updateExtraSource(index, it)
                                                sourceError = null
                                            },
                                            placeholder = { Text("https://example.com/hosts.txt") },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                                            isError = sourceError != null,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = {
                                                viewModel.removeExtraSource(index)
                                                sourceError = null
                                            },
                                            enabled = !uiState.isSaving
                                        ) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = t("Remove"),
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                            sourceError?.let {
                                Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                            }
                            Text(
                                text = t("These rows are list URLs, not websites to block. Use the custom domains box for individual sites."),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 11.sp
                            )
                        }

                        AdblockSection(title = t("DNS protection"), icon = Icons.Default.Dns) {
                            AdblockSwitchRow(
                                title = t("Block DNS-over-HTTPS providers"),
                                subtitle = t("Blocks known DoH endpoints and the Firefox canary domain so clients use this resolver."),
                                checked = config.blockDoh,
                                onCheckedChange = { viewModel.updateConfig(config.copy(blockDoh = it)) }
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            AdblockSwitchRow(
                                title = t("Intercept client DNS (AP mode)"),
                                subtitle = t("Redirects DNS from clients on this AP through Adblock. Disable if clients should use their own DNS server."),
                                checked = config.dnsRedirect,
                                onCheckedChange = { viewModel.updateConfig(config.copy(dnsRedirect = it)) }
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            AdblockSwitchRow(
                                title = t("Reject DNS rebinding"),
                                subtitle = t("Rejects upstream answers that point to private IP addresses. May break local hostnames in AP mode."),
                                checked = config.rejectRebind,
                                onCheckedChange = { viewModel.updateConfig(config.copy(rejectRebind = it)) }
                            )
                            Text(
                                text = t("DoH and rebind options are applied when you press Update list. DNS interception is applied when you save settings."),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 11.sp
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Button(
                                onClick = { saveSettings() },
                                modifier = Modifier.weight(1f),
                                enabled = !uiState.isSaving,
                                colors = ButtonDefaults.buttonColors(containerColor = ArcherTeal),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = t("Save settings"),
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }

                            OutlinedButton(
                                onClick = { updateList() },
                                modifier = Modifier.weight(1f),
                                enabled = !uiState.isSaving,
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(t("Update list"), maxLines = 1)
                            }
                        }

                        OutlinedButton(
                            onClick = { showResetDialog = true },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !uiState.isSaving,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(t("Restore defaults"))
                        }

                        if (uiState.isSaving) {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp),
                                color = ArcherTeal
                            )
                        }

                        Text(
                            text = t("Save settings first, then press Update list to rebuild the blocklist."),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }
                }
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text(t("Restore defaults")) },
            text = {
                Text(
                    t("Restore the default sources and schedule? The blocklist is not downloaded until you press Update list.")
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetDialog = false
                        viewModel.restoreDefaults()
                    }
                ) {
                    Text(t("Restore"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text(t("Cancel"))
                }
            }
        )
    }
}

@Composable
private fun AdblockStatusCard(
    config: AdblockConfig,
    status: AdblockStatus,
    isPaused: Boolean
) {
    val phase = status.currentPhase.lowercase()
    val statusText = status.domainStatus.lowercase()

    val badge: Pair<String, Color> = when {
        !config.enabled -> t("Disabled") to Color(0xFFB3261E)
        isPaused -> t("Paused") to Color(0xFFB26A00)
        phase == "downloading" || phase == "merging" || phase == "applying" ->
            t("Updating") to Color(0xFFB26A00)
        phase == "error" || statusText.contains("fail") || statusText.contains("error") ->
            t("Error") to Color(0xFFB3261E)
        status.configDirty -> t("Saved") to Color(0xFF1565C0)
        else -> t("Enabled") to ArcherTeal
    }

    AdblockSection(title = t("Status"), icon = Icons.Default.CheckCircle) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (config.enabled) t("DNS filtering is active") else t("DNS filtering is disabled"),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (isPaused) {
                        t("Filtering is temporarily paused.")
                    } else {
                        t("Blocklist and DNS protection are running on the router.")
                    },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = badge.first,
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .background(badge.second, RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

        AdblockInfoRow(
            label = t("Last build"),
            value = status.lastUpdate.ifBlank { t("never") }
        )
        AdblockInfoRow(
            label = t("Last attempt"),
            value = status.lastAttempt.ifBlank { t("never") }
        )
        if (status.scheduleSummary.isNotBlank()) {
            AdblockInfoRow(label = t("Schedule"), value = status.scheduleSummary)
        }
        if (status.domainStatus.isNotBlank()) {
            AdblockInfoRow(label = t("Domains"), value = status.domainStatus)
        }
        if (status.blockedStats.isNotBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        RoundedCornerShape(8.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Text(
                    text = status.blockedStats,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
        if (status.configDirty) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = Color(0xFFB26A00),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = t("Settings saved. Press Update list to rebuild the blocklist."),
                    color = Color(0xFFB26A00),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun AdblockInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp,
            modifier = Modifier.weight(0.42f)
        )
        Text(
            text = value,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            textAlign = androidx.compose.ui.text.style.TextAlign.End,
            modifier = Modifier.weight(0.58f)
        )
    }
}

@Composable
private fun AdblockPauseCard(
    isPaused: Boolean,
    pausedUntil: Long,
    pauseMinutes: Int,
    enabled: Boolean,
    onPauseMinutesChange: (Int) -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit
) {
    AdblockSection(title = t("Pause filtering"), icon = Icons.Default.PauseCircle) {
        if (isPaused) {
            val until = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                .format(Date(pausedUntil * 1000))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = t("Paused until") + " $until",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = t("Filtering resumes automatically when the pause expires."),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp
                    )
                }
                Button(
                    onClick = onResume,
                    enabled = enabled,
                    colors = ButtonDefaults.buttonColors(containerColor = ArcherTeal),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(t("Resume"), color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        } else {
            Text(
                text = t("Temporarily stop blocking ads without disabling the resolver."),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp
            )
            Text(
                text = t("Pause for"),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AdblockDropdown(
                    label = null,
                    value = pauseLabel(pauseMinutes),
                    options = listOf(
                        "15" to t("15 minutes"),
                        "30" to t("30 minutes"),
                        "60" to t("1 hour"),
                        "120" to t("2 hours"),
                        "240" to t("4 hours"),
                        "480" to t("8 hours"),
                        "1440" to t("24 hours")
                    ),
                    modifier = Modifier.weight(1f),
                    onSelected = { onPauseMinutesChange(it.toIntOrNull() ?: 60) }
                )
                Button(
                    onClick = onPause,
                    enabled = enabled,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB26A00)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Pause,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(t("Pause"), color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
            Text(
                text = t("Filtering resumes automatically when the pause expires."),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
private fun AdblockPresetsCard(
    sources: List<AdblockSource>,
    expanded: Boolean,
    enabled: Boolean,
    onToggleExpanded: () -> Unit,
    onToggleSource: (Int) -> Unit,
    onDefaults: () -> Unit,
    onClear: () -> Unit
) {
    val enabledCount = sources.count { it.enabled }
    AdblockSection(title = t("Preset sources"), icon = Icons.AutoMirrored.Filled.List) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (sources.isEmpty()) {
                        t("No preset sources reported by the router.")
                    } else {
                        "$enabledCount / ${sources.size} " + t("selected")
                    },
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = t("Preset lists are downloaded during an update."),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp
                )
            }
            if (sources.isNotEmpty()) {
                TextButton(onClick = onToggleExpanded) {
                    Text(if (expanded) t("Hide") else t("Show"), fontSize = 12.sp)
                }
            }
        }

        if (sources.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onDefaults, enabled = enabled) {
                    Text(t("Defaults"), fontSize = 12.sp)
                }
                TextButton(onClick = onClear, enabled = enabled) {
                    Text(t("Clear"), fontSize = 12.sp)
                }
            }
        }

        if (expanded && sources.isNotEmpty()) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
            Text(
                text = t("Uncheck a source to remove it from the next build."),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp
            )
            sources.forEach { source ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Checkbox(
                        checked = source.enabled,
                        onCheckedChange = { onToggleSource(source.index) },
                        enabled = enabled,
                        colors = CheckboxDefaults.colors(checkedColor = ArcherTeal)
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(top = 12.dp, bottom = 4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = source.label,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (source.recommended) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = t("Recommended"),
                                    color = Color.White,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .background(ArcherTeal, RoundedCornerShape(50))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = source.url,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 10.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        val details = listOfNotNull(
                            source.lineCount.takeIf { it.isNotBlank() }?.let { "$it " + t("lines") },
                            source.state.takeIf { it.isNotBlank() },
                            source.sourceUpdatedAt.takeIf { it.isNotBlank() }?.let { t("source updated") + " $it" },
                            source.updatedAt.takeIf { it.isNotBlank() }?.let { t("checked") + " $it" }
                        ).joinToString(" · ")
                        if (details.isNotBlank()) {
                            Text(
                                text = details,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 10.sp
                            )
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
            }
        }
    }
}

@Composable
private fun AdblockSection(
    title: String,
    icon: ImageVector? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = ArcherTeal,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = ArcherTeal
                )
            }
            content()
        }
    }
}

@Composable
private fun AdblockSwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = ArcherTeal
            )
        )
    }
}

@Composable
private fun AdblockDropdown(
    label: String?,
    value: String,
    options: List<Pair<String, String>>,
    modifier: Modifier = Modifier,
    onSelected: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (label != null) {
            Text(text = label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
        Box(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                    .clickable { expanded = true }
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = value, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
                Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = null)
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                options.forEach { (key, text) ->
                    DropdownMenuItem(
                        text = { Text(text) },
                        onClick = {
                            onSelected(key)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

private fun intervalLabel(value: String): String = when (value) {
    "weekly" -> t("Weekly")
    "daily" -> t("Daily")
    "12h" -> t("Every 12 hours")
    "6h" -> t("Every 6 hours")
    "off" -> t("Disabled")
    else -> value
}

private fun pauseLabel(minutes: Int): String = when (minutes) {
    15 -> t("15 minutes")
    30 -> t("30 minutes")
    60 -> t("1 hour")
    120 -> t("2 hours")
    240 -> t("4 hours")
    480 -> t("8 hours")
    1440 -> t("24 hours")
    else -> "$minutes " + t("minutes")
}
