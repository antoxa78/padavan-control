package com.example.padavancontrol.ui

import android.content.ContextWrapper
import android.content.pm.PackageManager
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.padavancontrol.network.LocalNetworkAccess
import com.example.padavancontrol.data.CredentialStore
import com.example.padavancontrol.data.PadavanRepository
import com.example.padavancontrol.ui.screens.LoginScreen
import com.example.padavancontrol.ui.viewmodels.LoginStep
import com.example.padavancontrol.ui.viewmodels.LoginUiState
import com.example.padavancontrol.ui.viewmodels.LoginViewModel
import com.example.padavancontrol.theme.PadavanControlTheme
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when` as whenever

@RunWith(AndroidJUnit4::class)
class LoginFlowTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testLoginScreenDisplayAndInput() {
        val viewModel = mock(LoginViewModel::class.java)

        val stateFlow = MutableStateFlow(
            LoginUiState(
                ipAddress = "192.168.2.2",
                username = "admin",
                password = "admin_password",
                currentStep = LoginStep.CREDENTIALS
            )
        )
        whenever(viewModel.uiState).thenReturn(stateFlow)
        whenever(viewModel.events).thenReturn(MutableSharedFlow())

        composeTestRule.setContent {
            // This tests the already-authorized form with a mock ViewModel;
            // no router connection or device-wide permission grant is needed.
            val context = LocalContext.current
            val authorized = remember(context) {
                object : ContextWrapper(context) {
                    override fun checkPermission(permission: String, pid: Int, uid: Int): Int =
                        if (permission == LocalNetworkAccess.PERMISSION) PackageManager.PERMISSION_GRANTED
                        else super.checkPermission(permission, pid, uid)
                }
            }
            CompositionLocalProvider(LocalContext provides authorized) {
                PadavanControlTheme {
                    LoginScreen(viewModel = viewModel, onLoginSuccess = {})
                }
            }
        }

        // Verify title & prefilled texts exist
        composeTestRule.onNodeWithText("PADAVAN CONTROL").assertExists()
        composeTestRule.onNodeWithText("Router IP Address").assertExists()
        composeTestRule.onNodeWithText("Username").assertExists()
        composeTestRule.onNodeWithText("Password").assertExists()
        composeTestRule.onNodeWithText("CONNECT").assertExists()

        // Test clicking login triggers the viewmodel
        composeTestRule.onNodeWithText("CONNECT").performScrollTo().performClick()
        verify(viewModel).login()
    }

    @Test
    fun manualAddressSurvivesScreenRecreation() {
        val store = mock(CredentialStore::class.java)
        whenever(store.getRouterIp()).thenReturn("192.168.2.2")
        whenever(store.getUsername()).thenReturn("admin")
        whenever(store.isOnboardingCompleted()).thenReturn(true)
        val viewModel = LoginViewModel(mock(PadavanRepository::class.java), store)
        val restoration = StateRestorationTester(composeTestRule)
        restoration.setContent {
            PadavanControlTheme { LoginScreen(viewModel, onLoginSuccess = {}) }
        }
        composeTestRule.onNodeWithText("Set IP Manually").performScrollTo().performClick()
        composeTestRule.runOnIdle { viewModel.updateIpAddress("192.168.9.9") }
        restoration.emulateSavedInstanceStateRestore()
        composeTestRule.onNodeWithText("NEXT").assertExists()
        composeTestRule.onNodeWithText("192.168.9.9").assertExists()
    }
}
