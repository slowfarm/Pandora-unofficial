package com.eva.inc.pandora.unofficial.core

/** Демо-лента: несколько страниц по PAGE_SIZE, с теми же ключами, что и у реальной ленты. */
internal fun demoEvents(to: Long?): List<LentaItem> {
    val now = System.currentTimeMillis() / 1000
    val samples = listOf(
        Triple(3, 0, 120L),
        Triple(4, 3, 3600L),
        Triple(1, 6, 7200L),
        Triple(2, 2, 9000L),
        Triple(3, 5, 12000L),
        Triple(5, 3, 15000L),
        Triple(14, 1, 18000L),
        Triple(9, 0, 21000L),
        Triple(19, 0, 24000L),
        Triple(2, 6, 27000L),
    )
    val total = 45
    return (0 until total).mapNotNull { i ->
        val s = samples[i % samples.size]
        // Каждые 10 событий — сдвиг назад на день, чтобы времена не дублировались.
        val t = now - s.third - (i.toLong() * 300) - (i / 10) * 86400L
        if (to != null && t > to) return@mapNotNull null
        LentaItem(
            type = 0,
            time = t,
            obj = LentaEvent(
                id = 1_000_000L + i,
                devId = 1234567890,
                dtime = t,
                eventId1 = s.first,
                eventId2 = s.second,
                speed = if (s.first in setOf(2, 3)) 9f else 0f,
                voltage = 12.2f + (i % 3) * 0.1f,
                fuel = 64,
                cabinTemp = 20 + (i % 5),
                outTemp = -7,
            ),
        )
    }.take(LentaPaging.PAGE_SIZE)
}

/**
 * Демо-события текущей сессии (для счётчика на главном экране): маленькая
 * «живая» лента за последние минуты — аналог того, что пришло бы по WS,
 * пока приложение открыто. История из [demoEvents] в счётчик не попадает.
 */
internal fun demoSessionEvents(): List<LentaItem> {
    val now = System.currentTimeMillis() / 1000
    fun at(minAgo: Long, id1: Int, id2: Int?) = LentaItem(
        type = 0,
        time = now - minAgo * 60,
        obj = LentaEvent(
            dtime = now - minAgo * 60,
            devId = 1234567890,
            eventId1 = id1,
            eventId2 = id2,
        ),
    )
    return listOf(
        at(1, 14, 1),
        at(4, 1, 1),
        at(8, 2, 3),
    )
}
