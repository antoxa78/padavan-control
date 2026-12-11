package com.example.padavancontrol.ui.screens

import com.example.padavancontrol.data.t

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation3.runtime.NavKey
import com.example.padavancontrol.AdminButtonsLed
import com.example.padavancontrol.AdblockSettings
import com.example.padavancontrol.AdminConsole
import com.example.padavancontrol.AdminFirmware
import com.example.padavancontrol.AdminOpMode
import com.example.padavancontrol.AdminServices
import com.example.padavancontrol.AdminSettingsBackup
import com.example.padavancontrol.AdminSystem
import com.example.padavancontrol.CustomDetector
import com.example.padavancontrol.CustomScripts
import com.example.padavancontrol.FirewallGeneral
import com.example.padavancontrol.FirewallMacFilter
import com.example.padavancontrol.FirewallNetfilter
import com.example.padavancontrol.FirewallServicesFilter
import com.example.padavancontrol.FirewallUrlFilter
import com.example.padavancontrol.FirewallDnsIpsetFilter
import com.example.padavancontrol.LanDhcp
import com.example.padavancontrol.LanIp
import com.example.padavancontrol.LanIptv
import com.example.padavancontrol.LanRoute
import com.example.padavancontrol.LanSwitch
import com.example.padavancontrol.LanWol
import com.example.padavancontrol.Settings
import com.example.padavancontrol.UsbCommon
import com.example.padavancontrol.UsbFtp
import com.example.padavancontrol.UsbModem
import com.example.padavancontrol.UsbPrinter
import com.example.padavancontrol.UsbSamba
import com.example.padavancontrol.WanDdns
import com.example.padavancontrol.WanDmz
import com.example.padavancontrol.WanConnection
import com.example.padavancontrol.WanIpv6
import com.example.padavancontrol.WanPortForward
import com.example.padavancontrol.Wifi2gBridge
import com.example.padavancontrol.Wifi2gGeneral
import com.example.padavancontrol.Wifi2gGuest
import com.example.padavancontrol.Wifi2gMacFilter
import com.example.padavancontrol.Wifi2gProfessional
import com.example.padavancontrol.Wifi2gRadius
import com.example.padavancontrol.Wifi5gBridge
import com.example.padavancontrol.Wifi5gGeneral
import com.example.padavancontrol.Wifi5gGuest
import com.example.padavancontrol.Wifi5gMacFilter
import com.example.padavancontrol.Wifi5gProfessional
import com.example.padavancontrol.Wifi5gRadius
import com.example.padavancontrol.theme.ArcherTeal
import com.example.padavancontrol.AdvancedVpn

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdvancedSidebarContent(
    onNavigateToPage: (NavKey) -> Unit,
    modifier: Modifier = Modifier,
    showUsbApplications: Boolean = true,
    isApMode: Boolean = false
) {
    // Accordion expand states
    val expandedStates = remember {
        mutableStateMapOf(
            "wireless2g" to false,
            "wireless5g" to false,
            "lan" to false,
            "wan" to false,
            "firewall" to false,
            "adblock" to false,
            "usb" to false,
            "admin" to false,
            "custom" to false,
            "vpn" to false
        )
    }

    ModalDrawerSheet(
        modifier = modifier.width(300.dp),
        drawerContainerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Spacer(modifier = Modifier.height(24.dp))

            // Sidebar Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Router,
                    contentDescription = null,
                    tint = ArcherTeal,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = t("ADVANCED SETTINGS"),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = ArcherTeal
                    )
                    Text(
                        text = if (isApMode) t("Access Point mode") else t("Router mode"),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(8.dp))

            // App settings. This replaces the old bottom-navigation tab so
            // there is only one Settings entry point in the app.
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavigateToPage(Settings) },
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = null,
                        tint = ArcherTeal,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = t("Settings"),
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = t("Connection, monitoring & about"),
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Category 1: Wireless 2.4GHz
            AccordionCategory(
                title = t("Wireless 2.4GHz"),
                subtitle = t("SSIDs, security, and radio limits"),
                isExpanded = expandedStates["wireless2g"] == true,
                onToggle = { expandedStates["wireless2g"] = !(expandedStates["wireless2g"] ?: false) },
                items = listOf(
                    t("General Settings") to Wifi2gGeneral,
                    t("Guest AP") to Wifi2gGuest,
                    t("Bridge (WDS)") to Wifi2gBridge,
                    t("Wireless MAC Filter") to Wifi2gMacFilter,
                    t("RADIUS Settings") to Wifi2gRadius,
                    t("Professional Parameters") to Wifi2gProfessional
                ),
                onItemClick = onNavigateToPage
            )

            // Category 2: Wireless 5GHz
            AccordionCategory(
                title = t("Wireless 5GHz"),
                subtitle = t("High-speed 5G channels and security"),
                isExpanded = expandedStates["wireless5g"] == true,
                onToggle = { expandedStates["wireless5g"] = !(expandedStates["wireless5g"] ?: false) },
                items = listOf(
                    t("General Settings") to Wifi5gGeneral,
                    t("Guest AP") to Wifi5gGuest,
                    t("Bridge (WDS)") to Wifi5gBridge,
                    t("Wireless MAC Filter") to Wifi5gMacFilter,
                    t("RADIUS Settings") to Wifi5gRadius,
                    t("Professional Parameters") to Wifi5gProfessional
                ),
                onItemClick = onNavigateToPage
            )

            // Category 3: Local Network (LAN)
            AccordionCategory(
                title = t("Local Network (LAN)"),
                subtitle = if (isApMode) {
                    t("LAN address, switch and Wake-on-LAN")
                } else {
                    t("Subnet routing, DHCP lease and IPTV")
                },
                isExpanded = expandedStates["lan"] == true,
                onToggle = { expandedStates["lan"] = !(expandedStates["lan"] ?: false) },
                items = buildList {
                    add(t("LAN IP & Netmask") to LanIp)
                    if (!isApMode) {
                        add(t("DHCP Server Pool") to LanDhcp)
                        add(t("Static Routes") to LanRoute)
                        add(t("IPTV Setup") to LanIptv)
                    }
                    add(t("Ethernet Switch Config") to LanSwitch)
                    add(t("Wake-on-LAN client") to LanWol)
                },
                onItemClick = onNavigateToPage
            )

            // WAN and firewall/NAT settings do not apply while the router is
            // bridged as a plain access point.
            if (!isApMode) {
                // Category 4: Internet Gateway (WAN)
                AccordionCategory(
                    title = t("Internet Gateway (WAN)"),
                    subtitle = t("WAN, IPv6 settings, DMZ & DDNS"),
                    isExpanded = expandedStates["wan"] == true,
                    onToggle = { expandedStates["wan"] = !(expandedStates["wan"] ?: false) },
                    items = listOf(
                        t("Internet Connection") to WanConnection,
                        t("IPv6 Protocol stack") to WanIpv6,
                        t("Port Forwarding (NAT)") to WanPortForward,
                        t("DMZ Host Settings") to WanDmz,
                        t("Dynamic DNS (DDNS)") to WanDdns
                    ),
                    onItemClick = onNavigateToPage
                )

                // Category 5: Security & Firewall
                AccordionCategory(
                    title = t("Security & Firewall"),
                    subtitle = t("Packet filters, MAC / URL blocklists"),
                    isExpanded = expandedStates["firewall"] == true,
                    onToggle = { expandedStates["firewall"] = !(expandedStates["firewall"] ?: false) },
                    items = listOf(
                        t("General Security") to FirewallGeneral,
                        t("Netfilter SPI rules") to FirewallNetfilter,
                        t("URL Web Filter") to FirewallUrlFilter,
                        t("Hardware MAC Filter") to FirewallMacFilter,
                        t("Network Services Filter") to FirewallServicesFilter
                    ),
                    onItemClick = onNavigateToPage
                )
            }

            // Category 5b: Ad Blocking
            AccordionCategory(
                title = t("Ad Blocking"),
                subtitle = t("DNS sinkhole, blocked domains and DoH protection"),
                isExpanded = expandedStates["adblock"] == true,
                onToggle = { expandedStates["adblock"] = !(expandedStates["adblock"] ?: false) },
                items = listOf(
                    t("Adblock Settings") to AdblockSettings,
                    t("DNS Blacklist & DoH Block") to FirewallDnsIpsetFilter
                ),
                onItemClick = onNavigateToPage
            )

            // Category 6: USB Applications
            if (showUsbApplications) {
                AccordionCategory(
                    title = t("USB Applications"),
                    subtitle = if (isApMode) {
                        t("Samba share, FTP share and printer")
                    } else {
                        t("Samba share, FTP share, modems & printer")
                    },
                    isExpanded = expandedStates["usb"] == true,
                    onToggle = { expandedStates["usb"] = !(expandedStates["usb"] ?: false) },
                    items = buildList {
                        add(t("Common Setting") to UsbCommon)
                        add(t("Samba Server Share") to UsbSamba)
                        add(t("FTP Accounts Share") to UsbFtp)
                        if (!isApMode) {
                            add(t("3G/4G USB Modem") to UsbModem)
                        }
                        add(t("LPR Printer Share") to UsbPrinter)
                    },
                    onItemClick = onNavigateToPage
                )
            }

            // Category 7: System Administration
            AccordionCategory(
                title = t("System Administration"),
                subtitle = t("Firmware, password, logs & op modes"),
                isExpanded = expandedStates["admin"] == true,
                onToggle = { expandedStates["admin"] = !(expandedStates["admin"] ?: false) },
                items = listOf(
                    t("System Settings") to AdminSystem,
                    t("SSH / Telnet Services") to AdminServices,
                    t("Operation Mode") to AdminOpMode,
                    t("Firmware Upgrade") to AdminFirmware,
                    t("Settings Backup & Flash") to AdminSettingsBackup,
                    t("Shell Web Console") to AdminConsole,
                    t("Hardware Buttons / LEDs") to AdminButtonsLed
                ),
                onItemClick = onNavigateToPage
            )

            // Category 8: Hacker Customizations
            AccordionCategory(
                title = t("Hacker Customizations"),
                subtitle = if (isApMode) {
                    t("Startup script files")
                } else {
                    t("Startup script files and ping watchdog")
                },
                isExpanded = expandedStates["custom"] == true,
                onToggle = { expandedStates["custom"] = !(expandedStates["custom"] ?: false) },
                items = buildList {
                    add(t("Bash Startup Scripts") to CustomScripts)
                    if (!isApMode) {
                        add(t("Internet Detector") to CustomDetector)
                    }
                },
                onItemClick = onNavigateToPage
            )

            // VPN client traffic needs a WAN, which is unavailable in AP mode.
            if (!isApMode) {
                // Category 9: Virtual Private Network (VPN)
                AccordionCategory(
                    title = t("Virtual Private Network (VPN)"),
                    subtitle = t("VPN client configurations"),
                    isExpanded = expandedStates["vpn"] == true,
                    onToggle = { expandedStates["vpn"] = !(expandedStates["vpn"] ?: false) },
                    items = listOf(
                        t("VPN Client Settings") to AdvancedVpn
                    ),
                    onItemClick = onNavigateToPage
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun AccordionCategory(
    title: String,
    subtitle: String,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    items: List<Pair<String, NavKey>>,
    onItemClick: (NavKey) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(text = subtitle, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                val rotation by animateFloatAsState(targetValue = if (isExpanded) 180f else 0f, label = "arrowRotation")
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowDown,
                    contentDescription = "Expand",
                    tint = ArcherTeal,
                    modifier = Modifier.rotate(rotation)
                )
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                        .padding(bottom = 6.dp)
                ) {
                    items.forEach { (name, route) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onItemClick(route) }
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(RoundedCornerShape(2.5.dp))
                                    .background(ArcherTeal)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = name,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}
