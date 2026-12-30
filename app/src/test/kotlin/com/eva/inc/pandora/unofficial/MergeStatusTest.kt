package com.eva.inc.pandora.unofficial

import org.junit.Assert.assertEquals
import org.junit.Test
import com.eva.inc.pandora.unofficial.core.ApiFactory
import com.eva.inc.pandora.unofficial.core.StatusDto
import com.eva.inc.pandora.unofficial.core.mergeOver

class MergeStatusTest {
    private val full = """{"id":1,"dev_id":1,"online":1,"x":41.902782,"y":12.496366,"voltage":12.1,"fuel":64,
        "cabin_temp":4,"engine_temp":85,"mileage":12345.6,"active_sim":0,
        "balance":{"value":1234.56,"cur":"RUB"},"balance1":{"value":0,"cur":""},
        "can":{"CAN_TMPS_forvard_left":1.6,"CAN_TMPS_forvard_right":1.7,"CAN_TMPS_back_left":1.2,"CAN_TMPS_back_right":1.6}}"""
    private val partial = """{"id":1,"dev_id":1,"online":1798481503,"bit_state_1":134414465}"""

    @Test
    fun partialWsStateKeepsPreviousFields() {
        val prev = ApiFactory.json.decodeFromString(StatusDto.serializer(), full)
        val ws = ApiFactory.json.decodeFromString(StatusDto.serializer(), partial)
        val m = ws.mergeOver(prev)
        assertEquals(1798481503L, m.online)
        assertEquals(134414465L, m.bitState1)
        assertEquals(41.902782, m.x)
        assertEquals(12.496366, m.y)
        assertEquals(12.1f, m.voltage)
        assertEquals(64, m.fuel)
        assertEquals(85, m.engineTemp)
        assertEquals(12345.6f, m.mileage)
        assertEquals(1234.56f, m.balance?.value)
        assertEquals(1.2f, m.canData?.tireBackLeft)
        assertEquals(1.6f, m.canData?.tireFrontLeft)
    }
}
