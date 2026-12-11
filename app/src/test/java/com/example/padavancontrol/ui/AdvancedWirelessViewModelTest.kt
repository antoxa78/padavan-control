package com.example.padavancontrol.ui

import com.example.padavancontrol.data.PadavanRepository
import com.example.padavancontrol.data.models.WirelessConfig
import com.example.padavancontrol.ui.viewmodels.AdvancedWirelessViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Test
import org.mockito.Mockito.mock

@OptIn(ExperimentalCoroutinesApi::class)
class AdvancedWirelessViewModelTest {
    @Test
    fun delayedBandResponseCannotReplaceTheCurrentFormOrSave() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val oldPage = "Advanced_Wireless2g_Content.asp"
            val currentPage = "Advanced_Wireless_Content.asp"
            val delayed = MutableSharedFlow<Result<WirelessConfig>>(
                extraBufferCapacity = 1,
                onBufferOverflow = BufferOverflow.DROP_OLDEST
            )
            val current = WirelessConfig(ssid = "5 GHz")
            var savedPage: String? = null
            var savedConfig: WirelessConfig? = null
            var savedBand: Boolean? = null
            val repository = object : PadavanRepository by mock(PadavanRepository::class.java) {
                override fun getWirelessConfig(page: String, is5GHz: Boolean): Flow<Result<WirelessConfig>> =
                    if (is5GHz) flowOf(Result.success(current)) else delayed

                override suspend fun saveWirelessConfig(page: String, config: WirelessConfig, is5GHz: Boolean): Boolean {
                    savedPage = page
                    savedConfig = config
                    savedBand = is5GHz
                    return true
                }
            }

            val vm = AdvancedWirelessViewModel(repository)
            vm.loadConfig(oldPage, false)
            runCurrent()
            vm.loadConfig(currentPage, true)
            runCurrent()

            delayed.tryEmit(Result.success(WirelessConfig(ssid = "2.4 GHz")))
            runCurrent()
            assertEquals(current, vm.uiState.value.config)

            vm.saveConfig(currentPage, true)
            runCurrent()
            assertEquals(currentPage, savedPage)
            assertEquals(current, savedConfig)
            assertEquals(true, savedBand)
        } finally {
            Dispatchers.resetMain()
        }
    }
}
