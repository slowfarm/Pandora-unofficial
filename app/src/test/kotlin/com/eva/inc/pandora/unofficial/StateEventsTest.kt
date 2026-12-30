package com.eva.inc.pandora.unofficial

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import com.eva.inc.pandora.unofficial.core.DeviceState
import com.eva.inc.pandora.unofficial.core.StateEvent
import com.eva.inc.pandora.unofficial.core.detectStateEvents
import com.eva.inc.pandora.unofficial.core.stateEventText

class StateEventsTest {

    private fun state(
        locked: Boolean = false,
        alarm: Boolean = false,
        engine: Boolean = false,
        trunk: Boolean = false,
        hood: Boolean = false,
        serviceMode: Boolean = false,
    ) = DeviceState(
        locked = locked,
        alarm = alarm,
        engine = engine,
        ignition = false,
        tracking = false,
        autostart = false,
        light = false,
        trunk = trunk,
        hood = hood,
        parking = false,
        preHeater = false,
        activeSecure = false,
        serviceMode = serviceMode,
        stayHomeMode = false,
        programMode = false,
        gsm = true,
        gps = true,
    )

    @Test
    fun noEventsOnFirstStatus() {
        assertTrue(detectStateEvents(null, state(locked = true)).isEmpty())
        assertTrue(detectStateEvents(state(locked = true), null).isEmpty())
    }

    @Test
    fun detectsEngineStartAndStop() {
        assertEquals(
            listOf(StateEvent.ENGINE_STARTED),
            detectStateEvents(state(engine = false), state(engine = true)),
        )
        assertEquals(
            listOf(StateEvent.ENGINE_STOPPED),
            detectStateEvents(state(engine = true), state(engine = false)),
        )
    }

    @Test
    fun detectsAlarmArmAndDisarm() {
        assertEquals(
            listOf(StateEvent.ALARM_ARMED),
            detectStateEvents(state(locked = false), state(locked = true)),
        )
        assertEquals(
            listOf(StateEvent.ALARM_DISARMED),
            detectStateEvents(state(locked = true), state(locked = false)),
        )
    }

    @Test
    fun detectsTrunkAndHood() {
        assertEquals(
            listOf(StateEvent.TRUNK_OPENED),
            detectStateEvents(state(trunk = false), state(trunk = true)),
        )
        assertEquals(
            listOf(StateEvent.HOOD_OPENED),
            detectStateEvents(state(hood = false), state(hood = true)),
        )
    }

    @Test
    fun detectsAlarmTrigger() {
        assertEquals(
            listOf(StateEvent.ALARM_TRIGGERED),
            detectStateEvents(state(alarm = false), state(alarm = true)),
        )
    }

    @Test
    fun noEventsWhenNothingChanged() {
        assertTrue(detectStateEvents(state(locked = true, engine = true), state(locked = true, engine = true)).isEmpty())
    }

    @Test
    fun hasRussianTextForEveryEvent() {
        StateEvent.entries.forEach { event ->
            assertTrue(stateEventText(event).isNotBlank())
        }
    }
}
