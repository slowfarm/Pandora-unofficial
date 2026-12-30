package com.eva.inc.pandora.unofficial

import com.eva.inc.pandora.unofficial.core.ApiFactory
import com.eva.inc.pandora.unofficial.core.DeviceDto
import com.eva.inc.pandora.unofficial.core.StatusDto
import com.eva.inc.pandora.unofficial.core.UpdatesEnvelope
import org.junit.Assert.assertEquals
import org.junit.Test

class DecodeTest {
    // Синтетические фикстуры в формате реальных ответов сервера (вымышленные устройство и точки).
    private val devicesJson = """[{"id":1234567890,"shard_id":114,"type":"alarm","car_type":0,"name":"Demo Car","photo":"default","color":"rgb(0,0,0)","auto_marka":"","auto_model":"","tanks":[],"features":{"heater":1,"events":1},"fuel_tank":50,"permissions":{"control":3,"settings":3},"is_shared":false,"phone":"+70000000000","phone1":"+70000000001","active_sim":0,"model":"DEMO-01","voice_version":"1.23F375","firmware":"3.09","start_ownership":1742543022,"owner_id":-1}]"""

    private val updatesJson = """{"ts":1798481544,"lenta":[],"time":{"1234567890":{"online":1798481503}},"stats":{"1234567890":{"online":1,"move":0,"dtime":1798492301,"voltage":12.2,"engine_temp":0,"x":41.902782,"y":12.496366,"bit_state_1":134414465,"out_temp":0,"balance":{"value":1234.56,"cur":"RUB"},"balance1":{"value":0,"cur":""},"sims":[],"active_sim":0,"speed":0,"tanks":[],"engine_rpm":0,"rot":90,"fuel":0,"cabin_temp":4,"evaq":0,"gsm_level":3,"props":[],"mileage":12345.6,"mileage_CAN":12345}}}"""

    @Test
    fun devicesDecode() {
        val list = ApiFactory.json.decodeFromString(
            kotlinx.serialization.builtins.ListSerializer(DeviceDto.serializer()), devicesJson
        )
        assertEquals(1, list.size)
        assertEquals("Demo Car", list[0].name)
        assertEquals("DEMO-01", list[0].model)
    }

    @Test
    fun updatesDecode() {
        val env = ApiFactory.json.decodeFromString(UpdatesEnvelope.serializer(), updatesJson)
        assertEquals(1798481544L, env.ts)
        val st = env.stats["1234567890"]
        assertEquals(134414465L, st?.bitState1)
        assertEquals(12345.6f, st?.mileage ?: 0f, 1e-3f)
    }
}
