package com.eva.inc.pandora.unofficial.ui.main

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatterySaver
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.GppGood
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.ui.graphics.vector.ImageVector
import com.eva.inc.pandora.unofficial.core.Commands
import com.eva.inc.pandora.unofficial.core.DeviceState

/**
 * Команда в «Панели быстрого доступа»: в верхнем ряду — компактная (только иконка),
 * в нижних рядах — широкая (иконка + подпись).
 */
data class QuickItem(
    val key: String,
    val title: String,
    val icon: ImageVector,
    val activeIcon: ImageVector? = null,
    val commandFor: (DeviceState?) -> Int,
    val activeFor: (DeviceState?) -> Boolean = { false },
) {
    fun command(state: DeviceState?) = commandFor(state)
    fun iconFor(state: DeviceState?): ImageVector = if (activeFor(state)) (activeIcon ?: icon) else icon
    fun titleFor(state: DeviceState?): String = when (key) {
        "secure" -> if (state?.locked == true) "Снять" else "Охрана"
        "engine" -> if (state?.engine == true) "Стоп" else "Двигатель"
        "heat" -> if (state?.preHeater == true) "Подогрев выкл" else "Подогрев"
        "tracking" -> if (state?.tracking == true) "Трекинг выкл" else "Трекинг вкл"
        "activesecure" -> if (state?.activeSecure == true) "Активная охрана выкл" else "Активная охрана"
        "service" -> if (state?.serviceMode == true) "Сервисный режим выкл" else "Сервисный режим"
        else -> title
    }
}

object QuickItems {
    val all: List<QuickItem> = listOf(
        QuickItem(
            key = "secure", title = "Охрана", icon = Icons.Outlined.Lock,
            activeIcon = Icons.Outlined.LockOpen,
            commandFor = { if (it?.locked == true) Commands.SECURE_OFF else Commands.SECURE_ON },
            activeFor = { it?.locked == true },
        ),
        QuickItem(
            key = "engine", title = "Двигатель", icon = Icons.Outlined.PowerSettingsNew,
            commandFor = { if (it?.engine == true) Commands.ENGINE_STOP else Commands.ENGINE_START },
            activeFor = { it?.engine == true },
        ),
        QuickItem(
            key = "trunk", title = "Багажник", icon = Icons.Outlined.Bolt,
            commandFor = { Commands.OPEN_TRUNK },
            activeFor = { it?.trunk == true },
        ),
        QuickItem(
            key = "horn", title = "Гудок", icon = Icons.Outlined.VolumeUp,
            commandFor = { Commands.HORN },
        ),
        QuickItem(
            key = "light", title = "Свет в дорогу", icon = Icons.Outlined.LightMode,
            commandFor = { Commands.LIGHT_ROAD },
            activeFor = { it?.light == true },
        ),
        QuickItem(
            key = "heat", title = "Подогрев", icon = Icons.Outlined.Thermostat,
            commandFor = { if (it?.preHeater == true) Commands.HEAT_OFF else Commands.HEAT_ON },
            activeFor = { it?.preHeater == true },
        ),
        QuickItem(
            key = "check", title = "Проверка связи", icon = Icons.Outlined.CheckCircle,
            commandFor = { Commands.CHECK },
        ),
        QuickItem(
            key = "tracking", title = "Трекинг", icon = Icons.Outlined.LockOpen,
            commandFor = { if (it?.tracking == true) Commands.TRACKING_OFF else Commands.TRACKING_ON },
            activeFor = { it?.tracking == true },
        ),
        QuickItem(
            key = "activesecure", title = "Активная охрана", icon = Icons.Outlined.Security,
            activeIcon = Icons.Outlined.VerifiedUser,
            commandFor = { if (it?.activeSecure == true) Commands.ACTIVE_SECURE_OFF else Commands.ACTIVE_SECURE_ON },
            activeFor = { it?.activeSecure == true },
        ),
        QuickItem(
            key = "service", title = "Сервисный режим", icon = Icons.Outlined.Build,
            commandFor = { if (it?.serviceMode == true) Commands.SERVICE_MODE_OFF else Commands.SERVICE_MODE_ON },
            activeFor = { it?.serviceMode == true },
        ),
        QuickItem(
            key = "blocking", title = "Блокировка двигателя", icon = Icons.Outlined.GppGood,
            commandFor = { Commands.BLOCKING_ON },
        ),
        QuickItem(
            key = "lowpower", title = "Энергосбережение", icon = Icons.Outlined.BatterySaver,
            commandFor = { Commands.LOW_POWER },
        ),
    )

    val defaultOrder: List<String> = all.map { it.key }
    fun byKey(key: String): QuickItem = all.firstOrNull { it.key == key } ?: all.first()
}
