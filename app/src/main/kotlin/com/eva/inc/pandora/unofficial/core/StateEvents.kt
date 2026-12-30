package com.eva.inc.pandora.unofficial.core

/** Что произошло с автомобилем — для уведомления пользователю. */
enum class StateEvent {
    ENGINE_STARTED,
    ENGINE_STOPPED,
    ALARM_ARMED,
    ALARM_DISARMED,
    TRUNK_OPENED,
    TRUNK_CLOSED,
    HOOD_OPENED,
    HOOD_CLOSED,
    ALARM_TRIGGERED,
    ALARM_RESET,
}

/**
 * Вычисляет значимые изменения состояния между старым и новым статусом.
 *
 * Сравниваются только флаги `DeviceState`, полученные из `bit_state_1`.
 * Первый статус (prev == null) изменений не порождает — это загрузка, а не событие.
 */
fun detectStateEvents(prev: DeviceState?, next: DeviceState?): List<StateEvent> {
    if (prev == null || next == null) return emptyList()
    val events = mutableListOf<StateEvent>()
    if (!prev.engine && next.engine) events += StateEvent.ENGINE_STARTED
    if (prev.engine && !next.engine) events += StateEvent.ENGINE_STOPPED
    if (!prev.locked && next.locked && !next.serviceMode) events += StateEvent.ALARM_ARMED
    if (prev.locked && !next.locked && !next.serviceMode) events += StateEvent.ALARM_DISARMED
    if (!prev.trunk && next.trunk) events += StateEvent.TRUNK_OPENED
    if (prev.trunk && !next.trunk) events += StateEvent.TRUNK_CLOSED
    if (!prev.hood && next.hood) events += StateEvent.HOOD_OPENED
    if (prev.hood && !next.hood) events += StateEvent.HOOD_CLOSED
    if (!prev.alarm && next.alarm) events += StateEvent.ALARM_TRIGGERED
    if (prev.alarm && !next.alarm) events += StateEvent.ALARM_RESET
    return events
}

/** Текст уведомления для события. */
fun stateEventText(event: StateEvent): String = when (event) {
    StateEvent.ENGINE_STARTED -> "Двигатель запущен"
    StateEvent.ENGINE_STOPPED -> "Двигатель остановлен"
    StateEvent.ALARM_ARMED -> "Охрана включена"
    StateEvent.ALARM_DISARMED -> "Охрана снята"
    StateEvent.TRUNK_OPENED -> "Багажник открыт"
    StateEvent.TRUNK_CLOSED -> "Багажник закрыт"
    StateEvent.HOOD_OPENED -> "Капот открыт"
    StateEvent.HOOD_CLOSED -> "Капот закрыт"
    StateEvent.ALARM_TRIGGERED -> "Сработала тревога"
    StateEvent.ALARM_RESET -> "Тревога сброшена"
}
