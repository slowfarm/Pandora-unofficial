package com.eva.inc.pandora.unofficial

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.setMain
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import com.eva.inc.pandora.unofficial.core.ApiFactory
import com.eva.inc.pandora.unofficial.core.CommandParams
import com.eva.inc.pandora.unofficial.core.Commands
import com.eva.inc.pandora.unofficial.core.DeviceDto
import com.eva.inc.pandora.unofficial.core.StatusDto
import com.eva.inc.pandora.unofficial.core.WsClient
import com.eva.inc.pandora.unofficial.ui.main.MainData
import com.eva.inc.pandora.unofficial.ui.main.MainViewModel

/**
 * Проверяет, что ViewModel зовёт onNotify (системные уведомления):
 *  - при смене состояния (двигатель завёлся, охрана снята);
 *  - после результата команды.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class NotificationTest {

    private val fakeData = object : MainData {
        override suspend fun devices(): List<DeviceDto> = error("не используется")
        override suspend fun status(deviceId: Long, ts: Long): Pair<Long, StatusDto?> = error("не используется")
        override suspend fun sendCommand(deviceId: Long, command: Int, params: CommandParams?): Unit? = Unit
        override suspend fun wsToken(): String = "token"
        override suspend fun lenta(deviceId: Long): List<com.eva.inc.pandora.unofficial.core.LentaItem> = emptyList()
    }

    private lateinit var vm: MainViewModel
    private val notes = mutableListOf<String>()
    private val mainDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(mainDispatcher)
        vm = MainViewModel(fakeData, WsClient(OkHttpClient(), "wss://example.invalid", { "test" }))
        vm.onNotify = { _, text -> notes += text }
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun status(bits: Long): StatusDto =
        ApiFactory.json.decodeFromString(StatusDto.serializer(), """{"id":1,"dev_id":1,"bit_state_1":$bits}""")

    @Test
    fun engineStartSendsNotification() {
        // Первый статус — базовый, событий не порождает.
        vm.applyStatus(status(0L))
        assertTrue("первый статус не должен уведомлять", notes.isEmpty())

        // Бит 2 — двигатель: 0 -> 4.
        vm.applyStatus(status(1L shl 2))
        assertTrue("ожидалось уведомление о запуске двигателя: $notes", notes.contains("Двигатель запущен"))
    }

    @Test
    fun alarmDisarmSendsNotification() {
        vm.applyStatus(status(1L shl 0)) // охрана включена — базовый статус
        vm.applyStatus(status(0L))       // сняли с охраны
        assertTrue("ожидалось уведомление о снятии охраны: $notes", notes.contains("Охрана снята"))
    }

    @Test
    fun commandResultSendsNotification() = kotlinx.coroutines.test.runTest(mainDispatcher.scheduler) {
        vm.enterDemo()
        vm.sendCommand(Commands.SECURE_OFF)
        runCurrent()
        assertTrue("ожидалось уведомление о команде: $notes", notes.any { it.isNotBlank() })
    }
}
