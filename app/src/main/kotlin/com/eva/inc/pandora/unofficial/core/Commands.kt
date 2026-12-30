package com.eva.inc.pandora.unofficial.core

/** Коды команд сигнализации (из ru/alarmtrade/common/base/PandoraCommands.java). */
object Commands {
    const val SECURE_ON = 1
    const val SECURE_OFF = 2
    const val ENGINE_START = 4
    const val ENGINE_STOP = 8
    const val TRACKING_ON = 16
    const val ACTIVE_SECURE_ON = 17
    const val ACTIVE_SECURE_OFF = 18
    const val HEAT_ON = 21
    const val HEAT_OFF = 22
    const val HORN = 23
    const val LIGHT_ROAD = 24
    const val TRACKING_OFF = 32
    const val OPEN_TRUNK = 35
    const val SERVICE_MODE_ON = 40
    const val SERVICE_MODE_OFF = 41
    const val STAY_HOME = 42
    const val BLOCKING_ON = 48
    const val BLOCKING_OFF = 49
    const val LOW_POWER = 50
    const val CHECK = 255
    const val PS_CALL = 256
    const val NAV12_HEAT_ON = 57354
    const val NAV12_HEAT_OFF = 57353
    const val DTC_READ = 57857
    const val DTC_ERASE = 57856
}

/** Что пользователь может нажать на главном экране. */
data class QuickCommand(
    val command: Int,
    val title: String,
    val subtitle: String,
)

/**
 * Расшифровка битов `bit_state_1` (см. AlarmStatusStateMapper в оригинале):
 * 0 locked, 1 alarm, 2 engine, 3 ignition, 4 autostartInit, 5 hfLock, 6 hfUnLock,
 * 7 gsm, 8 gps, 9 tracking, 10 immo, 15 autostart, 16 sms, 17 call, 18 light,
 * 25 trunk, 26 hood, 27 parking, 28 brakes, 29 preHeater, 30 activeSecure,
 * 31 serviceMode, 32 stayHomeMode, 33 programMode, 34 … (интервал 34/52).
 */
data class DeviceState(
    val locked: Boolean,
    val alarm: Boolean,
    val engine: Boolean,
    val ignition: Boolean,
    val tracking: Boolean,
    val autostart: Boolean,
    val light: Boolean,
    val trunk: Boolean,
    val hood: Boolean,
    val parking: Boolean,
    val preHeater: Boolean,
    val activeSecure: Boolean,
    val serviceMode: Boolean,
    val stayHomeMode: Boolean,
    val programMode: Boolean,
    val gsm: Boolean,
    val gps: Boolean,
) {
    companion object {
        fun from(status: StatusDto?): DeviceState {
            val bits = status?.bitState1 ?: 0L
            fun bit(i: Int) = (bits shr i) and 1L == 1L
            return DeviceState(
                locked = bit(0),
                alarm = bit(1),
                engine = bit(2),
                ignition = bit(3),
                tracking = bit(9),
                autostart = bit(15),
                light = bit(18),
                trunk = bit(25),
                hood = bit(26),
                parking = bit(27),
                preHeater = bit(29),
                activeSecure = bit(30),
                serviceMode = bit(31),
                stayHomeMode = bit(32),
                programMode = bit(33),
                gsm = bit(7),
                gps = bit(8),
            )
        }
    }
}
