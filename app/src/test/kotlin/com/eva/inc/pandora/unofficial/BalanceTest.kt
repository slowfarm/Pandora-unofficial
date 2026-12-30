package com.eva.inc.pandora.unofficial

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import com.eva.inc.pandora.unofficial.core.ApiFactory
import com.eva.inc.pandora.unofficial.core.StatusDto
import com.eva.inc.pandora.unofficial.core.activeBalance
import com.eva.inc.pandora.unofficial.core.formatBalance

class BalanceTest {
    private val statusJson = """{"online":1,"active_sim":0,"balance":{"value":1234.56,"cur":"RUB"},"balance1":{"value":0,"cur":""}}"""
    private val statusJsonSim1 = """{"online":1,"active_sim":1,"balance":{"value":1234.56,"cur":"RUB"},"balance1":{"value":12.5,"cur":"RUB"}}"""

    @Test
    fun activeSimPicksBalanceLikeOfficialApp() {
        val st = ApiFactory.json.decodeFromString(StatusDto.serializer(), statusJson)
        assertEquals(1234.56f, st.activeBalance()?.value)
        val st1 = ApiFactory.json.decodeFromString(StatusDto.serializer(), statusJsonSim1)
        assertEquals(12.5f, st1.activeBalance()?.value)
    }

    @Test
    fun formatsAsOfficialApp() {
        val st = ApiFactory.json.decodeFromString(StatusDto.serializer(), statusJson)
        // Оригинал: String.format("%.2f", value) + подпись валюты (" ₽" для rub).
        assertEquals("1234,56 ₽", formatBalance(st.activeBalance()))
        assertNull(formatBalance(null))
        assertEquals("12,50", formatBalance(com.eva.inc.pandora.unofficial.core.BalanceDto(12.5f, null)))
    }
}
