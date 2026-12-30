package com.eva.inc.pandora.unofficial

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import com.eva.inc.pandora.unofficial.core.ApiFactory
import com.eva.inc.pandora.unofficial.core.CommandParams
import com.eva.inc.pandora.unofficial.core.DeviceDto
import com.eva.inc.pandora.unofficial.core.LentaEvent
import com.eva.inc.pandora.unofficial.core.LentaItem
import com.eva.inc.pandora.unofficial.core.StatusDto
import com.eva.inc.pandora.unofficial.core.WsClient
import com.eva.inc.pandora.unofficial.ui.events.EventTitles
import com.eva.inc.pandora.unofficial.ui.main.MainData
import com.eva.inc.pandora.unofficial.ui.main.MainViewModel

/**
 * Счётчик событий на главном экране = количество событий, произошедших
 * в ходе текущей сессии: WS «event» + изменения состояния. История
 * /api/lenta в счётчик не попадает.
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
    fun apiHistoryIsNotShownInCounter() = runTest(mainDispatcher.scheduler) {
        // В ленте API есть старые события, но старт приложения не должен
        // наполнять ими счётчик — только события текущей сессии.
        vm.start(null)
        runCurrent()
        assertTrue("старая лента API не должна попадать в счётчик", vm.ui.value.events.isEmpty())
    }

    @Test
    fun demoHasSessionEventsSoCounterIsNotZero() {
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

    @Test
    fun hoodStateChangeIsInCounter() {
        vm.applyStatus(status(0L))
        assertTrue("первый статус — не событие", vm.ui.value.events.isEmpty())

        // Капот (бит 26) — события в ленте нет, берём из смены состояния.
        vm.applyStatus(status(1L shl 26))
        assertEquals(1, vm.ui.value.events.size)
        assertEquals("Капот открыт", vm.ui.value.events.first().obj?.sessionText)
    }

    @Test
    fun disarmAndArmFromWsShowOnceEach() {
        vm.applyStatus(status(1L)) // на охране — базовый статус
        vm.applyStatus(status(0L)) // сняли с охраны (статус)

        // Пришло событие ленты о снятии с охраны — заменяет локальную строку.
        vm.handleWs("event", alarmEventJson(id = 101, eventId1 = 2), device.id)
        // Поставили на охрану: статус, затем событие ленты.
        vm.applyStatus(status(1L))
        vm.handleWs("event", alarmEventJson(id = 102, eventId1 = 1), device.id)

        assertEquals("по одной строке на событие", 2, vm.ui.value.events.size)
        // Формат — из ленты API (id события), а не локальный текст.
        assertEquals(listOf(102L, 101L), vm.ui.value.events.map { it.obj?.id })
        assertEquals(
            listOf("Постановка под охрану", "Снятие с охраны"),
            vm.ui.value.events.map { EventTitles.title(it.type, it.obj?.eventId1) },
        )
    }

    @Test
    fun wsEventIsNotDuplicatedInCounter() {
        vm.enterDemo()
        vm.onNotify = { _, _ -> }
        val before = vm.ui.value.events.size
        val json = alarmEventJson(id = 555, eventId1 = 2)

        vm.handleWs("event", json, device.id)
        vm.handleWs("event", json, device.id)

        assertEquals(before + 1, vm.ui.value.events.size)
    }

    private fun alarmEventJson(id: Long, eventId1: Int) =
        """{"dev_id":1234567890,"dtime":1798654975,"id":$id,"eventid1":$eventId1,"eventid2":3,"type":0,"time":1798654975}"""

    private fun status(bits: Long): StatusDto =
        ApiFactory.json.decodeFromString(StatusDto.serializer(), """{"id":1234567890,"dev_id":1234567890,"bit_state_1":$bits}""")
}
