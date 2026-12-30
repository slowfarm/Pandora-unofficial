package com.eva.inc.pandora.unofficial.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import com.eva.inc.pandora.unofficial.core.ApiException
import com.eva.inc.pandora.unofficial.core.ApiFactory
import com.eva.inc.pandora.unofficial.core.CommandParams
import com.eva.inc.pandora.unofficial.core.DeviceDto
import com.eva.inc.pandora.unofficial.core.DeviceState
import com.eva.inc.pandora.unofficial.core.LentaEvent
import com.eva.inc.pandora.unofficial.core.LentaItem
import com.eva.inc.pandora.unofficial.core.LentaPaging
import com.eva.inc.pandora.unofficial.core.PandoraRepository
import com.eva.inc.pandora.unofficial.core.StateEvent
import com.eva.inc.pandora.unofficial.core.StatusDto
import com.eva.inc.pandora.unofficial.core.UnauthorizedException
import com.eva.inc.pandora.unofficial.core.WsClient
import com.eva.inc.pandora.unofficial.core.WsEvent
import com.eva.inc.pandora.unofficial.core.demoSessionEvents
import com.eva.inc.pandora.unofficial.core.detectStateEvents
import com.eva.inc.pandora.unofficial.core.mergeOver
import com.eva.inc.pandora.unofficial.core.stateEventText
import com.eva.inc.pandora.unofficial.ui.events.EventTitles

data class MainUiState(
    val demo: Boolean = false,
    val devices: List<DeviceDto> = emptyList(),
    val currentDevice: DeviceDto? = null,
    val status: StatusDto? = null,
    val state: DeviceState? = null,
    val loading: Boolean = false,
    val error: String? = null,
    val wsConnected: Boolean = false,
    val commandSending: Int? = null,
    val commandResult: String? = null,
    val lastSync: Long = 0L,
    /**
     * События ТЕКУЩЕЙ сессии (для счётчика на главном экране и BottomSheet):
     * только те, что пришли по WebSocket «event» / изменениям состояния
     * за время, пока открыто приложение. Старые события из /api/lenta
     * сюда не попадают — история есть во вкладке «События».
     */
    val events: List<LentaItem> = emptyList(),
)

/**
 * Что MainViewModel нужно от кучи «изнанки», чтобы его логику можно было
 * проверить без Android-зависимостей (SessionManager/DataStore). Реальная
 * реализация — [PandoraRepository], передаётся из MainActivity.
 */
interface MainData {
    suspend fun devices(): List<DeviceDto>
    suspend fun status(deviceId: Long, ts: Long): Pair<Long, StatusDto?>
    suspend fun sendCommand(deviceId: Long, command: Int, params: CommandParams? = null): Unit?
    suspend fun wsToken(): String
    /** Первая страница ленты событий устройства. */
    suspend fun lenta(deviceId: Long): List<LentaItem>
}

private class RepositoryData(private val repo: PandoraRepository) : MainData {
    override suspend fun devices() = repo.devices()
    override suspend fun status(deviceId: Long, ts: Long) = repo.status(deviceId, ts)
    override suspend fun sendCommand(deviceId: Long, command: Int, params: CommandParams?): Unit? =
        repo.sendCommand(deviceId, command, params)
    override suspend fun wsToken(): String = repo.wsToken()
    override suspend fun lenta(deviceId: Long): List<LentaItem> = repo.lenta(deviceId, to = null)
}

class MainViewModel(
    private val repository: MainData,
    private val wsClient: WsClient,
) : ViewModel() {

    constructor(repository: PandoraRepository, wsClient: WsClient) :
        this(RepositoryData(repository), wsClient)

    private val _ui = MutableStateFlow(MainUiState())
    val ui: StateFlow<MainUiState> = _ui.asStateFlow()

    /**
     * Колбэк для системных уведомлений (задаётся из MainActivity через Notifier).
     * Вынесен в поле, а не в конструктор, чтобы не тащить Android-зависимости
     * в юнит-тесты ViewModel.
     */
    var onNotify: ((title: String, text: String) -> Unit)? = null

    private var wsJob: Job? = null
    private var toastJob: Job? = null

    private companion object {
        const val TOAST_DURATION_MS = 1800L

        /** Сколько событий сессии держим в счётчике главного экрана. */
        const val MAX_SESSION_EVENTS = 100
    }

    /**
     * Переход в демо-режим: только локальные данные, никаких сетевых вызовов.
     * Лента /api/lenta в демо не показывается в счётчике — только события сессии.
     */
    fun enterDemo() {
        wsJob?.cancel()
        _ui.value = demoState().copy(demo = true, events = demoSessionEvents())
    }

    /**
     * Применяет новый статус и уведомляет о значимых изменениях состояния
     * (двигатель, охрана, багажник, тревога). Каждое такое изменение — это
     * и системное уведомление, и запись в счётчике главного экрана.
     */
    internal fun applyStatus(
        status: StatusDto?,
        lastSync: Long = _ui.value.lastSync,
    ) {
        val prevState = _ui.value.state
        val next = DeviceState.from(status)
        val events = detectStateEvents(prevState, next)
        _ui.value = _ui.value.copy(
            status = status,
            state = next,
            lastSync = lastSync,
        )
        // Каждое изменение состояния — уведомление и строка в счётчике.
        // Если вслед за ним придёт то же событие из WS «event», строка будет
        // заменена событием ленты (см. replaceSupersededStateEvent) — одна
        // строка на одно событие.
        events.forEach { event -> notifySessionEvent(event) }
    }

    /**
     * Единая точка для событий сессии: системное уведомление + запись в счётчик
     * главного экрана одним и тем же текстом. То, что уходит в уведомления,
     * ровно то и появляется в списке.
     */
    private fun notifySessionEvent(event: StateEvent, eventId: Long? = null) {
        val text = sessionEventLabel(event)
        onNotify?.invoke(deviceName, text)
        if (_ui.value.demo) return
        val now = System.currentTimeMillis() / 1000
        addSessionEvent(
            LentaItem(
                type = 0,
                time = now,
                obj = LentaEvent(
                    id = eventId,
                    dtime = now,
                    eventId1 = eventIdOf(event),
                    eventId2 = eventId2Of(event),
                    devId = _ui.value.currentDevice?.id,
                    type = 0,
                    sessionText = text,
                    localSession = true,
                ),
            ),
            dedupe = false,
        )
    }

    private val deviceName: String
        get() = _ui.value.currentDevice?.name ?: _ui.value.currentDevice?.model ?: "Автомобиль"

    /** Текст события из WS в том же виде, что и в строке счётчика (и в уведомлении). */
    private fun sessionEventTitle(item: LentaItem): String {
        val e = item.obj
        val isService = item.type == 1
        val id1 = if (isService) e?.type else e?.eventId1
        val id2 = if (isService) {
            if (e?.type == 5) e?.values?.direction else e?.values?.event
        } else {
            e?.eventId2
        }
        val title = EventTitles.sessionTitle(item.type, id1, e?.sessionText) ?: EventTitles.UNKNOWN
        val subtitle = EventTitles.subtitle(item.type, id1, id2)
        return if (subtitle != null) "$title: $subtitle" else title
    }

    /**
     * Добавляет событие в счётчик сессии (новые — сверху). Дубль из ленты API
     * отсекается по [LentaPaging.key] — но два одинаковых события состояния
     * в одну секунду (сняли и поставили на охрану) сохраняются оба: у каждого
     * свой порядковый номер [eventSeq]. Обработчик WS сравнивает по базовому ключу.
     */
    private fun addSessionEvent(item: LentaItem, dedupe: Boolean) {
        val base = LentaPaging.key(item)
        val known = _ui.value.events.mapTo(HashSet()) { baseKeyOf(it) }
        if (dedupe && base in known) return
        val e = item.obj
        val tagged = item.copy(
            obj = e?.copy(id = e.id ?: ++eventSeq),
        )
        _ui.value = _ui.value.copy(
            events = (listOf(tagged) + _ui.value.events).take(MAX_SESSION_EVENTS),
        )
    }

    /**
     * Событие ленты пришло вслед за сменой состояния. Убирает из счётчика
     * «локальную» запись с тем же смыслом (охрана, двигатель, тревога, багажник),
     * чтобы в списке осталась одна строка — с данными ленты API.
     */
    private fun replaceSupersededStateEvent(item: LentaItem) {
        val ev = item.obj ?: return
        val id1 = if (item.type == 1) ev.type else ev.eventId1
        val stateEvent = when (id1) {
            1 -> StateEvent.ALARM_ARMED
            2 -> StateEvent.ALARM_DISARMED
            4 -> StateEvent.ENGINE_STARTED
            5 -> StateEvent.ENGINE_STOPPED
            3 -> StateEvent.ALARM_TRIGGERED
            17 -> StateEvent.TRUNK_OPENED
            else -> null
        } ?: return
        val current = _ui.value.events
        val index = current.indexOfFirst {
            it.obj?.localSession == true && it.obj.sessionText == sessionEventLabel(stateEvent)
        }
        if (index < 0) return
        _ui.value = _ui.value.copy(events = current.toMutableList().apply { removeAt(index) })
    }

    /** Базовый ключ события для дедупликации (без порядкового номера). */
    private fun baseKeyOf(item: LentaItem): String = LentaPaging.key(item)

    private var eventSeq = 0L

    /** Короткий текст события сессии (в строке счётчика / BottomSheet). */
    private fun sessionEventLabel(event: StateEvent): String = when (event) {
        StateEvent.ALARM_RESET -> "Тревога сброшена"
        StateEvent.TRUNK_CLOSED -> "Багажник закрыт"
        StateEvent.HOOD_OPENED -> "Капот открыт"
        StateEvent.HOOD_CLOSED -> "Капот закрыт"
        else -> stateEventText(event)
    }

    /** eventid2 (подзаголовок в ленте, см. EventTitles) — источник события. */
    private fun eventId2Of(event: StateEvent): Int? = when (event) {
        StateEvent.TRUNK_CLOSED, StateEvent.HOOD_OPENED, StateEvent.HOOD_CLOSED -> 12
        else -> null
    }

    /** eventid1 из ленты (см. EventTitles) для события смены состояния. */
    private fun eventIdOf(event: StateEvent): Int = when (event) {
        StateEvent.ENGINE_STARTED -> 4
        StateEvent.ENGINE_STOPPED -> 5
        StateEvent.ALARM_ARMED -> 1
        StateEvent.ALARM_DISARMED -> 2
        StateEvent.TRUNK_OPENED -> 17
        StateEvent.ALARM_TRIGGERED -> 3
        StateEvent.TRUNK_CLOSED, StateEvent.HOOD_OPENED,
        StateEvent.HOOD_CLOSED, StateEvent.ALARM_RESET -> 3
    }

    fun start(initialDeviceId: Long?) {
        viewModelScope.launch {
            _ui.value = _ui.value.copy(loading = true, error = null)
            try {
                val devices = repository.devices()
                val current = devices.firstOrNull { it.id == initialDeviceId } ?: devices.firstOrNull()
                _ui.value = _ui.value.copy(devices = devices, currentDevice = current, loading = false)
                if (current != null) {
                    loadStatus(current.id)
                    loadEvents(current.id)
                    startWs(current.id)
                }
            } catch (e: UnauthorizedException) {
                _ui.value = _ui.value.copy(loading = false, error = e.message ?: "Сессия истекла")
            } catch (e: ApiException) {
                e.printStackTrace()
                _ui.value = _ui.value.copy(loading = false, error = e.message ?: "Ошибка загрузки")
            }
        }
    }

    fun selectDevice(device: DeviceDto) {
        if (_ui.value.demo) return
        if (_ui.value.currentDevice?.id == device.id) return
        wsJob?.cancel()
        _ui.value = _ui.value.copy(currentDevice = device, status = null, state = null, error = null)
        viewModelScope.launch {
            loadStatus(device.id)
            loadEvents(device.id)
            startWs(device.id)
        }
    }

    fun refresh() {
        if (_ui.value.demo) return
        val id = _ui.value.currentDevice?.id ?: return
        viewModelScope.launch {
            loadStatus(id)
            loadEvents(id)
        }
    }

    private suspend fun loadStatus(deviceId: Long) {
        try {
            val (ts, st) = repository.status(deviceId, 0L)
            if (st != null) {
                applyStatus(st, lastSync = ts)
            }
        } catch (e: UnauthorizedException) {
            _ui.value = _ui.value.copy(error = e.message ?: "Сессия истекла")
        } catch (e: ApiException) {
            _ui.value = _ui.value.copy(error = e.message)
        }
    }

    /**
     * Лента из /api/lenta в счётчик главного экрана НЕ попадает: счётчик показывает
     * только события, произошедшие в ходе текущей сессии (см. [MainUiState.events]).
     * История ленты доступна во вкладке «События».
     */
    private suspend fun loadEvents(deviceId: Long) {
        // Намеренно ничего не загружаем: старые события из API не должны
        // показываться в счётчике на главном экране.
    }

    private fun startWs(deviceId: Long) {
        wsJob?.cancel()
        wsJob = viewModelScope.launch {
            try {
                val token = repository.wsToken()
                wsClient.connect(token)
                    .retryWhen { cause, attempt ->
                        _ui.value = _ui.value.copy(wsConnected = false)
                        if (attempt >= 5) false else {
                            delay((attempt + 1) * 2000L)
                            true
                        }
                    }
                    .catch { _ui.value = _ui.value.copy(wsConnected = false) }
                    .collect { event ->
                        when (event) {
                            is WsEvent.Connected -> _ui.value = _ui.value.copy(wsConnected = true)
                            is WsEvent.Closed -> _ui.value = _ui.value.copy(wsConnected = false)
                            is WsEvent.Failure -> _ui.value = _ui.value.copy(wsConnected = false)
                            is WsEvent.Message -> handleWs(event.type, event.data, deviceId)
                        }
                    }
            } catch (e: UnauthorizedException) {
                _ui.value = _ui.value.copy(error = e.message)
            } catch (_: Exception) {
            }
        }
    }

    internal fun handleWs(type: String, data: String, deviceId: Long) {
        when (type) {
            "state", "initial-state" -> {
                val st = runCatching {
                    ApiFactory.json.decodeFromString(StatusDto.serializer(), data)
                }.getOrNull() ?: return
                val devId = st.id ?: st.devId
                if (devId != null && devId != deviceId) return
                // WS «state» — частичное обновление: приходят только изменившиеся поля.
                // Как в оригинале (WsAlarmStatusMapper), отсутствующие поля берём из
                // предыдущего статуса, иначе координаты, CAN (давление в шинах) и т.п.
                // пропадают после любого сообщения.
                val merged = if (type == "initial-state") st else st.mergeOver(_ui.value.status)
                applyStatus(merged, lastSync = System.currentTimeMillis())
            }
            "command" -> {
                val result = runCatching {
                    Json.parseToJsonElement(data)
                }.getOrNull()
                val obj = result as? kotlinx.serialization.json.JsonObject
                val devId = obj?.get("dev_id")?.let { runCatching { it.toString().toLong() }.getOrNull() }
                if (devId != null && devId != deviceId) return
                val resultCode = obj?.get("result")?.let { runCatching { it.toString().toInt() }.getOrNull() }
                _ui.value = _ui.value.copy(
                    commandSending = null,
                    commandResult = when (resultCode) {
                        0 -> "Команда выполнена"
                        null -> "Команда отправлена"
                        else -> "Команда доставлена, результат: $resultCode"
                    },
                )
                scheduleToastDismiss()
            }
            "event" -> {
                // Новое событие из WS (произошло прямо сейчас, в ходе сессии):
                // добавляем в список счётчика. Время — момент получения, если
                // в сообщении оно не указано.
                val ev = runCatching {
                    ApiFactory.json.decodeFromString(LentaEvent.serializer(), data)
                }.getOrNull() ?: return
                if (ev.devId != null && ev.devId != deviceId) return
                val time = ev.time ?: ev.dtime ?: (System.currentTimeMillis() / 1000)
                val item = LentaItem(type = ev.type ?: 0, time = time, obj = ev)
                // Уже есть в счётчике — не дублируем.
                if (baseKeyOf(item) in _ui.value.events.mapTo(HashSet()) { baseKeyOf(it) }) return
                // Событие пришло из ленты: если по смене состояния за последние
                // секунды уже стоит запись того же типа (например, «Охрана снята»),
                // заменяем её этим событием — одна строка на одно событие.
                replaceSupersededStateEvent(item)
                // Новое событие сессии: системное уведомление + строка в счётчике.
                onNotify?.invoke(deviceName, sessionEventTitle(item))
                addSessionEvent(item, dedupe = true)
            }
        }
    }

    fun sendCommand(command: Int, params: CommandParams? = null) {
        if (_ui.value.demo) {
            // Демо-режим: команда только имитируется локально, на сервер ничего не уходит.
            val st = _ui.value.status
            val newBits = st?.bitState1?.let { simulate(it, command) } ?: st?.bitState1
            val newStatus = if (st != null && newBits != null) st.copy(bitState1 = newBits) else st
            val resultText = demoResultText(command)
            _ui.value = _ui.value.copy(
                status = newStatus,
                state = DeviceState.from(newStatus),
                commandSending = null,
                commandResult = resultText,
            )
            // Как в GWM: сообщение показывается кратко и исчезает.
            scheduleToastDismiss()
            notifyCommandResult(resultText)
            return
        }
        val deviceId = _ui.value.currentDevice?.id ?: return
        if (_ui.value.commandSending != null) return
        _ui.value = _ui.value.copy(commandSending = command, commandResult = null)
        viewModelScope.launch {
            try {
                repository.sendCommand(deviceId, command, params)
                _ui.value = _ui.value.copy(commandSending = null, commandResult = "Команда отправлена")
                scheduleToastDismiss()
                notifyCommandResult("Команда отправлена")
            } catch (e: UnauthorizedException) {
                _ui.value = _ui.value.copy(commandSending = null, error = e.message ?: "Сессия истекла")
            } catch (e: ApiException) {
                _ui.value = _ui.value.copy(commandSending = null, commandResult = e.message)
                scheduleToastDismiss()
                notifyCommandResult(e.message)
            }
        }
    }

    /** Системное уведомление о результате команды (если задан onNotify). */
    private fun notifyCommandResult(text: String?) {
        val body = text?.takeIf { it.isNotBlank() } ?: return
        onNotify?.invoke(deviceName, body)
    }

    /**
     * Скрывает всплывающее сообщение через короткую паузу — как тост GWM.
     * Раньше таймер был только в демо-режиме, поэтому в продовой сборке
     * сообщение после команды оставалось висеть по центру экрана.
     */
    private fun scheduleToastDismiss() {
        toastJob?.cancel()
        toastJob = viewModelScope.launch {
            delay(TOAST_DURATION_MS)
            _ui.value = _ui.value.copy(commandResult = null)
        }
    }

    /** Локальная имитация команды в демо-режиме (биты bit_state_1). */
    /** Текст-подтверждение в духе GWM («Двери разблокированы» и т.п.). */
    private fun demoResultText(command: Int): String = when (command) {
        com.eva.inc.pandora.unofficial.core.Commands.SECURE_ON -> "Охрана включена"
        com.eva.inc.pandora.unofficial.core.Commands.SECURE_OFF -> "Охрана снята"
        com.eva.inc.pandora.unofficial.core.Commands.ENGINE_START -> "Двигатель запущен"
        com.eva.inc.pandora.unofficial.core.Commands.ENGINE_STOP -> "Двигатель остановлен"
        com.eva.inc.pandora.unofficial.core.Commands.OPEN_TRUNK -> "Дверь багажника открыта"
        com.eva.inc.pandora.unofficial.core.Commands.HORN -> "Звуковой сигнал"
        com.eva.inc.pandora.unofficial.core.Commands.LIGHT_ROAD -> "Свет включён"
        com.eva.inc.pandora.unofficial.core.Commands.HEAT_ON -> "Подогрев включён"
        com.eva.inc.pandora.unofficial.core.Commands.HEAT_OFF -> "Подогрев выключен"
        com.eva.inc.pandora.unofficial.core.Commands.CHECK -> "Проверка связи"
        com.eva.inc.pandora.unofficial.core.Commands.TRACKING_ON -> "Трекинг включён"
        com.eva.inc.pandora.unofficial.core.Commands.TRACKING_OFF -> "Трекинг выключен"
        else -> "Команда выполнена"
    }

    private fun simulate(bits: Long, command: Int): Long = when (command) {
        com.eva.inc.pandora.unofficial.core.Commands.SECURE_ON -> bits or 1L
        com.eva.inc.pandora.unofficial.core.Commands.SECURE_OFF -> bits and 1L.inv()
        com.eva.inc.pandora.unofficial.core.Commands.ENGINE_START -> bits or 4L
        com.eva.inc.pandora.unofficial.core.Commands.ENGINE_STOP -> bits and 4L.inv()
        com.eva.inc.pandora.unofficial.core.Commands.HEAT_ON -> bits or (1L shl 29)
        com.eva.inc.pandora.unofficial.core.Commands.HEAT_OFF -> bits and (1L shl 29).inv()
        else -> bits
    }

    fun clearCommandResult() {
        _ui.value = _ui.value.copy(commandResult = null)
    }
}
