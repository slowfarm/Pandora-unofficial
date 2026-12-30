package com.eva.inc.pandora.unofficial

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import com.eva.inc.pandora.unofficial.core.Commands
import com.eva.inc.pandora.unofficial.core.CommandParams
import com.eva.inc.pandora.unofficial.core.DeviceDto
import com.eva.inc.pandora.unofficial.core.StatusDto
import com.eva.inc.pandora.unofficial.core.WsClient
import com.eva.inc.pandora.unofficial.ui.main.MainData
import com.eva.inc.pandora.unofficial.ui.main.MainViewModel
import okhttp3.OkHttpClient

/**
 * Регрессия: в продовой сборке сообщение после команды («Команда отправлена»)
 * зависало по центру экрана. Причина — таймер скрытия жил только в демо-ветке
 * sendCommand. Теперь «тост» скрывается через короткую паузу в обоих режимах.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class CommandToastTest {

    private val fakeData = object : MainData {
        override suspend fun devices(): List<DeviceDto> = error("не используется")
        override suspend fun status(deviceId: Long, ts: Long): Pair<Long, StatusDto?> = error("не используется")
        override suspend fun sendCommand(deviceId: Long, command: Int, params: CommandParams?): Unit? = error("не используется")
        override suspend fun wsToken(): String = "token"
        override suspend fun lenta(deviceId: Long): List<com.eva.inc.pandora.unofficial.core.LentaItem> = emptyList()
    }

    private lateinit var vm: MainViewModel
    private val mainDispatcher = kotlinx.coroutines.test.StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(mainDispatcher)
        vm = MainViewModel(
            fakeData,
            WsClient(OkHttpClient(), "wss://example.invalid", { "test" }),
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun toastDisappearsAfterDelay() = runTest(mainDispatcher.scheduler) {
        vm.enterDemo()
        vm.sendCommand(Commands.SECURE_ON)
        runCurrent()

        // Сразу после команды сообщение видно.
        assertNotNull("тост должен появиться после команды", vm.ui.value.commandResult)

        // Через короткую паузу сообщение должно исчезнуть, а не висеть по центру.
        advanceTimeBy(2_000)
        runCurrent()
        assertNull("тост должен исчезнуть", vm.ui.value.commandResult)
    }
}
