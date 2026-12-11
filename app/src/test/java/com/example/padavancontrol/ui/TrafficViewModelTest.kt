package com.example.padavancontrol.ui

import com.example.padavancontrol.data.PadavanRepository
import com.example.padavancontrol.ui.viewmodels.TrafficViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when` as whenever

@OptIn(ExperimentalCoroutinesApi::class)
class TrafficViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val repository: PadavanRepository = mock(PadavanRepository::class.java)
    private var viewModel: TrafficViewModel? = null

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        whenever(repository.getTrafficStats()).thenReturn(flowOf(Result.success(
            mapOf("eth3" to Pair(1024L * 1024L * 5, 1024L * 1024L * 2))
        )))
    }

    @After
    fun tearDown() {
        viewModel?.onCleared()
        Dispatchers.resetMain()
    }

    @Test
    fun testInitialStateAndCalculations() = runTest(testDispatcher) {
        val vm = TrafficViewModel(repository) { 1000L + testDispatcher.scheduler.currentTime }
        viewModel = vm
        vm.setPollingEnabled(true)

        // Force polling execution
        testDispatcher.scheduler.runCurrent()

        val state = vm.uiState.value
        assertEquals(1024L * 1024L * 5, state.totalDownloadBytes)
        assertEquals(1024L * 1024L * 2, state.totalUploadBytes)
        assertEquals(1, state.downloadHistory.size)
        assertEquals(1, state.uploadHistory.size)

        vm.onCleared()
    }

    @Test
    fun uploadOnlyInterfaceIsMeasuredAndRemovedInterfacesAreDiscarded() = runTest(testDispatcher) {
        val wan = "WAN" to (20L to 30L)
        whenever(repository.getTrafficStats()).thenReturn(
            flowOf(Result.success(mapOf(wan, "Guest" to (0L to 3000L)))),
            flowOf(Result.success(mapOf(wan, "Guest" to (0L to 12000L)))),
            flowOf(Result.success(mapOf(wan)))
        )
        val vm = TrafficViewModel(repository) { 1000L + testDispatcher.scheduler.currentTime }
        viewModel = vm
        vm.setPollingEnabled(true)
        testDispatcher.scheduler.runCurrent()
        vm.selectInterface("Guest")
        testDispatcher.scheduler.advanceTimeBy(2000)
        testDispatcher.scheduler.runCurrent()
        assertEquals(0.036, vm.uiState.value.currentUploadSpeed, 0.000001)

        testDispatcher.scheduler.advanceTimeBy(2000)
        testDispatcher.scheduler.runCurrent()
        assertEquals("WAN", vm.uiState.value.selectedInterface)
        assertEquals(setOf("WAN"), vm.uiState.value.interfaceStates.keys)
        assertEquals(30L, vm.uiState.value.totalUploadBytes)
        vm.onCleared()
    }
}
