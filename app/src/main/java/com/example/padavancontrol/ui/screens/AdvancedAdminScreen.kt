package com.example.padavancontrol.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.padavancontrol.data.AppLocale
import com.example.padavancontrol.data.PadavanRepository
import com.example.padavancontrol.data.SettingsDataStore
import com.example.padavancontrol.ui.viewmodels.AdvancedAdminViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.padavancontrol.data.models.AdminConfig
import com.example.padavancontrol.theme.ArcherTeal
import com.example.padavancontrol.theme.ArcherWarning
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.asRequestBody
import okio.BufferedSink
import okio.source
import java.io.File
import java.io.IOException

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdvancedAdminScreen(
    section: String, // "System", "Services", "OpMode", "Firmware", "Backup", "ButtonsLed"
    viewModel: AdvancedAdminViewModel,
    repository: PadavanRepository,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    onNavigateToTtydWebShell: () -> Unit = {},
    settingsDataStore: SettingsDataStore? = null
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val pagePath = remember(section) {
        when (section) {
            "System" -> "Advanced_System_Content.asp"
            "Services" -> "Advanced_Services_Content.asp"
            "OpMode" -> "Advanced_OperationMode_Content.asp"
            "Firmware" -> "Advanced_FirmwareUpgrade_Content.asp"
            "Backup" -> "Advanced_SettingBackup_Content.asp"
            "ButtonsLed" -> "Advanced_Tweaks_Content.asp" // Tweaks contains WPS/LED mappings in recent builds
            else -> "Advanced_System_Content.asp"
        }
    }

    val title = remember(section) {
        when (section) {
            "System" -> "Admin - System Settings"
            "Services" -> "Admin - SSH / Telnet Services"
            "OpMode" -> "Admin - Operation Mode"
            "Firmware" -> "Admin - Firmware Upgrade"
            "Backup" -> "Admin - Settings Backup"
            "ButtonsLed" -> "Admin - Buttons & LEDs"
            else -> "Administration"
        }
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.toastMessage.collect { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    // Forms fields
    var timezoneExpanded by remember { mutableStateOf(false) }
    var opModeExpanded by remember { mutableStateOf(false) }
    var wpsModeExpanded by remember { mutableStateOf(false) }
    var ledModeExpanded by remember { mutableStateOf(false) }
    var wpsShortExpanded by remember { mutableStateOf(false) }
    var wpsLongExpanded by remember { mutableStateOf(false) }
    var ledInternetExpanded by remember { mutableStateOf(false) }
    var ledUsbExpanded by remember { mutableStateOf(false) }
    var ledWifiExpanded by remember { mutableStateOf(false) }
    var ledPowerExpanded by remember { mutableStateOf(false) }
    var ledEthernetExpanded by remember { mutableStateOf(false) }
    var httpProtoExpanded by remember { mutableStateOf(false) }
    var httpAccessExpanded by remember { mutableStateOf(false) }
    var stSambaLmbExpanded by remember { mutableStateOf(false) }

    var ntpPeriodExpanded by remember { mutableStateOf(false) }
    var logFloatUiExpanded by remember { mutableStateOf(false) }


    var sshdEnableExpanded by remember { mutableStateOf(false) }
    
    var nvramManualExpanded by remember { mutableStateOf(false) }
    var rstatsStoredExpanded by remember { mutableStateOf(false) }
    var stimeStoredExpanded by remember { mutableStateOf(false) }
    var mtdRwfsMountExpanded by remember { mutableStateOf(false) }

    // Backup & Upgrade file selectors
    var selectedFirmwareUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    var selectedFirmwareName by rememberSaveable { mutableStateOf("") }
    var selectedSettingsUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    var selectedSettingsName by rememberSaveable { mutableStateOf("") }
    var selectedStorageUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    var selectedStorageName by rememberSaveable { mutableStateOf("") }

    var isUploading by remember { mutableStateOf(false) }
    var uploadProgress by remember { mutableFloatStateOf(0f) }
    var uploadStatus by remember { mutableStateOf("") }
    var showUploadDialog by remember { mutableStateOf(false) }

    // Dialog control for storage reset
    var showStorageResetDialog by remember { mutableStateOf(false) }
    var isStorageResetting by remember { mutableStateOf(false) }

    val firmwarePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            selectedFirmwareUri = uri
            selectedFirmwareName = getFileNameHelper(context, uri) ?: "firmware.trx"
        }
    }

    val settingsPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            selectedSettingsUri = uri
            selectedSettingsName = getFileNameHelper(context, uri) ?: "settings.CFG"
        }
    }

    val storagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            selectedStorageUri = uri
            selectedStorageName = getFileNameHelper(context, uri) ?: "storage.TBZ"
        }
    }

    // Passwords management
    var passwordChangeInput by remember { mutableStateOf("") }
    var passwordVerifyInput by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    // Reset settings validation dialog
    var showResetDialog by remember { mutableStateOf(false) }
    var isResetting by remember { mutableStateOf(false) }

    // Mock upgrade checking
    var isCheckingUpgrade by remember { mutableStateOf(false) }

    // Input errors validation
    var sshPortError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }
    var httpPortError by remember { mutableStateOf<String?>(null) }
    var httpsPortError by remember { mutableStateOf<String?>(null) }
    var ttydPortError by remember { mutableStateOf<String?>(null) }

    fun loadConfig() {
        viewModel.loadConfig(pagePath)
    }

    LaunchedEffect(key1 = section) {
        loadConfig()
    }

    fun validateInputs(): Boolean {
        var isValid = true
        sshPortError = null
        passwordError = null
        httpPortError = null
        httpsPortError = null
        ttydPortError = null

        if (section == "System" && passwordChangeInput.isNotEmpty()) {
            if (passwordChangeInput != passwordVerifyInput) {
                passwordError = "Passwords do not match."
                isValid = false
            } else if (passwordChangeInput.length < 5) {
                passwordError = "Password must be at least 5 characters."
                isValid = false
            }
        }

        if (section == "Services") {
            if (uiState.config.enableSsh) {
                val port = uiState.config.sshPort.toIntOrNull()
                if (port == null || port < 1 || port > 65535) {
                    sshPortError = "Invalid port range 1 - 65535"
                    isValid = false
                }
            }
            val httpProto = uiState.config.httpProto
            if (httpProto == "0" || httpProto == "2") {
                val port = uiState.config.httpLanPort.toIntOrNull()
                if (port == null || port < 80 || port > 65535) {
                    httpPortError = "Invalid HTTP port range 80 - 65535"
                    isValid = false
                }
            }
            if (httpProto == "1" || httpProto == "2") {
                val port = uiState.config.httpsLPort.toIntOrNull()
                if (port == null || port < 81 || port > 65535) {
                    httpsPortError = "Invalid HTTPS port range 81 - 65535"
                    isValid = false
                }
            }
            if (httpProto == "2") {
                if (uiState.config.httpLanPort == uiState.config.httpsLPort) {
                    httpsPortError = "HTTP and HTTPS ports must be different"
                    isValid = false
                }
            }
            if (uiState.config.ttydEnable) {
                val port = uiState.config.ttydPort.toIntOrNull()
                if (port == null || port < 1 || port > 65535) {
                    ttydPortError = "Invalid port range 1 - 65535"
                    isValid = false
                }
            }
        }

        return isValid
    }

    fun saveConfig() {
        if (!validateInputs()) {
            Toast.makeText(context, "Please fix form validation errors first.", Toast.LENGTH_SHORT).show()
            return
        }
        val finalConfig = if (section == "System" && passwordChangeInput.isNotEmpty()) {
            uiState.config.copy(adminPass = passwordChangeInput)
        } else {
            uiState.config
        }
        viewModel.updateConfig(finalConfig)
        viewModel.saveConfig(pagePath)
        passwordChangeInput = ""
        passwordVerifyInput = ""
    }

    fun triggerReset() {
        showResetDialog = false
        isResetting = true
        coroutineScope.launch {
            val success = repository.restoreNvramDefaults()
            isResetting = false
            if (success) {
                Toast.makeText(context, "Router is restoring factory defaults and rebooting... 🔄", Toast.LENGTH_LONG).show()
                onNavigateBack()
            } else {
                Toast.makeText(context, "Failed to send reset instruction.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun triggerStorageReset() {
        showStorageResetDialog = false
        isStorageResetting = true
        coroutineScope.launch {
            val success = repository.restoreStorageDefaults()
            isStorageResetting = false
            if (success) {
                Toast.makeText(context, "Internal storage defaults restored. Router is restarting... 🔄", Toast.LENGTH_LONG).show()
                onNavigateBack()
            } else {
                Toast.makeText(context, "Failed to restore internal storage defaults.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun checkFirmwareUpgrade() {
        isCheckingUpgrade = true
        coroutineScope.launch {
            val checkRes = repository.executeCommand(
                "ping -c 2 -W 3 github.com",
                waitForCompletion = true
            )
            isCheckingUpgrade = false
            val reachable = checkRes.contains("bytes from") ||
                checkRes.contains("0% packet loss")
            if (!reachable) {
                Toast.makeText(context, "No internet access to retrieve updates.", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(
                    context,
                    "Internet connection verified. Installed firmware: ${uiState.config.firmwareVersion}. Check the Padavan project site for newer builds.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title, fontWeight = FontWeight.Bold, fontSize = 16.sp) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = ArcherTeal
                        )
                    }
                },
                actions = {
                    if (!uiState.isLoading && !uiState.isSaving) {
                        IconButton(onClick = { viewModel.loadConfig(pagePath) }) {
                            Icon(imageVector = Icons.Default.Refresh, contentDescription = "Reload", tint = ArcherTeal)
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
            val animatedProgress by animateFloatAsState(
                targetValue = uiState.loadProgress,
                animationSpec = tween(durationMillis = 800, easing = LinearEasing),
                label = "loadProgressAnimation"
            )
            val showLoader = uiState.isLoading || animatedProgress < 0.99f

            if (uiState.errorMessage != null) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "Error",
                        tint = Color.Red,
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Error loading settings", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(uiState.errorMessage ?: "", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(
                        onClick = { viewModel.loadConfig(pagePath) },
                        colors = ButtonDefaults.buttonColors(containerColor = ArcherTeal)
                    ) {
                        Text("Retry")
                    }
                }
            } else if (showLoader) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        color = ArcherTeal,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "${(animatedProgress * 100).toInt()}%",
                        color = ArcherTeal,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = uiState.loadStatus.ifEmpty { "Fetching Administration settings..." },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                val scrollState = rememberScrollState()
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .padding(16.dp)
                ) {
                    // Render UI sections
                    when (section) {
                        "System" -> {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 16.dp)
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text("Change Administrator Credentials", fontWeight = FontWeight.Bold, color = ArcherTeal, modifier = Modifier.padding(bottom = 16.dp))

                                    OutlinedTextField(
                                        value = uiState.config.deviceName,
                                        onValueChange = { viewModel.updateConfig(uiState.config.copy(deviceName = it)) },
                                        label = { Text("Device Name") },
                                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                                    )

                                    OutlinedTextField(
                                        value = uiState.config.adminUser,
                                        onValueChange = { viewModel.updateConfig(uiState.config.copy(adminUser = it)) },
                                        label = { Text("Web Console Username") },
                                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                                    )

                                    OutlinedTextField(
                                        value = passwordChangeInput,
                                        onValueChange = { passwordChangeInput = it },
                                        label = { Text("New Login Password") },
                                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                        isError = passwordError != null,
                                        supportingText = passwordError?.let { { Text(it) } },
                                        trailingIcon = {
                                            val text = if (showPassword) "Hide" else "Show"
                                            Text(
                                                text = text,
                                                color = ArcherTeal,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                modifier = Modifier.clickable { showPassword = !showPassword }
                                            )
                                        },
                                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                                    )

                                    if (passwordChangeInput.isNotEmpty()) {
                                        OutlinedTextField(
                                            value = passwordVerifyInput,
                                            onValueChange = { passwordVerifyInput = it },
                                            label = { Text("Re-type Password") },
                                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 16.dp)
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text("NTP System Time Sync", fontWeight = FontWeight.Bold, color = ArcherTeal, modifier = Modifier.padding(bottom = 16.dp))

                                    // Timezone selector
                                    val timezoneOptions = listOf(
                                        "UCT12" to "(GMT-12:00) Eniwetok, Kwajalein",
                                        "UCT11" to "(GMT-11:00) Midway Island, Samoa",
                                        "UCT10" to "(GMT-10:00) Hawaii",
                                        "NAST9NADT" to "(GMT-09:00) Anchorage (Alaska)",
                                        "PST8PDT" to "(GMT-08:00) Pacific Time (USA & Canada)",
                                        "MST7MDT" to "(GMT-07:00) Mountain Time (USA & Canada)",
                                        "CST6CDT_1" to "(GMT-06:00) Central Time (USA & Canada)",
                                        "EST5EDT" to "(GMT-05:00) Eastern Time (USA & Canada)",
                                        "AST4ADT" to "(GMT-04:00) Atlantic Time (Canada)",
                                        "BRT3BRST" to "(GMT-03:00) Brasilia, Sao Paulo",
                                        "UCT2" to "(GMT-02:00) Mid-Atlantic",
                                        "UCT1" to "(GMT-01:00) Cape Verde Is.",
                                        "GMT0BST_1" to "(GMT) Greenwich Mean Time",
                                        "MEZ-1MESZ" to "(GMT+01:00) Amsterdam, Berlin, Bern",
                                        "MET-1METDST_1" to "(GMT+01:00) Madrid, Paris",
                                        "EET-2EETDST" to "(GMT+02:00) Eastern Europe / Ukraine",
                                        "EET-2EETDST_1" to "(GMT+02:00) Helsinki, Riga, Tallinn",
                                        "UTC-3" to "(GMT+03:00) Moscow, St. Petersburg, Volgograd",
                                        "UCT-3_1" to "(GMT+03:00) Minsk, Kuwait, Riyadh",
                                        "UCT-4_1" to "(GMT+04:00) Abu Dhabi, Muscat",
                                        "UTC-5" to "(GMT+05:00) Ekaterinburg",
                                        "UCT-5" to "(GMT+05:00) Islamabad, Karachi, Tashkent",
                                        "UCT-5.30_1" to "(GMT+05:30) Mumbai, New Delhi",
                                        "UCT-6" to "(GMT+06:00) Astana, Dhaka",
                                        "UCT-7" to "(GMT+07:00) Bangkok, Hanoi, Jakarta",
                                        "CST-8" to "(GMT+08:00) Beijing, Hong Kong",
                                        "SST-8" to "(GMT+08:00) Kuala Lumpur, Singapore",
                                        "CCT-8" to "(GMT+08:00) Taipei",
                                        "JST" to "(GMT+09:00) Osaka, Sapporo, Tokyo",
                                        "UCT-9_1" to "(GMT+09:00) Seoul",
                                        "EST-10EDT" to "(GMT+10:00) Canberra, Melbourne, Sydney",
                                        "UTC-10" to "(GMT+10:00) Vladivostok, Magadan",
                                        "UCT-11" to "(GMT+11:00) Solomon Is.",
                                        "NZST-12NZDT" to "(GMT+12:00) Auckland, Wellington"
                                    )
                                    val selectedTzLabel = timezoneOptions.firstOrNull { it.first == uiState.config.timezone }?.second
                                        ?: uiState.config.timezone
                                    Text("GMT Timezone", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.padding(bottom = 8.dp))
                                    Box(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                                                .clickable { timezoneExpanded = true }
                                                .padding(14.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(selectedTzLabel, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
                                            Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = "Dropdown")
                                        }
                                        DropdownMenu(expanded = timezoneExpanded, onDismissRequest = { timezoneExpanded = false }) {
                                            timezoneOptions.forEach { (tzCode, tzLabel) ->
                                                DropdownMenuItem(
                                                    text = { Text(tzLabel) },
                                                    onClick = {
                                                        viewModel.updateConfig(uiState.config.copy(timezone = tzCode))
                                                        timezoneExpanded = false
                                                    }
                                                )
                                            }
                                        }
                                    }

                                    // NTP sync period selector
                                    Text("NTP Synchronization Period", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.padding(bottom = 8.dp))
                                    Box(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                                                .clickable { ntpPeriodExpanded = true }
                                                .padding(14.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            val desc = when (uiState.config.ntpPeriod) {
                                                "6" -> "6 hours"
                                                "12" -> "12 hours"
                                                "24" -> "1 day (*)"
                                                "48" -> "2 days"
                                                "72" -> "3 days"
                                                else -> "1 day (*)"
                                            }
                                            Text(desc, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
                                            Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = "Dropdown")
                                        }
                                        DropdownMenu(expanded = ntpPeriodExpanded, onDismissRequest = { ntpPeriodExpanded = false }) {
                                            DropdownMenuItem(text = { Text("6 hours") }, onClick = { viewModel.updateConfig(uiState.config.copy(ntpPeriod = "6")); ntpPeriodExpanded = false })
                                            DropdownMenuItem(text = { Text("12 hours") }, onClick = { viewModel.updateConfig(uiState.config.copy(ntpPeriod = "12")); ntpPeriodExpanded = false })
                                            DropdownMenuItem(text = { Text("1 day (*)") }, onClick = { viewModel.updateConfig(uiState.config.copy(ntpPeriod = "24")); ntpPeriodExpanded = false })
                                            DropdownMenuItem(text = { Text("2 days") }, onClick = { viewModel.updateConfig(uiState.config.copy(ntpPeriod = "48")); ntpPeriodExpanded = false })
                                            DropdownMenuItem(text = { Text("3 days") }, onClick = { viewModel.updateConfig(uiState.config.copy(ntpPeriod = "72")); ntpPeriodExpanded = false })
                                        }
                                    }

                                    OutlinedTextField(
                                        value = uiState.config.ntpServer1,
                                        onValueChange = { viewModel.updateConfig(uiState.config.copy(ntpServer1 = it)) },
                                        label = { Text("Primary NTP Server") },
                                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                                    )

                                    OutlinedTextField(
                                        value = uiState.config.ntpServer2,
                                        onValueChange = { viewModel.updateConfig(uiState.config.copy(ntpServer2 = it)) },
                                        label = { Text("Backup NTP Server") },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 16.dp)
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text("Miscellaneous System Settings", fontWeight = FontWeight.Bold, color = ArcherTeal, modifier = Modifier.padding(bottom = 16.dp))

                                    OutlinedTextField(
                                        value = uiState.config.logIpAddr,
                                        onValueChange = { viewModel.updateConfig(uiState.config.copy(logIpAddr = it)) },
                                        label = { Text("Remote Log Server IP") },
                                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                                    )

                                    OutlinedTextField(
                                        value = uiState.config.logPort,
                                        onValueChange = { viewModel.updateConfig(uiState.config.copy(logPort = it)) },
                                        label = { Text("Remote Log Server Port") },
                                        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
                                    )

                                    Text("Enable Syslog Floating Toolbar", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.padding(bottom = 8.dp))
                                    Box(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                                                .clickable { logFloatUiExpanded = true }
                                                .padding(14.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            val desc = when (uiState.config.logFloatUi) {
                                                "0" -> "No"
                                                "1" -> "Yes (*)"
                                                "2" -> "Last 100 lines"
                                                else -> "Yes (*)"
                                            }
                                            Text(desc, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
                                            Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = "Dropdown")
                                        }
                                        DropdownMenu(expanded = logFloatUiExpanded, onDismissRequest = { logFloatUiExpanded = false }) {
                                            DropdownMenuItem(text = { Text("No") }, onClick = { viewModel.updateConfig(uiState.config.copy(logFloatUi = "0")); logFloatUiExpanded = false })
                                            DropdownMenuItem(text = { Text("Yes (*)") }, onClick = { viewModel.updateConfig(uiState.config.copy(logFloatUi = "1")); logFloatUiExpanded = false })
                                            DropdownMenuItem(text = { Text("Last 100 lines") }, onClick = { viewModel.updateConfig(uiState.config.copy(logFloatUi = "2")); logFloatUiExpanded = false })
                                        }
                                    }

                                    // ── Language Mode Card ────────────────────────────────
                                    // Observe stored language mode for instant UI sync
                                    val storedLangMode by (settingsDataStore?.getAppLanguageMode()
                                        ?: kotlinx.coroutines.flow.flowOf("EN_ALL"))
                                        .collectAsStateWithLifecycle(initialValue = "EN_ALL")

                                    Text(
                                        "Select WebUI Language",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        modifier = Modifier.padding(bottom = 4.dp)
                                    )
                                    Text(
                                        "Controls language for the router Web UI and/or this mobile app.",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(bottom = 12.dp)
                                    )

                                    // Helper: mode label data
                                    data class LangMode(
                                        val key: String,
                                        val label: String,
                                        val subtitle: String,
                                        val selectLangValue: String,   // sent to router
                                        val appLocale: String          // "EN" or "CN"
                                    )
                                    val langModes = listOf(
                                        LangMode(
                                            key = "EN_ALL",
                                            label = "English",
                                            subtitle = "Both Mobile App & Web UI in English",
                                            selectLangValue = "EN",
                                            appLocale = "EN"
                                        ),
                                        LangMode(
                                            key = "ZH_WEB_ONLY",
                                            label = "中文 (Web UI Only)",
                                            subtitle = "Router Web UI in Chinese, App stays English",
                                            selectLangValue = "CN",
                                            appLocale = "EN"
                                        ),
                                        LangMode(
                                            key = "ZH_MOBILE_ONLY",
                                            label = "中文 (Mobile App Only)",
                                            subtitle = "App UI in Chinese, Router Web UI stays English",
                                            selectLangValue = "EN",
                                            appLocale = "CN"
                                        )
                                    )

                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
                                            .padding(bottom = 4.dp)
                                    ) {
                                        langModes.forEachIndexed { index, mode ->
                                            val isSelected = storedLangMode == mode.key
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .background(
                                                        if (isSelected) ArcherTeal.copy(alpha = 0.08f)
                                                        else Color.Transparent
                                                    )
                                                    .clickable {
                                                        // 1. Update local app locale immediately
                                                        AppLocale.currentLanguage = mode.appLocale
                                                        // 2. Update router config field
                                                        viewModel.updateConfig(
                                                            uiState.config.copy(selectLang = mode.selectLangValue)
                                                        )
                                                        // 3. Persist mode to DataStore
                                                        if (settingsDataStore != null) {
                                                            coroutineScope.launch {
                                                                settingsDataStore.saveAppLanguageMode(mode.key)
                                                            }
                                                        }
                                                    }
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                RadioButton(
                                                    selected = isSelected,
                                                    onClick = {
                                                        AppLocale.currentLanguage = mode.appLocale
                                                        viewModel.updateConfig(
                                                            uiState.config.copy(selectLang = mode.selectLangValue)
                                                        )
                                                        if (settingsDataStore != null) {
                                                            coroutineScope.launch {
                                                                settingsDataStore.saveAppLanguageMode(mode.key)
                                                            }
                                                        }
                                                    },
                                                    colors = RadioButtonDefaults.colors(
                                                        selectedColor = ArcherTeal
                                                    )
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Column {
                                                    Text(
                                                        mode.label,
                                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                                        fontSize = 14.sp,
                                                        color = if (isSelected) ArcherTeal else MaterialTheme.colorScheme.onSurface
                                                    )
                                                    Text(
                                                        mode.subtitle,
                                                        fontSize = 11.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            if (index < langModes.lastIndex) {
                                                androidx.compose.material3.HorizontalDivider(
                                                    color = MaterialTheme.colorScheme.outlineVariant,
                                                    thickness = 1.dp
                                                )
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(16.dp))
                                    // ── End Language Mode Card ────────────────────────────

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column {
                                            Text("Enable Context Help", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                            Text("Show explanatory tooltips on fields click", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                                        }
                                        Switch(
                                            checked = uiState.config.helpEnable,
                                            onCheckedChange = { viewModel.updateConfig(uiState.config.copy(helpEnable = it)) },
                                            colors = SwitchDefaults.colors(checkedThumbColor = ArcherTeal, checkedTrackColor = ArcherTeal.copy(alpha = 0.5f))
                                        )
                                    }
                                }
                            }
                        }

                        "Services" -> {
                            // 1. HTTP Web Server Card
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 16.dp)
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text("HTTP Web Server", fontWeight = FontWeight.Bold, color = ArcherTeal, modifier = Modifier.padding(bottom = 16.dp))

                                    // Protocol Dropdown
                                    Text("Web Access Protocol", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.padding(bottom = 8.dp))
                                    Box(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                                                .clickable { httpProtoExpanded = true }
                                                .padding(14.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            val desc = when (uiState.config.httpProto) {
                                                "0" -> "HTTP Only"
                                                "1" -> "HTTPS Only"
                                                "2" -> "HTTP & HTTPS"
                                                else -> "HTTP Only"
                                            }
                                            Text(desc, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
                                            Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = "Dropdown")
                                        }
                                        DropdownMenu(expanded = httpProtoExpanded, onDismissRequest = { httpProtoExpanded = false }) {
                                            DropdownMenuItem(text = { Text("HTTP Only") }, onClick = { viewModel.updateConfig(uiState.config.copy(httpProto = "0")); httpProtoExpanded = false })
                                            DropdownMenuItem(text = { Text("HTTPS Only") }, onClick = { viewModel.updateConfig(uiState.config.copy(httpProto = "1")); httpProtoExpanded = false })
                                            DropdownMenuItem(text = { Text("HTTP & HTTPS") }, onClick = { viewModel.updateConfig(uiState.config.copy(httpProto = "2")); httpProtoExpanded = false })
                                        }
                                    }

                                    // HTTP Port
                                    if (uiState.config.httpProto == "0" || uiState.config.httpProto == "2") {
                                        OutlinedTextField(
                                            value = uiState.config.httpLanPort,
                                            onValueChange = { viewModel.updateConfig(uiState.config.copy(httpLanPort = it)) },
                                            label = { Text("Port of Web Access from LAN (HTTP)") },
                                            isError = httpPortError != null,
                                            supportingText = httpPortError?.let { { Text(it) } },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
                                        )
                                    }

                                    // HTTPS Port
                                    if (uiState.config.httpProto == "1" || uiState.config.httpProto == "2") {
                                        OutlinedTextField(
                                            value = uiState.config.httpsLPort,
                                            onValueChange = { viewModel.updateConfig(uiState.config.copy(httpsLPort = it)) },
                                            label = { Text("Port of Web Access from LAN (HTTPS)") },
                                            isError = httpsPortError != null,
                                            supportingText = httpsPortError?.let { { Text(it) } },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
                                        )
                                    }

                                    // Access Restrictions Dropdown
                                    Text("Restricting Web Access from LAN", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.padding(bottom = 8.dp))
                                    Box(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                                                .clickable { httpAccessExpanded = true }
                                                .padding(14.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            val desc = when (uiState.config.httpAccess) {
                                                "0" -> "No (Allow All clients)"
                                                "1" -> "Wired clients only"
                                                "2" -> "Wired and MainAP clients"
                                                else -> "No"
                                            }
                                            Text(desc, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
                                            Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = "Dropdown")
                                        }
                                        DropdownMenu(expanded = httpAccessExpanded, onDismissRequest = { httpAccessExpanded = false }) {
                                            DropdownMenuItem(text = { Text("No (Allow All clients)") }, onClick = { viewModel.updateConfig(uiState.config.copy(httpAccess = "0")); httpAccessExpanded = false })
                                            DropdownMenuItem(text = { Text("Wired clients only") }, onClick = { viewModel.updateConfig(uiState.config.copy(httpAccess = "1")); httpAccessExpanded = false })
                                            DropdownMenuItem(text = { Text("Wired and MainAP clients") }, onClick = { viewModel.updateConfig(uiState.config.copy(httpAccess = "2")); httpAccessExpanded = false })
                                        }
                                    }
                                }
                            }

                            // 2. Telnet Console Card
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 16.dp)
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text("Telnet Console Service", fontWeight = FontWeight.Bold, color = ArcherTeal, modifier = Modifier.padding(bottom = 16.dp))

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                                    ) {
                                        Column {
                                            Text("Enable Telnet Daemon", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                            Text("Permit unencrypted terminal link", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                                        }
                                        Switch(
                                            checked = uiState.config.enableTelnet,
                                            onCheckedChange = { viewModel.updateConfig(uiState.config.copy(enableTelnet = it)) },
                                            colors = SwitchDefaults.colors(checkedThumbColor = ArcherTeal, checkedTrackColor = ArcherTeal.copy(alpha = 0.5f))
                                        )
                                    }

                                    if (uiState.config.enableTelnet) {
                                        OutlinedTextField(
                                            value = uiState.config.telnetPort,
                                            onValueChange = { viewModel.updateConfig(uiState.config.copy(telnetPort = it)) },
                                            label = { Text("Telnet Port (Readonly)") },
                                            enabled = false,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }

                            // 3. SSH Console & SFTP Service Card
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 16.dp)
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text("SSH Console & SFTP Service", fontWeight = FontWeight.Bold, color = ArcherTeal, modifier = Modifier.padding(bottom = 16.dp))

                                    Text("Enable SSH Server?", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.padding(bottom = 8.dp))
                                    Box(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                                                .clickable { sshdEnableExpanded = true }
                                                .padding(14.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            val desc = when (uiState.config.sshdEnable) {
                                                "0" -> "No"
                                                "1" -> "Yes"
                                                "2" -> "Yes (authorized_keys only)"
                                                else -> "Yes"
                                            }
                                            Text(desc, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
                                            Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = "Dropdown")
                                        }
                                        DropdownMenu(expanded = sshdEnableExpanded, onDismissRequest = { sshdEnableExpanded = false }) {
                                            DropdownMenuItem(text = { Text("No") }, onClick = { viewModel.updateConfig(uiState.config.copy(sshdEnable = "0", enableSsh = false)); sshdEnableExpanded = false })
                                            DropdownMenuItem(text = { Text("Yes") }, onClick = { viewModel.updateConfig(uiState.config.copy(sshdEnable = "1", enableSsh = true)); sshdEnableExpanded = false })
                                            DropdownMenuItem(text = { Text("Yes (authorized_keys only)") }, onClick = { viewModel.updateConfig(uiState.config.copy(sshdEnable = "2", enableSsh = true)); sshdEnableExpanded = false })
                                        }
                                    }

                                    if (uiState.config.sshdEnable != "0") {
                                        OutlinedTextField(
                                            value = uiState.config.sshPort,
                                            onValueChange = { viewModel.updateConfig(uiState.config.copy(sshPort = it)) },
                                            label = { Text("SSH Port") },
                                            isError = sshPortError != null,
                                            supportingText = sshPortError?.let { { Text(it) } },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                                        )

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                                        ) {
                                            Column {
                                                Text("Enable SFTP Filesystem Mode", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                                Text("Allows encrypted files transfer via SSH subsystem", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                                            }
                                            Switch(
                                                checked = uiState.config.enableSftp,
                                                onCheckedChange = { viewModel.updateConfig(uiState.config.copy(enableSftp = it)) },
                                                colors = SwitchDefaults.colors(checkedThumbColor = ArcherTeal, checkedTrackColor = ArcherTeal.copy(alpha = 0.5f))
                                            )
                                        }
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column {
                                            Text("Enable WebDAV Service", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                            Text("Exposes HTTP file-sharing endpoints for networks", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                                        }
                                        Switch(
                                            checked = uiState.config.enableWebdav,
                                            onCheckedChange = { viewModel.updateConfig(uiState.config.copy(enableWebdav = it)) },
                                            colors = SwitchDefaults.colors(checkedThumbColor = ArcherTeal, checkedTrackColor = ArcherTeal.copy(alpha = 0.5f))
                                        )
                                    }
                                }
                            }

                            // 4. Windows Internet Name Service (WINS) Card
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 16.dp)
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text("WINS Name Service", fontWeight = FontWeight.Bold, color = ArcherTeal, modifier = Modifier.padding(bottom = 16.dp))

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
                                    ) {
                                        Column {
                                            Text("Enable WINS Service", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                            Text("Resolve NetBIOS names on local network", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                                        }
                                        Switch(
                                            checked = uiState.config.winsEnable,
                                            onCheckedChange = { viewModel.updateConfig(uiState.config.copy(winsEnable = it)) },
                                            colors = SwitchDefaults.colors(checkedThumbColor = ArcherTeal, checkedTrackColor = ArcherTeal.copy(alpha = 0.5f))
                                        )
                                    }

                                    if (uiState.config.winsEnable) {
                                        OutlinedTextField(
                                            value = uiState.config.stSambaWorkgroup,
                                            onValueChange = { viewModel.updateConfig(uiState.config.copy(stSambaWorkgroup = it)) },
                                            label = { Text("Workgroup Name") },
                                            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
                                        )

                                        Text("Local Master Browser Mode", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.padding(bottom = 8.dp))
                                        Box(modifier = Modifier.fillMaxWidth()) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                                                    .clickable { stSambaLmbExpanded = true }
                                                    .padding(14.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                val desc = when (uiState.config.stSambaLmb) {
                                                    "0" -> "No"
                                                    "1" -> "Local Master Browser"
                                                    "2" -> "Local & Domain Master Browser"
                                                    else -> "Local Master Browser"
                                                }
                                                Text(desc, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
                                                Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = "Dropdown")
                                            }
                                            DropdownMenu(expanded = stSambaLmbExpanded, onDismissRequest = { stSambaLmbExpanded = false }) {
                                                DropdownMenuItem(text = { Text("No") }, onClick = { viewModel.updateConfig(uiState.config.copy(stSambaLmb = "0")); stSambaLmbExpanded = false })
                                                DropdownMenuItem(text = { Text("Local Master Browser") }, onClick = { viewModel.updateConfig(uiState.config.copy(stSambaLmb = "1")); stSambaLmbExpanded = false })
                                                DropdownMenuItem(text = { Text("Local & Domain Master Browser") }, onClick = { viewModel.updateConfig(uiState.config.copy(stSambaLmb = "2")); stSambaLmbExpanded = false })
                                            }
                                        }
                                    }
                                }
                            }

                            // 5. ttyd Config Card
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 16.dp)
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text("ttyd Web Terminal Service", fontWeight = FontWeight.Bold, color = ArcherTeal, modifier = Modifier.padding(bottom = 16.dp))

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                                    ) {
                                        Column {
                                            Text("Enable ttyd Web Shell", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                            Text("Allows Web access to command shell terminal", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                                        }
                                        Switch(
                                            checked = uiState.config.ttydEnable,
                                            onCheckedChange = { viewModel.updateConfig(uiState.config.copy(ttydEnable = it)) },
                                            colors = SwitchDefaults.colors(checkedThumbColor = ArcherTeal, checkedTrackColor = ArcherTeal.copy(alpha = 0.5f))
                                        )
                                    }

                                    if (uiState.config.ttydEnable) {
                                        OutlinedTextField(
                                            value = uiState.config.ttydPort,
                                            onValueChange = { viewModel.updateConfig(uiState.config.copy(ttydPort = it)) },
                                            label = { Text("ttyd Bind Port") },
                                            isError = ttydPortError != null,
                                            supportingText = ttydPortError?.let { { Text(it) } },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                                        )

                                        Button(
                                            onClick = onNavigateToTtydWebShell,
                                            colors = ButtonDefaults.buttonColors(containerColor = ArcherTeal),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text("Open ttyd Web Shell")
                                        }
                                    }
                                }
                            }

                            // 6. Miscellaneous Services Card
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 16.dp)
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text("Miscellaneous System Services", fontWeight = FontWeight.Bold, color = ArcherTeal, modifier = Modifier.padding(bottom = 16.dp))

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                                    ) {
                                        Column {
                                            Text("Enable vlmcsd (KMS Server)", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                            Text("Activates KMS client licensing on networks", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                                        }
                                        Switch(
                                            checked = uiState.config.vlmcsdEnable,
                                            onCheckedChange = { viewModel.updateConfig(uiState.config.copy(vlmcsdEnable = it)) },
                                            colors = SwitchDefaults.colors(checkedThumbColor = ArcherTeal, checkedTrackColor = ArcherTeal.copy(alpha = 0.5f))
                                        )
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                                    ) {
                                        Column {
                                            Text("Enable napt66 (IPv6 NAT)", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                            Text("Translates IPv6 local addresses after reboot", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                                        }
                                        Switch(
                                            checked = uiState.config.napt66Enable,
                                            onCheckedChange = { viewModel.updateConfig(uiState.config.copy(napt66Enable = it)) },
                                            colors = SwitchDefaults.colors(checkedThumbColor = ArcherTeal, checkedTrackColor = ArcherTeal.copy(alpha = 0.5f))
                                        )
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                                    ) {
                                        Column {
                                            Text("LLTD Service", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                            Text("Link Layer Topology Discovery protocol daemon", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                                        }
                                        Switch(
                                            checked = uiState.config.lltdEnable,
                                            onCheckedChange = { viewModel.updateConfig(uiState.config.copy(lltdEnable = it)) },
                                            colors = SwitchDefaults.colors(checkedThumbColor = ArcherTeal, checkedTrackColor = ArcherTeal.copy(alpha = 0.5f))
                                        )
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                                    ) {
                                        Column {
                                            Text("ASUS Discovery Service", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                            Text("Allows discovery by router utilities", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                                        }
                                        Switch(
                                            checked = uiState.config.adscEnable,
                                            onCheckedChange = { viewModel.updateConfig(uiState.config.copy(adscEnable = it)) },
                                            colors = SwitchDefaults.colors(checkedThumbColor = ArcherTeal, checkedTrackColor = ArcherTeal.copy(alpha = 0.5f))
                                        )
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                                    ) {
                                        Column {
                                            Text("Cron Daemon (Scheduler)", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                            Text("Allows task scheduling via crontabs", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                                        }
                                        Switch(
                                            checked = uiState.config.crondEnable,
                                            onCheckedChange = { viewModel.updateConfig(uiState.config.copy(crondEnable = it)) },
                                            colors = SwitchDefaults.colors(checkedThumbColor = ArcherTeal, checkedTrackColor = ArcherTeal.copy(alpha = 0.5f))
                                        )
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column {
                                            Text("Hardware Watchdog Timer", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                            Text("Automatically reboots router on CPU freeze", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                                        }
                                        Switch(
                                            checked = uiState.config.watchdogCpu,
                                            onCheckedChange = { viewModel.updateConfig(uiState.config.copy(watchdogCpu = it)) },
                                            colors = SwitchDefaults.colors(checkedThumbColor = ArcherTeal, checkedTrackColor = ArcherTeal.copy(alpha = 0.5f))
                                        )
                                    }
                                }
                            }

                            // 7. Cron Scheduler Tasks Card
                            if (uiState.config.crondEnable) {
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 16.dp)
                                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Text("Scheduler tasks (Crontab)", fontWeight = FontWeight.Bold, color = ArcherTeal, modifier = Modifier.padding(bottom = 12.dp))

                                        OutlinedTextField(
                                            value = uiState.config.crontabLogin,
                                            onValueChange = { viewModel.updateConfig(uiState.config.copy(crontabLogin = it)) },
                                            label = { Text("Crontab Entries (one task per line)") },
                                            placeholder = { Text("*/5 * * * * /sbin/ping_watchdog.sh") },
                                            minLines = 4,
                                            maxLines = 10,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }

                        "OpMode" -> {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 16.dp)
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text("Router Operating Mode", fontWeight = FontWeight.Bold, color = ArcherTeal, modifier = Modifier.padding(bottom = 16.dp))

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 16.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(ArcherWarning.copy(alpha = 0.15f))
                                            .border(1.dp, ArcherWarning.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                            .padding(12.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(imageVector = Icons.Default.Warning, contentDescription = "warning", tint = ArcherWarning)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                "CRITICAL: Modifying the operation mode will erase temporary states and automatically REBOOT the physical router! Ensure you are ready.",
                                                color = MaterialTheme.colorScheme.onSurface,
                                                fontSize = 11.sp
                                            )
                                        }
                                    }

                                    Text("Operation Mode Selection", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.padding(bottom = 8.dp))
                                    
                                    val currentMode = uiState.config.opMode
                                    
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { viewModel.updateConfig(uiState.config.copy(opMode = "1")) }
                                            .padding(vertical = 4.dp)
                                    ) {
                                        RadioButton(
                                            selected = currentMode == "1" || currentMode != "3",
                                            onClick = { viewModel.updateConfig(uiState.config.copy(opMode = "1")) },
                                            colors = RadioButtonDefaults.colors(selectedColor = ArcherTeal)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Wireless Radio (default) / Gateway Mode", color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
                                    }
                                    
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { viewModel.updateConfig(uiState.config.copy(opMode = "3")) }
                                            .padding(vertical = 4.dp)
                                    ) {
                                        RadioButton(
                                            selected = currentMode == "3",
                                            onClick = { viewModel.updateConfig(uiState.config.copy(opMode = "3")) },
                                            colors = RadioButtonDefaults.colors(selectedColor = ArcherTeal)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Access Point Mode (AP)", color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
                                    }
                                }
                            }
                        }

                        "Firmware" -> {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 16.dp)
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text("Firmware Upgrade Instructions", fontWeight = FontWeight.Bold, color = ArcherTeal, modifier = Modifier.padding(bottom = 12.dp))
                                    Text("Follow instructions listed below:", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    
                                    val steps = listOf(
                                        "1. Check if any new version of firmware is available on ASUS RT-N56U custom firmware website or here: https://github.com/aljayvee/CleanPadavan-Newifi3",
                                        "2. Download a proper version to your local machine.",
                                        "3. Specify the path and name of the downloaded file in the [New Firmware File].",
                                        "4. Click [Upload] to upload the file to router. Uploading process takes about 2-3 minutes.",
                                        "5. After receiving a correct firmware file, router will automatically start the upgrade process. The system reboots after the upgrading process is finished."
                                    )
                                    steps.forEach { step ->
                                        Text(step, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 2.dp))
                                    }
                                }
                            }

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 16.dp)
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text("Firmware Upgrade Configuration", fontWeight = FontWeight.Bold, color = ArcherTeal, modifier = Modifier.padding(bottom = 16.dp))

                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                                    ) {
                                        Text("Product ID:", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                                        Text(uiState.config.productId.ifEmpty { "RT-N56U" }, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
                                    }

                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                                    ) {
                                        Text("Firmware Version:", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                                        Text(uiState.config.firmwareVersion, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
                                    }

                                    Spacer(modifier = Modifier.height(16.dp))

                                    Text("New Firmware File:", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.padding(bottom = 8.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
                                    ) {
                                        Button(
                                            onClick = { firmwarePicker.launch("*/*") },
                                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurfaceVariant)
                                        ) {
                                            Text("Choose File (.trx)")
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = selectedFirmwareName.ifEmpty { "No file chosen" },
                                            fontSize = 13.sp,
                                            color = if (selectedFirmwareUri != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }

                                    Button(
                                        onClick = {
                                            val uri = selectedFirmwareUri
                                            if (uri != null) {
                                                isUploading = true
                                                uploadProgress = 0f
                                                uploadStatus = "Uploading firmware upgrade..."
                                                showUploadDialog = true
                                                coroutineScope.launch {
                                                    val part = uriToMultipartBodyPartHelper(context, uri, "file")
                                                    if (part == null) {
                                                        showUploadDialog = false
                                                        isUploading = false
                                                        Toast.makeText(context, "Failed to read firmware file.", Toast.LENGTH_SHORT).show()
                                                        return@launch
                                                    }
                                                    val progressJob = launch {
                                                        for (percent in 1..95) {
                                                            delay(80)
                                                            uploadProgress = percent / 100f
                                                        }
                                                    }
                                                    val success = repository.uploadFirmwareUpgrade(part)
                                                    progressJob.cancel()
                                                    uploadProgress = 1.0f
                                                    delay(500)
                                                    showUploadDialog = false
                                                    isUploading = false
                                                    if (success) {
                                                        Toast.makeText(context, "Firmware upgraded successfully! Router is rebooting... 🔄", Toast.LENGTH_LONG).show()
                                                        onNavigateBack()
                                                    } else {
                                                        Toast.makeText(context, "Firmware upgrade failed.", Toast.LENGTH_SHORT).show()
                                                    }
                                                }
                                            } else {
                                                Toast.makeText(context, "Please choose a .trx firmware file first.", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        enabled = selectedFirmwareUri != null && !isUploading,
                                        colors = ButtonDefaults.buttonColors(containerColor = ArcherTeal),
                                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                                    ) {
                                        Text("Upload")
                                    }

                                    Button(
                                        onClick = { checkFirmwareUpgrade() },
                                        enabled = !isCheckingUpgrade,
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurfaceVariant),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        if (isCheckingUpgrade) {
                                            CircularProgressIndicator(color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                                        } else {
                                            Text("Test Internet Connection")
                                        }
                                    }
                                }
                            }

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 16.dp)
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text("Upgrade Process Notes", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp, modifier = Modifier.padding(bottom = 8.dp))
                                    Text(
                                        "Note:\n" +
                                        "For a configuration parameter existing both in the old and new firmware, its setting will be kept during the upgrade process.\n" +
                                        "In case the upgrade process fails, router enters the emergency mode automatically. The LED signals at the front panel will indicate such situation. Use the Firmware Restoration utility on the CD to do system recovery.",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        "Backup" -> {
                            val modelName = uiState.config.productId.ifEmpty { "Router" }

                            fun downloadSettings() {
                                coroutineScope.launch {
                                    val body = repository.downloadSettingsBackup(modelName)
                                    if (body != null) {
                                        try {
                                            val file = withContext(Dispatchers.IO) {
                                                val bytes = body.bytes()
                                                val downloadsDir = context.getExternalFilesDir(android.os.Environment.DIRECTORY_DOWNLOADS)
                                                    ?: context.filesDir
                                                val target = java.io.File(downloadsDir, "Settings_${modelName}.CFG")
                                                target.writeBytes(bytes)
                                                target
                                            }
                                            Toast.makeText(context, "Settings backup saved: ${file.absolutePath}", Toast.LENGTH_LONG).show()
                                        } catch (e: Exception) {
                                            Toast.makeText(context, "Failed to save file: ${e.message}", Toast.LENGTH_SHORT).show()
                                        }
                                    } else {
                                        Toast.makeText(context, "Failed to download settings backup.", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }

                            fun uploadSettingsFile() {
                                val uri = selectedSettingsUri ?: return
                                isUploading = true
                                uploadProgress = 0f
                                uploadStatus = "Uploading settings backup..."
                                showUploadDialog = true
                                coroutineScope.launch {
                                    for (i in 1..10) {
                                        delay(200)
                                        uploadProgress = i * 0.1f
                                    }
                                    val part = uriToMultipartBodyPartHelper(context, uri, "file")
                                    val success = if (part != null) repository.uploadSettingsBackup(part) else false
                                    showUploadDialog = false
                                    isUploading = false
                                    if (success) {
                                        Toast.makeText(context, "Settings restored successfully! Router is rebooting...", Toast.LENGTH_LONG).show()
                                        onNavigateBack()
                                    } else {
                                        Toast.makeText(context, "Failed to restore settings backup.", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }

                            fun downloadStorage() {
                                coroutineScope.launch {
                                    val body = repository.downloadStorageBackup(modelName)
                                    if (body != null) {
                                        try {
                                            val file = withContext(Dispatchers.IO) {
                                                val bytes = body.bytes()
                                                val downloadsDir = context.getExternalFilesDir(android.os.Environment.DIRECTORY_DOWNLOADS)
                                                    ?: context.filesDir
                                                val target = java.io.File(downloadsDir, "Storage_${modelName}.TBZ")
                                                target.writeBytes(bytes)
                                                target
                                            }
                                            Toast.makeText(context, "Storage backup saved: ${file.absolutePath}", Toast.LENGTH_LONG).show()
                                        } catch (e: Exception) {
                                            Toast.makeText(context, "Failed to save file: ${e.message}", Toast.LENGTH_SHORT).show()
                                        }
                                    } else {
                                        Toast.makeText(context, "Failed to download storage backup.", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }

                            fun uploadStorageFile() {
                                val uri = selectedStorageUri ?: return
                                isUploading = true
                                uploadProgress = 0f
                                uploadStatus = "Uploading storage backup..."
                                showUploadDialog = true
                                coroutineScope.launch {
                                    for (i in 1..10) {
                                        delay(200)
                                        uploadProgress = i * 0.1f
                                    }
                                    val part = uriToMultipartBodyPartHelper(context, uri, "file")
                                    val success = if (part != null) repository.uploadStorageBackup(part) else false
                                    showUploadDialog = false
                                    isUploading = false
                                    if (success) {
                                        Toast.makeText(context, "Storage restored successfully!", Toast.LENGTH_LONG).show()
                                    } else {
                                        Toast.makeText(context, "Failed to restore storage backup.", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 16.dp)
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text("Router Settings (NVRAM)", fontWeight = FontWeight.Bold, color = ArcherTeal, modifier = Modifier.padding(bottom = 16.dp))

                                    Button(
                                        onClick = { showResetDialog = true },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC3545)),
                                        enabled = !isResetting,
                                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                                    ) {
                                        if (isResetting) {
                                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp))
                                        } else {
                                            Text("Restore Factory Default Settings ⚠️")
                                        }
                                    }

                                    Button(
                                        onClick = { downloadSettings() },
                                        colors = ButtonDefaults.buttonColors(containerColor = ArcherTeal),
                                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                                    ) {
                                        Text("Save Setting to a File 📤")
                                    }

                                    Text("Restore Settings from a File:", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.padding(bottom = 8.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
                                    ) {
                                        Button(
                                            onClick = { settingsPicker.launch("*/*") },
                                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurfaceVariant)
                                        ) {
                                            Text("Choose File (.CFG)")
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = selectedSettingsName.ifEmpty { "No file chosen" },
                                            fontSize = 13.sp,
                                            color = if (selectedSettingsUri != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    if (selectedSettingsUri != null) {
                                        Button(
                                            onClick = { uploadSettingsFile() },
                                            colors = ButtonDefaults.buttonColors(containerColor = ArcherTeal),
                                            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
                                        ) {
                                            Text("Upload Settings File 📥")
                                        }
                                    }

                                    Text("NVRAM to Flash Memory Committing Mode", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.padding(bottom = 8.dp))
                                    Box(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                                                .clickable { nvramManualExpanded = true }
                                                .padding(14.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            val desc = when (uiState.config.nvramManual) {
                                                "0" -> "Auto Commit on apply"
                                                "1" -> "Manual Commit only"
                                                else -> "Auto Commit on apply"
                                            }
                                            Text(desc, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
                                            Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = "Dropdown")
                                        }
                                        DropdownMenu(expanded = nvramManualExpanded, onDismissRequest = { nvramManualExpanded = false }) {
                                            DropdownMenuItem(text = { Text("Auto Commit on apply") }, onClick = { viewModel.updateConfig(uiState.config.copy(nvramManual = "0")); nvramManualExpanded = false })
                                            DropdownMenuItem(text = { Text("Manual Commit only") }, onClick = { viewModel.updateConfig(uiState.config.copy(nvramManual = "1")); nvramManualExpanded = false })
                                        }
                                    }

                                    Button(
                                        onClick = {
                                            coroutineScope.launch {
                                                val success = repository.commitFlash("commit_nvram")
                                                if (success) {
                                                    Toast.makeText(context, "NVRAM successfully committed to flash memory! 💾", Toast.LENGTH_SHORT).show()
                                                } else {
                                                    Toast.makeText(context, "Failed to commit NVRAM to flash.", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFD7E14)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Commit NVRAM Content to Flash Memory Now 💾")
                                    }
                                }
                            }

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 16.dp)
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text("Router Internal Storage (/etc/storage)", fontWeight = FontWeight.Bold, color = ArcherTeal, modifier = Modifier.padding(bottom = 16.dp))

                                    Button(
                                        onClick = { showStorageResetDialog = true },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC3545)),
                                        enabled = !isStorageResetting,
                                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                                    ) {
                                        if (isStorageResetting) {
                                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp))
                                        } else {
                                            Text("Restore Factory Default Storage ⚠️")
                                        }
                                    }

                                    Button(
                                        onClick = { downloadStorage() },
                                        colors = ButtonDefaults.buttonColors(containerColor = ArcherTeal),
                                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                                    ) {
                                        Text("Save Storage to a Backup File 📤")
                                    }

                                    Text("Restore Storage from a Backup File:", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.padding(bottom = 8.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
                                    ) {
                                        Button(
                                            onClick = { storagePicker.launch("*/*") },
                                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurfaceVariant)
                                        ) {
                                            Text("Choose File (.TBZ)")
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = selectedStorageName.ifEmpty { "No file chosen" },
                                            fontSize = 13.sp,
                                            color = if (selectedStorageUri != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    if (selectedStorageUri != null) {
                                        Button(
                                            onClick = { uploadStorageFile() },
                                            colors = ButtonDefaults.buttonColors(containerColor = ArcherTeal),
                                            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
                                        ) {
                                            Text("Upload Storage File 📥")
                                        }
                                    }

                                    Text("Save Network Traffic History to Internal Storage?", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.padding(bottom = 8.dp))
                                    Box(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                                                .clickable { rstatsStoredExpanded = true }
                                                .padding(14.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            val desc = when (uiState.config.rstatsStored) {
                                                "0" -> "No"
                                                "1" -> "Yes, on shutdown"
                                                "2" -> "Yes, periodically"
                                                else -> "Yes, on shutdown"
                                            }
                                            Text(desc, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
                                            Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = "Dropdown")
                                        }
                                        DropdownMenu(expanded = rstatsStoredExpanded, onDismissRequest = { rstatsStoredExpanded = false }) {
                                            DropdownMenuItem(text = { Text("No") }, onClick = { viewModel.updateConfig(uiState.config.copy(rstatsStored = "0")); rstatsStoredExpanded = false })
                                            DropdownMenuItem(text = { Text("Yes, on shutdown") }, onClick = { viewModel.updateConfig(uiState.config.copy(rstatsStored = "1")); rstatsStoredExpanded = false })
                                            DropdownMenuItem(text = { Text("Yes, periodically") }, onClick = { viewModel.updateConfig(uiState.config.copy(rstatsStored = "2")); rstatsStoredExpanded = false })
                                        }
                                    }

                                    Text("Save Current System Time to Internal Storage?", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.padding(bottom = 8.dp))
                                    Box(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                                                .clickable { stimeStoredExpanded = true }
                                                .padding(14.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            val desc = when (uiState.config.stimeStored) {
                                                "0" -> "No"
                                                "1" -> "Yes, on shutdown & periodically"
                                                else -> "Yes, on shutdown & periodically"
                                            }
                                            Text(desc, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
                                            Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = "Dropdown")
                                        }
                                        DropdownMenu(expanded = stimeStoredExpanded, onDismissRequest = { stimeStoredExpanded = false }) {
                                            DropdownMenuItem(text = { Text("No") }, onClick = { viewModel.updateConfig(uiState.config.copy(stimeStored = "0")); stimeStoredExpanded = false })
                                            DropdownMenuItem(text = { Text("Yes, on shutdown & periodically") }, onClick = { viewModel.updateConfig(uiState.config.copy(stimeStored = "1")); stimeStoredExpanded = false })
                                        }
                                    }

                                    Button(
                                        onClick = {
                                            coroutineScope.launch {
                                                val success = repository.commitFlash("commit_storage")
                                                if (success) {
                                                    Toast.makeText(context, "Storage successfully committed to flash memory! 💾", Toast.LENGTH_SHORT).show()
                                                } else {
                                                    Toast.makeText(context, "Failed to commit storage to flash.", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6F42C1)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Commit Internal Storage to Flash Memory Now 💾")
                                    }
                                }
                            }
                        }

                        "ButtonsLed" -> {
                            // Card 1: WPS Button Action
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 16.dp)
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text("Hardware WPS Button Behavior", fontWeight = FontWeight.Bold, color = ArcherTeal, modifier = Modifier.padding(bottom = 16.dp))

                                    // Short press dropdown
                                    Text("Button Short Press (1 sec)", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.padding(bottom = 8.dp))
                                    Box(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                                                .clickable { wpsShortExpanded = true }
                                                .padding(14.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            val desc = getWpsShortButtonDesc(uiState.config.btnWpsShort)
                                            Text(desc, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
                                            Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = "Dropdown")
                                        }
                                        val shortOptions = listOf("0", "1", "2", "3", "4", "11", "12", "13", "5", "21", "22", "10", "6", "7", "8", "9")
                                        WpsDropdownMenuItems(
                                            expanded = wpsShortExpanded,
                                            options = shortOptions,
                                            descFunc = ::getWpsShortButtonDesc,
                                            onDismiss = { wpsShortExpanded = false },
                                            onSelect = { viewModel.updateConfig(uiState.config.copy(btnWpsShort = it)) }
                                        )
                                    }

                                    // Long press dropdown
                                    Text("Button Long Press (3 sec)", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.padding(bottom = 8.dp))
                                    Box(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                                                .clickable { wpsLongExpanded = true }
                                                .padding(14.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            val desc = getWpsLongButtonDesc(uiState.config.btnWpsLong)
                                            Text(desc, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
                                            Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = "Dropdown")
                                        }
                                        val longOptions = listOf("0", "1", "2", "3", "12", "13", "14", "4", "21", "22", "11", "5", "6", "9", "7", "8", "10", "15")
                                        WpsDropdownMenuItems(
                                            expanded = wpsLongExpanded,
                                            options = longOptions,
                                            descFunc = ::getWpsLongButtonDesc,
                                            onDismiss = { wpsLongExpanded = false },
                                            onSelect = { viewModel.updateConfig(uiState.config.copy(btnWpsLong = it)) }
                                        )
                                    }
                                }
                            }

                            // Card 2: LED Events Mappings
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 16.dp)
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text("Hardware LED Power Mappings", fontWeight = FontWeight.Bold, color = ArcherTeal, modifier = Modifier.padding(bottom = 16.dp))

                                    // Switch for Enable Front LED?
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
                                    ) {
                                        Column {
                                            Text("Enable Front LED?", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                            Text("Global switch for all status lights", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                                        }
                                        Switch(
                                            checked = uiState.config.ledEnable,
                                            onCheckedChange = { viewModel.updateConfig(uiState.config.copy(ledEnable = it)) },
                                            colors = SwitchDefaults.colors(checkedThumbColor = ArcherTeal, checkedTrackColor = ArcherTeal.copy(alpha = 0.5f))
                                        )
                                    }

                                    if (uiState.config.ledEnable) {
                                        // Internet LED
                                        Text("Front LED Internet", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.padding(bottom = 8.dp))
                                        Box(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                                                    .clickable { ledInternetExpanded = true }
                                                    .padding(14.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                val desc = when (uiState.config.ledInternet) {
                                                    "0" -> "Disable"
                                                    "1" -> "Ethernet link WAN"
                                                    "2" -> "Connection to ISP (*)"
                                                    "3" -> "Internet detected"
                                                    else -> "Disable"
                                                }
                                                Text(desc, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
                                                Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = "Dropdown")
                                            }
                                            DropdownMenu(expanded = ledInternetExpanded, onDismissRequest = { ledInternetExpanded = false }) {
                                                DropdownMenuItem(text = { Text("Disable") }, onClick = { viewModel.updateConfig(uiState.config.copy(ledInternet = "0")); ledInternetExpanded = false })
                                                DropdownMenuItem(text = { Text("Ethernet link WAN") }, onClick = { viewModel.updateConfig(uiState.config.copy(ledInternet = "1")); ledInternetExpanded = false })
                                                DropdownMenuItem(text = { Text("Connection to ISP (*)") }, onClick = { viewModel.updateConfig(uiState.config.copy(ledInternet = "2")); ledInternetExpanded = false })
                                                DropdownMenuItem(text = { Text("Internet detected") }, onClick = { viewModel.updateConfig(uiState.config.copy(ledInternet = "3")); ledInternetExpanded = false })
                                            }
                                        }

                                        // USB LED
                                        Text("Front LED USB", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.padding(bottom = 8.dp))
                                        Box(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                                                    .clickable { ledUsbExpanded = true }
                                                    .padding(14.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                val desc = when (uiState.config.ledUsb) {
                                                    "0" -> "Disable"
                                                    "1" -> "USB device ready (*)"
                                                    "2" -> "USB mount Volume"
                                                    "3" -> "USB mount Volume, activity"
                                                    else -> "Disable"
                                                }
                                                Text(desc, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
                                                Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = "Dropdown")
                                            }
                                            DropdownMenu(expanded = ledUsbExpanded, onDismissRequest = { ledUsbExpanded = false }) {
                                                DropdownMenuItem(text = { Text("Disable") }, onClick = { viewModel.updateConfig(uiState.config.copy(ledUsb = "0")); ledUsbExpanded = false })
                                                DropdownMenuItem(text = { Text("USB device ready (*)") }, onClick = { viewModel.updateConfig(uiState.config.copy(ledUsb = "1")); ledUsbExpanded = false })
                                                DropdownMenuItem(text = { Text("USB mount Volume") }, onClick = { viewModel.updateConfig(uiState.config.copy(ledUsb = "2")); ledUsbExpanded = false })
                                                DropdownMenuItem(text = { Text("USB mount Volume, activity") }, onClick = { viewModel.updateConfig(uiState.config.copy(ledUsb = "3")); ledUsbExpanded = false })
                                            }
                                        }

                                        // Wireless LED
                                        Text("Front LED Wireless", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.padding(bottom = 8.dp))
                                        Box(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                                                    .clickable { ledWifiExpanded = true }
                                                    .padding(14.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                val desc = when (uiState.config.ledWifi) {
                                                    "0" -> "Disable"
                                                    "1" -> "Wireless radio ON, activity (*)"
                                                    else -> "Disable"
                                                }
                                                Text(desc, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
                                                Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = "Dropdown")
                                            }
                                            DropdownMenu(expanded = ledWifiExpanded, onDismissRequest = { ledWifiExpanded = false }) {
                                                DropdownMenuItem(text = { Text("Disable") }, onClick = { viewModel.updateConfig(uiState.config.copy(ledWifi = "0")); ledWifiExpanded = false })
                                                DropdownMenuItem(text = { Text("Wireless radio ON, activity (*)") }, onClick = { viewModel.updateConfig(uiState.config.copy(ledWifi = "1")); ledWifiExpanded = false })
                                            }
                                        }

                                        // Power LED
                                        Text("Front LED Power", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.padding(bottom = 8.dp))
                                        Box(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                                                    .clickable { ledPowerExpanded = true }
                                                    .padding(14.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                val desc = when (uiState.config.ledPower) {
                                                    "0" -> "Disable, buttons events"
                                                    "1" -> "Enable, buttons events (*)"
                                                    else -> "Disable, buttons events"
                                                }
                                                Text(desc, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
                                                Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = "Dropdown")
                                            }
                                            DropdownMenu(expanded = ledPowerExpanded, onDismissRequest = { ledPowerExpanded = false }) {
                                                DropdownMenuItem(text = { Text("Disable, buttons events") }, onClick = { viewModel.updateConfig(uiState.config.copy(ledPower = "0")); ledPowerExpanded = false })
                                                DropdownMenuItem(text = { Text("Enable, buttons events (*)") }, onClick = { viewModel.updateConfig(uiState.config.copy(ledPower = "1")); ledPowerExpanded = false })
                                            }
                                        }

                                        // Ethernet Ports LED
                                        Text("Front LED Ethernet", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.padding(bottom = 8.dp))
                                        Box(modifier = Modifier.fillMaxWidth()) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                                                    .clickable { ledEthernetExpanded = true }
                                                    .padding(14.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                val desc = when (uiState.config.ledEthernet) {
                                                    "0" -> "Disable"
                                                    "1" -> "Ethernet link WAN (*)"
                                                    "2" -> "Ethernet link LAN"
                                                    "3" -> "Ethernet link LAN/WAN"
                                                    else -> "Disable"
                                                }
                                                Text(desc, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
                                                Icon(imageVector = Icons.Default.ArrowDropDown, contentDescription = "Dropdown")
                                            }
                                            DropdownMenu(expanded = ledEthernetExpanded, onDismissRequest = { ledEthernetExpanded = false }) {
                                                DropdownMenuItem(text = { Text("Disable") }, onClick = { viewModel.updateConfig(uiState.config.copy(ledEthernet = "0")); ledEthernetExpanded = false })
                                                DropdownMenuItem(text = { Text("Ethernet link WAN (*)") }, onClick = { viewModel.updateConfig(uiState.config.copy(ledEthernet = "1")); ledEthernetExpanded = false })
                                                DropdownMenuItem(text = { Text("Ethernet link LAN") }, onClick = { viewModel.updateConfig(uiState.config.copy(ledEthernet = "2")); ledEthernetExpanded = false })
                                                DropdownMenuItem(text = { Text("Ethernet link LAN/WAN") }, onClick = { viewModel.updateConfig(uiState.config.copy(ledEthernet = "3")); ledEthernetExpanded = false })
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Save / Apply Button (visible for forms that are persistent)
                    if (section != "Firmware" && section != "Backup") {
                        Button(
                            onClick = { saveConfig() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .clip(RoundedCornerShape(12.dp)),
                            colors = ButtonDefaults.buttonColors(containerColor = ArcherTeal),
                            enabled = !uiState.isSaving
                        ) {
                            if (uiState.isSaving) {
                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                            } else {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(imageVector = Icons.Default.Check, contentDescription = "Save")
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Apply Settings", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(24.dp))
                    }
                }
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Confirm NVRAM Factory Reset ⚠️", fontWeight = FontWeight.Bold) },
            text = { Text("Are you absolutely sure you want to restore the router to default factory settings? All configurations, Wi-Fi networks, passwords, and custom scripts will be permanently deleted.") },
            confirmButton = {
                TextButton(onClick = { triggerReset() }) {
                    Text("YES, RESET", color = Color.Red, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }

    if (showStorageResetDialog) {
        AlertDialog(
            onDismissRequest = { showStorageResetDialog = false },
            title = { Text("Confirm Storage Factory Reset ⚠️", fontWeight = FontWeight.Bold) },
            text = { Text("Are you absolutely sure you want to restore the internal storage (/etc/storage) to default factory settings? This will clear all local script profiles, certs, and configurations stored inside internal flash.") },
            confirmButton = {
                TextButton(onClick = { triggerStorageReset() }) {
                    Text("YES, RESET STORAGE", color = Color.Red, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showStorageResetDialog = false }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }

    if (showUploadDialog) {
        AlertDialog(
            onDismissRequest = { /* Cannot dismiss during active upload */ },
            title = { Text(uploadStatus, fontWeight = FontWeight.Bold) },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                    LinearProgressIndicator(
                        progress = { uploadProgress },
                        color = ArcherTeal,
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("${(uploadProgress * 100).toInt()}% uploaded", fontWeight = FontWeight.Bold, color = ArcherTeal)
                }
            },
            confirmButton = {}
        )
    }
}

// Helper methods for file uploads
fun getFileNameHelper(context: android.content.Context, uri: android.net.Uri): String? {
    var result: String? = null
    if (uri.scheme == "content") {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) result = cursor.getString(idx)
            }
        }
    }
    if (result == null) {
        result = uri.path
        val cut = result?.lastIndexOf('/')
        if (cut != null && cut != -1) {
            result = result?.substring(cut + 1)
        }
    }
    return result
}

suspend fun uriToMultipartBodyPartHelper(
    context: android.content.Context,
    uri: android.net.Uri,
    partName: String
): MultipartBody.Part? {
    return withContext(Dispatchers.IO) {
        try {
            val appContext = context.applicationContext
            val filename = getFileNameHelper(appContext, uri) ?: "upload.bin"
            val length = contentLengthOf(appContext, uri)

            val requestBody: RequestBody = if (length > 0) {
                // Stream the content instead of buffering a whole firmware or
                // storage archive in memory.
                object : RequestBody() {
                    override fun contentType() = "application/octet-stream".toMediaTypeOrNull()

                    override fun contentLength() = length

                    override fun writeTo(sink: BufferedSink) {
                        val input = appContext.contentResolver.openInputStream(uri)
                            ?: throw IOException("Unable to open $uri")
                        input.use { sink.writeAll(it.source()) }
                    }
                }
            } else {
                // Unknown size: spool to a cache file so the multipart body has
                // a known Content-Length. Padavan's CGI does not reliably
                // accept chunked uploads.
                val temp = File.createTempFile("padavan_upload_", ".bin", appContext.cacheDir)
                try {
                    val input = appContext.contentResolver.openInputStream(uri)
                        ?: run {
                            temp.delete()
                            return@withContext null
                        }
                    input.use { source ->
                        temp.outputStream().use { target -> source.copyTo(target) }
                    }
                } catch (e: Exception) {
                    temp.delete()
                    throw e
                }

                val fileBody = temp.asRequestBody("application/octet-stream".toMediaTypeOrNull())
                object : RequestBody() {
                    override fun contentType() = fileBody.contentType()

                    override fun contentLength() = temp.length()

                    override fun writeTo(sink: BufferedSink) {
                        try {
                            fileBody.writeTo(sink)
                        } finally {
                            temp.delete()
                        }
                    }
                }
            }

            MultipartBody.Part.createFormData(partName, filename, requestBody)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}

private fun contentLengthOf(context: android.content.Context, uri: android.net.Uri): Long {
    return try {
        context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { descriptor ->
            descriptor.length.takeIf { it > 0 }
        } ?: context.contentResolver.query(
            uri,
            arrayOf(android.provider.OpenableColumns.SIZE),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(android.provider.OpenableColumns.SIZE)
                if (index >= 0 && !cursor.isNull(index)) {
                    cursor.getLong(index).takeIf { it > 0 }
                } else {
                    null
                }
            } else {
                null
            }
        } ?: -1L
    } catch (e: Exception) {
        -1L
    }
}


private fun getWpsShortButtonDesc(value: String): String {
    return when (value) {
        "0" -> "No action"
        "1" -> "Toggle Wi-Fi Radio"
        "2" -> "Toggle Wi-Fi 2.4GHz"
        "3" -> "Toggle Wi-Fi 5GHz"
        "4" -> "Toggle Wi-Fi (Both)"
        "11" -> "Toggle Guest 2.4GHz"
        "12" -> "Toggle Guest 5GHz"
        "13" -> "Toggle Guest (Both)"
        "5" -> "Eject All USBs"
        "21" -> "Eject USB #1"
        "22" -> "Eject USB #2"
        "10" -> "Toggle Front LED"
        "6" -> "Disconnect WAN"
        "7" -> "Reconnect WAN"
        "8" -> "Toggle WAN"
        "9" -> "Run Custom Script"
        else -> "No action"
    }
}

private fun getWpsLongButtonDesc(value: String): String {
    return when (value) {
        "0" -> "No action"
        "1" -> "Toggle Wi-Fi 2.4GHz"
        "2" -> "Toggle Wi-Fi 5GHz"
        "3" -> "Toggle Wi-Fi (Both)"
        "12" -> "Toggle Guest 2.4GHz"
        "13" -> "Toggle Guest 5GHz"
        "14" -> "Toggle Guest (Both)"
        "4" -> "Eject All USBs"
        "21" -> "Eject USB #1"
        "22" -> "Eject USB #2"
        "11" -> "Toggle Front LED"
        "5" -> "Disconnect WAN"
        "6" -> "Reconnect WAN"
        "9" -> "Toggle WAN"
        "7" -> "Router Reboot"
        "8" -> "Router Shutdown"
        "10" -> "Run Custom Script"
        "15" -> "Reset Settings"
        else -> "No action"
    }
}

@Composable
fun WpsDropdownMenuItems(
    expanded: Boolean,
    options: List<String>,
    descFunc: (String) -> String,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        options.forEach { opt ->
            DropdownMenuItem(
                text = { Text(descFunc(opt)) },
                onClick = {
                    onSelect(opt)
                    onDismiss()
                }
            )
        }
    }
}
