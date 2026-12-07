package com.example.padavancontrol.data.models

data class AdblockConfig(
    val enabled: Boolean = true,
    val interval: String = "weekly",
    val updateHour: Int = 4,
    val updateMinute: Int = 15,
    val presetMask: Int = 52,
    val extraSources: List<String> = emptyList(),
    val customDomains: String = "",
    val allowedDomains: String = "",
    val wildcardDomains: String = "",
    val blockDoh: Boolean = true,
    val dnsRedirect: Boolean = true,
    val rejectRebind: Boolean = false
)

data class AdblockSource(
    val index: Int,
    val label: String,
    val url: String,
    val recommended: Boolean = false,
    val enabled: Boolean = false,
    val lineCount: String = "",
    val state: String = "",
    val updatedAt: String = "",
    val sourceUpdatedAt: String = ""
)

data class AdblockStatus(
    val enabled: Boolean = true,
    val pausedUntil: Long = 0L,
    val currentPhase: String = "idle",
    val configDirty: Boolean = false,
    val lastUpdate: String = "",
    val lastAttempt: String = "",
    val blockedStats: String = "",
    val domainStatus: String = "",
    val scheduleSummary: String = ""
)

data class AdblockPage(
    val config: AdblockConfig = AdblockConfig(),
    val sources: List<AdblockSource> = emptyList(),
    val status: AdblockStatus = AdblockStatus()
)
