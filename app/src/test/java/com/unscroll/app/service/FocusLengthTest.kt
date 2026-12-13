package com.unscroll.app.service

import org.junit.Assert.assertEquals
import org.junit.Test

/** Home's "Custom" focus length: typed, or 5-min steps up to 1 hour then 15-min steps; 5 min to 4 hours. */
class FocusLengthTest {

    @Test
    fun stepsUpBy5ThenBy15() {
        assertEquals(50, FocusRules.customStepUp(45))
        assertEquals(60, FocusRules.customStepUp(55))
        assertEquals(75, FocusRules.customStepUp(60))
        assertEquals(120, FocusRules.customStepUp(105))
    }

    @Test
    fun stepsDownTheSameWay() {
        assertEquals(60, FocusRules.customStepDown(75))
        assertEquals(55, FocusRules.customStepDown(60))
        assertEquals(40, FocusRules.customStepDown(45))
    }

    @Test
    fun staysBetween5MinutesAnd4Hours() {
        assertEquals(5, FocusRules.customStepDown(5))
        assertEquals(5, FocusRules.customStepDown(10).let(FocusRules::customStepDown))
        assertEquals(240, FocusRules.customStepUp(240))
        assertEquals(240, FocusRules.customStepUp(235))
    }

    @Test
    fun aTypedLengthStepsToTheNearestNeatTime() {
        assertEquals(45, FocusRules.customStepUp(41))
        assertEquals(40, FocusRules.customStepDown(41))
        assertEquals(60, FocusRules.customStepUp(58))
        assertEquals(75, FocusRules.customStepUp(63))
        assertEquals(60, FocusRules.customStepDown(63))
        assertEquals(225, FocusRules.customStepDown(233))
    }

    @Test
    fun typedLengthsMustBe5MinutesTo4Hours() {
        assertEquals(41, FocusRules.customFromText("41"))
        assertEquals(5, FocusRules.customFromText("5"))
        assertEquals(240, FocusRules.customFromText("240"))
        assertEquals(null, FocusRules.customFromText("4"))
        assertEquals(null, FocusRules.customFromText("241"))
        assertEquals(null, FocusRules.customFromText(""))
    }

    @Test
    fun upThenDownComesBack() {
        var m = FocusRules.CUSTOM_MIN_MINUTES
        while (m < FocusRules.CUSTOM_MAX_MINUTES) {
            val up = FocusRules.customStepUp(m)
            assertEquals("from $m", m, FocusRules.customStepDown(up))
            m = up
        }
    }
}
