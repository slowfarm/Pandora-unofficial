package com.eva.inc.pandora.unofficial

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import com.eva.inc.pandora.unofficial.core.ApiFactory
import com.eva.inc.pandora.unofficial.core.LentaEvent
import com.eva.inc.pandora.unofficial.core.LentaEventValues
import com.eva.inc.pandora.unofficial.core.LentaItem
import com.eva.inc.pandora.unofficial.core.LentaPaging
import com.eva.inc.pandora.unofficial.core.TrackListItem
import com.eva.inc.pandora.unofficial.core.TracksPaging
import com.eva.inc.pandora.unofficial.ui.events.EventTitles
import com.eva.inc.pandora.unofficial.ui.components.PagedState

class EventTitlesTest {

    private fun item(time: Long, id: Long, id1: Int = 1) = LentaItem(
        type = 0, time = time, obj = LentaEvent(id = id, dtime = time, eventId1 = id1),
    )

    @Test
    fun titlesMatchOfficialApp() {
        // Строки — из ресурсов официального приложения (event_<id>_title / event_<id>_<sub>_title).
        assertEquals("Постановка под охрану", EventTitles.title(0, 1))
        assertEquals("Тревога", EventTitles.title(0, 3))
        assertEquals("АВАРИЯ", EventTitles.title(0, 10))
        assertEquals("GSM-связь", EventTitles.title(0, 11))
        assertEquals("входящий", EventTitles.subtitle(0, 11, 3))
        assertEquals("Отключение питания системы", EventTitles.title(0, 16))
        assertEquals("Открытие багажника в охране", EventTitles.title(0, 17))
        // Подзаголовки: eventid1+eventid2.
        assertEquals("брелоком", EventTitles.subtitle(0, 1, 1))
        assertEquals("по команде с интернет-сервиса", EventTitles.subtitle(0, 2, 3))
        assertEquals("осн.зона датчика удара", EventTitles.subtitle(0, 3, 5))
        assertEquals("по педали тормоза", EventTitles.subtitle(0, 3, 6))
        assertNull(EventTitles.subtitle(0, 1, 99))
        // Неизвестный код -> как в официальном приложении.
        assertNull(EventTitles.title(0, 999))
        assertEquals("Неизвестное событие", EventTitles.title(0, 999) ?: EventTitles.UNKNOWN)
        // Служебные (type=1): правило в event.type, направление/событие в values.
        assertEquals("Пересечение геозоны", EventTitles.title(1, 5))
        assertEquals("вход", EventTitles.subtitle(1, 5, 1))
        assertEquals("выход", EventTitles.subtitle(1, 5, 2))
        assertEquals("Низкий баланс", EventTitles.title(1, 4))
        assertEquals("Превышение скорости", EventTitles.title(1, 6))
        assertEquals("Расширенное событие", EventTitles.title(1, 14))
    }

    @Test
    fun serviceEventValuesDecode() {
        val json = """{"type":1,"time":1798481000,"obj":{"id":5,"dev_id":1,"time":1798481000,"type":5,
            "values":{"rule_id":5,"value":null,"x":41902782,"y":12496366,"direction":1,"speed":0,"event":2}}}"""
        val l = ApiFactory.json.decodeFromString(LentaItem.serializer(), json)
        val v = l.obj?.values
        assertEquals(5, l.obj?.type)
        assertEquals(1, v?.direction)
        assertEquals(2, v?.event)
        assertEquals("вход", EventTitles.subtitle(l.type, l.obj?.type, v?.direction))
    }

    @Test
    fun lentaCursorUsesOldestTimeOfPage() {
        val page = listOf(item(1000, 3), item(900, 2), item(950, 1))
        assertEquals(899L, LentaPaging.nextTo(page, null))
        // Если сервер вернул пачку без новых элементов, курсор всё равно сдвигается.
        assertEquals(1089L, LentaPaging.nextTo(listOf(item(1090, 9)), 1091))
        assertEquals(1100L, LentaPaging.nextTo(emptyList(), 1100))
        assertEquals("900:0:2", LentaPaging.key(item(900, 2)))
    }

    @Test
    fun pagedStateLoadsUntilEndWithoutDuplicates() = runTest {
        // Сервер отдаёт страницы по времени: самая старая запись + 5 — все, что <= to.
        val all = (1L..45L).map { item(1000 - it * 10, it) }
        val requested = mutableListOf<Long?>()
        val state = PagedState(
            keyOf = { i: LentaItem -> LentaPaging.key(i) },
            fetchPage = { to ->
                requested += to
                all.filter { to == null || (it.time ?: Long.MAX_VALUE) <= to }.take(LentaPaging.PAGE_SIZE)
            },
            nextCursor = { page, cursor -> LentaPaging.nextTo(page, cursor) },
        )
        // loadMore до первой страницы ничего не делает.
        state.loadMore()
        assertTrue(requested.isEmpty())
        state.reload()
        assertEquals(20, state.items.size)
        assertEquals(null, requested.first())
        var guard = 0
        while (!state.endReached && guard++ < 10) state.loadMore()
        assertEquals(45, state.items.size)
        assertEquals(45, state.items.map { it.obj?.id }.toSet().size)
        assertEquals(listOf(null, 799L, 599L), requested.take(3))
        assertTrue(state.endReached)
    }

    @Test
    fun tracksPagingSplitsWholeList() {
        val all = (1L..45L).map { TrackListItem(id = 2000 - it, start = "s$it", end = "e$it") }
        val p1 = TracksPaging.page(all, null)
        assertEquals(20, p1.size)
        val c1 = TracksPaging.nextTo(p1, null)
        val p2 = TracksPaging.page(all, c1)
        assertEquals(20, p2.size)
        val c2 = TracksPaging.nextTo(p2, c1)
        val p3 = TracksPaging.page(all, c2)
        assertEquals(5, p3.size)
        assertEquals((1955L..1999L).toList().reversed(), (p1 + p2 + p3).map { it.id })
        // Конец списка не даёт новых страниц.
        assertTrue(TracksPaging.page(all, TracksPaging.nextTo(p3, c2)).isEmpty())
    }
}
