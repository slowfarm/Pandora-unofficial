package com.eva.inc.pandora.unofficial.core

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

/** DTO карты API Pandora Connect (pro.p-on.ru), см. API_REVERSE.md. */

@Serializable
data class TokenResponse(
    @SerialName("access_token") val accessToken: String? = null,
    @SerialName("error_text") val errorText: String? = null,
)

@Serializable
data class ApiError(
    val status: String? = null,
    @SerialName("error_text") val errorText: String? = null,
)

@Serializable
data class BaseResponse(
    val status: String? = null,
    @SerialName("error_text") val errorText: String? = null,
)

@Serializable
data class ContactDto(
    val id: Long? = null,
    val name: String? = null,
    val type: Int? = null,
    val value: String? = null,
    val enabled: Boolean? = null,
    @SerialName("is_main") val isMain: Boolean? = null,
)

@Serializable
data class DeviceDto(
    val id: Long,
    val name: String? = null,
    val model: String? = null,
    val firmware: String? = null,
    val phone: String? = null,
    @SerialName("phone1") val phone2: String? = null,
    val photo: String? = null,
    val type: String? = null,
    @SerialName("voice_version") val voiceVersion: String? = null,
    @SerialName("shard_id") val shardId: Int? = null,
    @SerialName("car_type") val carType: Int? = null,
    val color: String? = null,
    @SerialName("auto_marka") val autoMarka: String? = null,
    @SerialName("auto_model") val autoModel: String? = null,
    val tanks: List<JsonElement> = emptyList(),
    /** Объекты-флаги возможностей, а не списки: {"heater":1,"events":1,...}. */
    val features: JsonElement? = null,
    val permissions: JsonElement? = null,
)

@Serializable
data class SettingsEnvelope(
    val status: String? = null,
    @SerialName("error_text") val errorText: String? = null,
    val settings: JsonElement? = null,
    val alarm: JsonElement? = null,
    val nav: JsonElement? = null,
)

/** Статус авто из /api/updates?… (в ответе приходит в поле status) и WS-события "state"/"initial-state". */
@Serializable
data class StatusDto(
    @SerialName("dev_id") val devId: Long? = null,
    val id: Long? = null,
    @SerialName("bit_state_1") val bitState1: Long? = null,
    @SerialName("fw_climate") val fwClimate: Long? = null,
    @SerialName("online") val online: Long? = null,
    @SerialName("online_mode") val onlineMode: Int? = null,
    val x: Double? = null,
    val y: Double? = null,
    val speed: Float? = null,
    val rot: Float? = null,
    val voltage: Float? = null,
    val fuel: Int? = null,
    @SerialName("gsm_level") val gsmLevel: Int? = null,
    @SerialName("out_temp") val outTemp: Int? = null,
    @SerialName("cabin_temp") val cabinTemp: Int? = null,
    @SerialName("engine_temp") val engineTemp: Int? = null,
    @SerialName("engine_rpm") val engineRpm: Int? = null,
    @SerialName("engine_remains") val engineRemains: Int? = null,
    @SerialName("active_sim") val activeSim: Int? = null,
    val phone: String? = null,
    @SerialName("phone1") val phone2: String? = null,
    /** Объект {"value":1234.56,"cur":"RUB"}, а не число. */
    val balance: BalanceDto? = null,
    @SerialName("balance1") val balance2: BalanceDto? = null,
    val move: Int? = null,
    val state: Long? = null,
    @SerialName("dtime") val dtime: Long? = null,
    val evaq: Int? = null,
    val mileage: Float? = null,
    @SerialName("mileage_CAN") val mileageCan: Float? = null,
    val stateUtc: Long? = null,
    @SerialName("state_utc") val unused: Long? = null,
    val sims: List<SimDto> = emptyList(),
    val can: JsonElement? = null,
    val heater: JsonElement? = null,
    val props: List<JsonElement> = emptyList(),
) {
    /** CAN-данные в типизированном виде (температуры колёс, запас хода и т.д.). */
    val canData: CanDto? by lazy {
        val el = can ?: return@lazy null
        runCatching {
            kotlinx.serialization.json.Json {
                ignoreUnknownKeys = true
                isLenient = true
                coerceInputValues = true
            }.decodeFromJsonElement(CanDto.serializer(), el)
        }.getOrNull()
    }
}

/**
 * Наложение частичного WS-статуса [this] на предыдущий полный [prev]:
 * null-поля (не пришли в WS-сообщении) берутся из [prev].
 */
fun StatusDto.mergeOver(prev: StatusDto?): StatusDto {
    if (prev == null) return this
    return copy(
        devId = devId ?: prev.devId,
        id = id ?: prev.id,
        bitState1 = bitState1 ?: prev.bitState1,
        fwClimate = fwClimate ?: prev.fwClimate,
        online = online ?: prev.online,
        onlineMode = onlineMode ?: prev.onlineMode,
        x = x ?: prev.x,
        y = y ?: prev.y,
        speed = speed ?: prev.speed,
        rot = rot ?: prev.rot,
        voltage = voltage ?: prev.voltage,
        fuel = fuel ?: prev.fuel,
        gsmLevel = gsmLevel ?: prev.gsmLevel,
        outTemp = outTemp ?: prev.outTemp,
        cabinTemp = cabinTemp ?: prev.cabinTemp,
        engineTemp = engineTemp ?: prev.engineTemp,
        engineRpm = engineRpm ?: prev.engineRpm,
        engineRemains = engineRemains ?: prev.engineRemains,
        activeSim = activeSim ?: prev.activeSim,
        phone = phone ?: prev.phone,
        phone2 = phone2 ?: prev.phone2,
        balance = balance ?: prev.balance,
        balance2 = balance2 ?: prev.balance2,
        move = move ?: prev.move,
        state = state ?: prev.state,
        dtime = dtime ?: prev.dtime,
        evaq = evaq ?: prev.evaq,
        mileage = mileage ?: prev.mileage,
        mileageCan = mileageCan ?: prev.mileageCan,
        stateUtc = stateUtc ?: prev.stateUtc,
        // Невложенные поля sims/props: пустой список в WS значит «не пришли».
        sims = sims.ifEmpty { prev.sims },
        can = can ?: prev.can,
        heater = heater ?: prev.heater,
        props = props.ifEmpty { prev.props },
    )
}

/** CAN-данные из статуса (объект `can`): температуры колёс, запас хода. */
@Serializable
data class CanDto(
    @SerialName("CAN_TMPS_back_left") val tireBackLeft: Float? = null,
    @SerialName("CAN_TMPS_back_right") val tireBackRight: Float? = null,
    @SerialName("CAN_TMPS_forvard_left") val tireFrontLeft: Float? = null,
    @SerialName("CAN_TMPS_forvard_right") val tireFrontRight: Float? = null,
    @SerialName("CAN_mileage_to_empty") val mileageToEmpty: Int? = null,
    @SerialName("CAN_low_liquid") val lowLiquid: Boolean? = null,
    @SerialName("CAN_driver_glass") val driverGlass: Boolean? = null,
    @SerialName("CAN_back_left_glass") val backLeftGlass: Boolean? = null,
    @SerialName("CAN_passenger_glass") val passengerGlass: Boolean? = null,
    @SerialName("CAN_back_right_glass") val backRightGlass: Boolean? = null,
)

@Serializable
data class BalanceDto(
    val value: Float? = null,
    val cur: String? = null,
)

/**
 * Баланс активной SIM устройства — как в официальном приложении (ProfileFragment):
 * active_sim == 0 -> balance, иначе balance1 (в /api/updates поля balance / balance1).
 */
fun StatusDto.activeBalance(): BalanceDto? =
    if ((activeSim ?: 0) == 0) balance else balance2

/**
 * Формат баланса как в официальной Pandora (y.B2): «%.2f» + подпись валюты
 * из локали («cur_rub_label»), например «311,98 ₽». Без cur — просто число.
 */
fun formatBalance(balance: BalanceDto?): String? {
    if (balance == null || (balance.value == null && balance.cur == null)) return null
    val value = balance.value ?: 0f
    val num = "%.2f".format(value)
    val cur = balance.cur?.trim()?.lowercase()
    val suffix = when (cur) {
        null, "" -> ""
        "rub", "rur", "₽" -> " ₽"
        "usd" -> " $"
        "eur" -> " €"
        "uah" -> " ₴"
        "kzt" -> " ₸"
        "byr", "byn" -> " Br"
        else -> " $cur"
    }
    return num + suffix
}

@Serializable
data class SimDto(
    val phoneNumber: String? = null,
    val isActive: Boolean? = null,
    val balance: BalanceDto? = null,
)

@Serializable
data class UpdatesEnvelope(
    val ts: Long? = null,
    /** Map: ключ — id устройства (строкой), значение — статус. */
    val stats: Map<String, StatusDto> = emptyMap(),
    val lenta: List<LentaItem> = emptyList(),
    @SerialName("error_text") val errorText: String? = null,
)

@Serializable
data class LentaResponse(
    @SerialName("error_text") val errorText: String? = null,
    val lenta: List<LentaItem> = emptyList(),
    val from: Long? = null,
    val to: Long? = null,
)

@Serializable
data class LentaItem(
    /** 0 = событие устройства, 1 = служебное (событие с values). */
    val type: Int? = null,
    val time: Long? = null,
    val obj: LentaEvent? = null,
)

@Serializable
data class LentaEvent(
    val id: Long? = null,
    @SerialName("dev_id") val devId: Long? = null,
    val time: Long? = null,
    @SerialName("dtime") val dtime: Long? = null,
    @SerialName("dtime_rec") val dtimeRec: Long? = null,
    @SerialName("eventid1") val eventId1: Int? = null,
    @SerialName("eventid2") val eventId2: Int? = null,
    val type: Int? = null,
    @SerialName("rule_id") val ruleId: Int? = null,
    @SerialName("param_id") val paramId: Int? = null,
    @SerialName("geozone_id") val geozoneId: Long? = null,
    val x: Double? = null,
    val y: Double? = null,
    val rot: Float? = null,
    val speed: Float? = null,
    val voltage: Float? = null,
    val fuel: Int? = null,
    @SerialName("gsm_level") val gsmLevel: Int? = null,
    @SerialName("out_temp") val outTemp: Int? = null,
    @SerialName("cabin_temp") val cabinTemp: Int? = null,
    @SerialName("engine_temp") val engineTemp: Int? = null,
    @SerialName("engine_rpm") val engineRpm: Int? = null,
    /** Служебные события (type=1): правило, значение, координаты, направление/событие метаданных. */
    val values: LentaEventValues? = null,
    /** Только локально (счётчик сессии): текст события из изменений состояния, не из API. */
    @kotlinx.serialization.Transient val sessionText: String? = null,
    /** Только локально: событие добавлено по смене состояния, а не пришло из WS/ленты. */
    @kotlinx.serialization.Transient val localSession: Boolean = false,
)

@Serializable
data class LentaEventValues(
    @SerialName("rule_id") val ruleId: Long? = null,
    @SerialName("value") val value: String? = null,
    @SerialName("x") val x: Long? = null,
    @SerialName("y") val y: Long? = null,
    @SerialName("cur") val cur: String? = null,
    val direction: Int? = null,
    val speed: Float? = null,
    val event: Int? = null,
)


/** Элемент /api/tracks/list: start/end — ISO-строки, координаты в градусах*1e6. */
@Serializable
data class TrackListItem(
    val id: Long? = null,
    @SerialName("dev_id") val devId: Long? = null,
    val start: String? = null,
    val end: String? = null,
    val len: Float? = null,
    val speed: Float? = null,
    @SerialName("start_x") val startX: Double? = null,
    @SerialName("start_y") val startY: Double? = null,
    @SerialName("end_x") val endX: Double? = null,
    @SerialName("end_y") val endY: Double? = null,
    val alarm: Int? = null,
    val points: Int? = null,
    @SerialName("error_points") val errorPoints: Int? = null,
    val closed: Int? = null,
)

@Serializable
data class TrackResponse(
    @SerialName("error_text") val errorText: String? = null,
    @SerialName("trac") val tracks: List<TrackDto> = emptyList(),
    val status: String? = null,
)

@Serializable
data class TrackDto(
    val id: Long? = null,
    @SerialName("dev_id") val devId: Long? = null,
    val start: Long? = null,
    val end: Long? = null,
    val len: Float? = null,
    val speed: Float? = null,
    @SerialName("start_x") val startX: Double? = null,
    @SerialName("start_y") val startY: Double? = null,
    @SerialName("end_x") val endX: Double? = null,
    @SerialName("end_y") val endY: Double? = null,
    val alarm: Int? = null,
    val closed: Int? = null,
    @SerialName("last_items") val lastItems: List<TrackPointDto> = emptyList(),
    val items: List<TrackPointDto> = emptyList(),
)

@Serializable
data class TrackPointDto(
    val x: Double? = null,
    val y: Double? = null,
    val speed: Float? = null,
    val dtime: Long? = null,
)

@Serializable
data class ProfileEnvelope(
    @SerialName("error_text") val errorText: String? = null,
    val status: String? = null,
    val response: UserProfileDto? = null,
)

@Serializable
data class UserProfileDto(
    @SerialName("name_i") val nameI: String? = null,
    @SerialName("name_f") val nameF: String? = null,
    @SerialName("name_o") val nameO: String? = null,
    val balance: Float? = null,
)

@Serializable
data class CommandResponse(
    val status: String? = null,
    @SerialName("error_text") val errorText: String? = null,
    /** {"1234567890":"sent","reply":1180180528} — ответ на команду. */
    @SerialName("action_result") val actionResult: JsonElement? = null,
)

@Serializable
data class WsItem(
    val type: String? = null,
    val data: JsonElement? = null,
)

@Serializable
data class CommandParams(
    @SerialName("climate_temp") val climateTemp: Int? = null,
)

/** Постраничный демо-список треков (для демо-режима): to — id последнего показанного трека. */
object DemoTracks {
    const val PAGE_SIZE = 20

    fun page(to: Long?): List<TrackListItem> = (1L..45L)
        .sortedByDescending { it }
        .filter { to == null || it < to }
        .take(PAGE_SIZE)
        .map { i ->
            val dayOffset = (i - 1) * 86_400L
            val startMs = 1_752_142_736_000L - dayOffset
            TrackListItem(
                id = 1_000L + i,
                devId = 1234567890,
                start = iso(startMs),
                end = iso(startMs + 86_000),
                len = 5f + (i % 13),
                speed = 50f + (i * 7 % 60),
                points = 80 + (i * 37).toInt() % 200,
                startX = (41_902_782.0 + i * 37),
                startY = (12_496_366.0 + i * 53),
                endX = (41_901_000.0 - i * 41),
                endY = (12_494_000.0 - i * 29),
            )
        }

    fun nextTo(page: List<TrackListItem>, cursor: Long?): Long? =
        page.minOfOrNull { it.id ?: Long.MAX_VALUE }?.let { oldest ->
            val next = oldest - 1
            if (cursor != null && next >= cursor) cursor - 1 else next
        }

    private fun iso(ms: Long): String =
        java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", java.util.Locale.US)
            .apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }
            .format(java.util.Date(ms))
}
