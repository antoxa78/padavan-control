package com.example.padavancontrol.ui

import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.padavancontrol.data.models.LanClient
import com.example.padavancontrol.ui.screens.AccordionCategory
import com.example.padavancontrol.ui.screens.AdvancedSidebarContent
import com.example.padavancontrol.theme.PadavanControlTheme
import com.example.padavancontrol.Wifi2gGeneral
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AdvancedFlowIntegrationTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testAccordionExpansion() {
        var clickedRoute: Any? = null

        composeTestRule.setContent {
            PadavanControlTheme {
                AccordionCategory(
                    title = "Wireless 2.4GHz",
                    subtitle = "SSIDs and security configurations",
                    isExpanded = true,
                    onToggle = {},
                    items = listOf(
                        "General Settings" to Wifi2gGeneral
                    ),
                    onItemClick = { clickedRoute = it }
                )
            }
        }

        // Verify title is displayed
        composeTestRule.onNodeWithText("Wireless 2.4GHz").assertExists()

        // Verify general settings is displayed when expanded
        composeTestRule.onNodeWithText("General Settings").assertExists()

        // Perform click and check route callback
        composeTestRule.onNodeWithText("General Settings").performClick()
        assert(clickedRoute == Wifi2gGeneral)
    }

    @Test
    fun testApModeHidesWanAndDhcpSettings() {
        composeTestRule.setContent {
            PadavanControlTheme {
                AdvancedSidebarContent(
                    onNavigateToPage = {},
                    showUsbApplications = true,
                    isApMode = true
                )
            }
        }

        composeTestRule.onNodeWithText("Access Point mode").assertExists()
        composeTestRule.onNodeWithText("Internet Gateway (WAN)").assertDoesNotExist()
        composeTestRule.onNodeWithText("Security & Firewall").assertDoesNotExist()
        composeTestRule.onNodeWithText("Virtual Private Network (VPN)").assertDoesNotExist()
        composeTestRule.onNodeWithText("Ad Blocking").assertExists()

        composeTestRule.onNodeWithText("Local Network (LAN)").performClick()
        composeTestRule.onNodeWithText("LAN IP & Netmask").assertExists()
        composeTestRule.onNodeWithText("DHCP Server Pool").assertDoesNotExist()
    }

    @Test
    fun testRouterModeShowsWanAndDhcpSettings() {
        composeTestRule.setContent {
            PadavanControlTheme {
                AdvancedSidebarContent(
                    onNavigateToPage = {},
                    showUsbApplications = true,
                    isApMode = false
                )
            }
        }

        composeTestRule.onNodeWithText("Router mode").assertExists()
        composeTestRule.onNodeWithText("Internet Gateway (WAN)").assertExists()
        composeTestRule.onNodeWithText("Security & Firewall").assertExists()
        composeTestRule.onNodeWithText("Virtual Private Network (VPN)").assertExists()

        composeTestRule.onNodeWithText("Local Network (LAN)").performClick()
        composeTestRule.onNodeWithText("DHCP Server Pool").assertExists()
    }
}
