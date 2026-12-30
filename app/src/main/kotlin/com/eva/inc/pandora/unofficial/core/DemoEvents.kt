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
