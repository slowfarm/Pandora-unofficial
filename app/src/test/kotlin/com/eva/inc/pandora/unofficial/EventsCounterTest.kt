package com.eva.inc.pandora.unofficial

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import com.eva.inc.pandora.unofficial.core.CommandParams
import com.eva.inc.pandora.unofficial.core.DeviceDto
import com.eva.inc.pandora.unofficial.core.LentaEvent
import com.eva.inc.pandora.unofficial.core.LentaItem
import com.eva.inc.pandora.unofficial.core.StatusDto
import com.eva.inc.pandora.unofficial.core.WsClient
import com.eva.inc.pandora.unofficial.ui.main.MainData
import com.eva.inc.pandora.unofficial.ui.main.MainViewModel

/**
 * Счётчик событий на главном экране = количество событий из ленты /api/lenta,
 * он должен увеличиваться при появлении новых событий (WS «event»).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class EventsCounterTest {

    private val device = DeviceDto(id = 1234567890, name = "Demo Car")

    private val fakeData = object : MainData {
        override suspend fun devices(): List<DeviceDto> = listOf(device)
        override suspend fun status(deviceId: Long, ts: Long): Pair<Long, StatusDto?> = 0L to null
        override suspend fun sendCommand(deviceId: Long, command: Int, params: CommandParams?): Unit? = Unit
        override suspend fun wsToken(): String = "token"
        override suspend fun lenta(deviceId: Long): List<LentaItem> = listOf(
            LentaItem(type = 0, time = 2000L, obj = LentaEvent(id = 2L, devId = device.id, eventId1 = 2)),
            LentaItem(type = 0, time = 1000L, obj = LentaEvent(id = 1L, devId = device.id, eventId1 = 1)),
        )
    }

    private lateinit var vm: MainViewModel
    private val mainDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(mainDispatcher)
        vm = MainViewModel(fakeData, WsClient(OkHttpClient(), "wss://example.invalid", { "test" }))
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun demoHasEventsSoCounterIsNotZero() {
        vm.enterDemo()
        assertTrue("в демо счётчик не должен быть 0", vm.ui.value.events.isNotEmpty())
    }

    @Test
    fun wsEventIncrementsCounter() {
        vm.enterDemo()
        val before = vm.ui.value.events.size

        val eventJson = """{"dev_id":1234567890,"dtime":9999999999,"id":777777,"eventid1":4,"type":0,"time":9999999999}"""
        vm.handleWs("event", eventJson, device.id)

        assertEquals(before + 1, vm.ui.value.events.size)
    }

    @Test
    fun wsEventForAnotherDeviceIsIgnored() {
        vm.enterDemo()
        val before = vm.ui.value.events.size

        val otherDevJson = """{"dev_id":1,"dtime":9999999999,"id":888888,"eventid1":4,"type":0,"time":9999999999}"""
        vm.handleWs("event", otherDevJson, device.id)

        assertEquals(before, vm.ui.value.events.size)
    }
}
