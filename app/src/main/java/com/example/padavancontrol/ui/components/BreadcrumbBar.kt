package com.example.padavancontrol.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation3.runtime.NavKey
import com.example.padavancontrol.*
import com.example.padavancontrol.data.t

@Composable
fun BreadcrumbBar(
    backStack: List<NavKey>,
    onNavigateToKey: (NavKey) -> Unit,
    modifier: Modifier = Modifier
) {
    // Only show breadcrumbs if we are deep inside navigation (size > 1)
    if (backStack.size <= 1) return

    val currentKey = backStack.lastOrNull()
    if (currentKey == null || 
        currentKey == Login || 
        currentKey == Dashboard || 
        currentKey == Devices || 
        currentKey == Traffic || 
        currentKey == HardwareInfo ||
        currentKey == Settings) {
        return
    }

    val scrollState = rememberScrollState()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(scrollState)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        backStack.forEachIndexed { index, navKey ->
            val label = getLabelForKey(navKey)
            val isLast = index == backStack.size - 1

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = label,
                    fontSize = 12.sp,
                    fontWeight = if (isLast) FontWeight.Bold else FontWeight.Medium,
                    color = if (isLast) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .clickable(enabled = !isLast) {
                            onNavigateToKey(navKey)
                        }
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                )

                if (!isLast) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "separator",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 2.dp)
                    )
                }
            }
        }
    }
}

private fun getLabelForKey(key: NavKey): String {
    return when (key) {
        is Login -> t("Login")
        is Dashboard -> t("Home")
        is Devices -> t("Devices")
        is Traffic -> t("Traffic")
        is HardwareInfo -> t("Hardware")
        is Settings -> t("Settings")
        is ShellConsole -> t("Console")
        is LogViewer -> t("Syslog")
        is TtydWebShell -> t("Web Shell")
        is AdvancedHub -> t("Advanced")
        
        // Wireless 2.4G
        is Wifi2gGeneral -> t("2.4G General")
        is Wifi2gGuest -> t("2.4G Guest")
        is Wifi2gBridge -> t("2.4G Bridge")
        is Wifi2gMacFilter -> t("2.4G MAC Filter")
        is Wifi2gRadius -> t("2.4G RADIUS")
        is Wifi2gProfessional -> t("2.4G Professional")

        // Wireless 5G
        is Wifi5gGeneral -> t("5G General")
        is Wifi5gGuest -> t("5G Guest")
        is Wifi5gBridge -> t("5G Bridge")
        is Wifi5gMacFilter -> t("5G MAC Filter")
        is Wifi5gRadius -> t("5G RADIUS")
        is Wifi5gProfessional -> t("5G Professional")

        // LAN
        is LanIp -> t("LAN IP")
        is LanDhcp -> t("LAN DHCP")
        is LanRoute -> t("Static Route")
        is LanIptv -> t("IPTV")
        is LanSwitch -> t("Switch")
        is LanWol -> t("WOL")

        // WAN
        is WanConnection -> t("WAN Connection")
        is WanIpv6 -> t("WAN IPv6")
        is WanPortForward -> t("Port Forwarding")
        is WanDmz -> t("DMZ")
        is WanDdns -> t("DDNS")

        // Firewall
        is FirewallGeneral -> t("Firewall Security")
        is FirewallNetfilter -> t("Netfilter SPI")
        is FirewallUrlFilter -> t("URL Filter")
        is FirewallMacFilter -> t("MAC Filter")
        is FirewallServicesFilter -> t("Services Filter")
        is FirewallDnsIpsetFilter -> t("Ad Blocking")
        is AdblockSettings -> t("Ad Blocking")

        // USB
        is UsbCommon -> t("USB Settings")
        is UsbSamba -> t("Samba Share")
        is UsbFtp -> t("FTP Share")
        is UsbModem -> t("USB Modem")
        is UsbPrinter -> t("Printer Share")

        // Admin
        is AdminSystem -> t("System Settings")
        is AdminServices -> t("Services")
        is AdminOpMode -> t("Operation Mode")
        is AdminFirmware -> t("Firmware Upgrade")
        is AdminSettingsBackup -> t("Backup Settings")
        is AdminConsole -> t("Console")
        is AdminButtonsLed -> t("Buttons & LEDs")

        // Customization
        is CustomScripts -> t("Startup Scripts")
        is CustomDetector -> t("Internet Watchdog")

        else -> t("Category")
    }
}
