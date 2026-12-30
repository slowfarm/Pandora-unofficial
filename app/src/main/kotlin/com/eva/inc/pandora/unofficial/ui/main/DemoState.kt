package com.eva.inc.pandora.unofficial.ui.main

import com.eva.inc.pandora.unofficial.core.DeviceDto
import com.eva.inc.pandora.unofficial.core.DeviceState
import com.eva.inc.pandora.unofficial.core.StatusDto

/** Демо-состояние с вымышленной машиной и данными (не привязано к реальному аккаунту). */
fun demoState(): MainUiState {
    val device = DeviceDto(
        id = 1234567890,
        name = "Demo Car",
        model = "DEMO-01",
        firmware = "3.09",
        phone = "+70000000000",
        phone2 = "+70000000001",
    )
    val status = StatusDto(
        id = 1234567890,
        devId = 1234567890,
        // биты: 0 locked, 2 engine, 7 gsm, 8 gps, 9 tracking (машина на охране, двигатель остановлен)
        bitState1 = (1L shl 0) or (1L shl 7) or (1L shl 8) or (1L shl 9),
        online = 1L,
        x = 41.902782,
        y = 12.496366,
        speed = 0f,
        rot = 90f,
        voltage = 12.2f,
        fuel = 64,
        gsmLevel = 3,
        outTemp = -7,
        cabinTemp = 4,
        engineTemp = 85,
        engineRpm = 0,
        engineRemains = 0,
        balance = com.eva.inc.pandora.unofficial.core.BalanceDto(value = 1234.56f, cur = "RUB"),
        mileage = 12345.6f,
        mileageCan = 12345f,
        // CAN-данные как в реальном статусе: давления в шинах (бар), одно ниже нормы.
        can = kotlinx.serialization.json.JsonObject(
            mapOf(
                "CAN_TMPS_forvard_left" to kotlinx.serialization.json.JsonPrimitive(1.6f),
                "CAN_TMPS_forvard_right" to kotlinx.serialization.json.JsonPrimitive(1.7f),
                "CAN_TMPS_back_left" to kotlinx.serialization.json.JsonPrimitive(1.2f),
                "CAN_TMPS_back_right" to kotlinx.serialization.json.JsonPrimitive(1.6f),
            )
        ),
    )
    return MainUiState(
        devices = listOf(device),
        currentDevice = device,
        status = status,
        state = DeviceState.from(status),
        wsConnected = true,
        lastSync = System.currentTimeMillis(),
    )
}
