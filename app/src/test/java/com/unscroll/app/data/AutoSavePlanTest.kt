package com.unscroll.app.data

import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoSavePlanTest {
    private val zone = ZoneId.of("Asia/Kolkata")
    private fun at(day: Int, hour: Int, minute: Int = 0) =
        LocalDateTime.of(2026, 12, day, hour, minute).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun savesOnceADayAndSoonAfterLimitsChange() {
        assertTrue(AutoSavePlan.due(0L, changed = false, now = at(13, 10), zone = zone))            // never saved
        assertFalse(AutoSavePlan.due(at(13, 0, 20), changed = false, now = at(13, 23, 50), zone = zone)) // saved today
        assertTrue(AutoSavePlan.due(at(13, 23, 50), changed = false, now = at(14, 0, 10), zone = zone)) // a new day
        assertTrue(AutoSavePlan.due(at(13, 9), changed = true, now = at(13, 9, 15), zone = zone))       // limits locked in
        assertTrue(AutoSavePlan.due(at(14, 9), changed = false, now = at(13, 9), zone = zone))          // clock moved back
    }

    @Test
    fun saysWhereAndWhen() {
        assertEquals("Google Drive", AutoSavePlan.whereLabel("com.google.android.apps.docs.storage"))
        assertEquals("Downloads", AutoSavePlan.whereLabel("com.android.providers.downloads.documents"))
        assertNull(AutoSavePlan.whereLabel("com.example.files"))
        assertNull(AutoSavePlan.lastSavedText(0L, at(13, 10), zone))
        assertEquals("today, 12:31 AM", AutoSavePlan.lastSavedText(at(13, 0, 31), at(13, 10), zone))
        assertEquals("yesterday, 9:05 PM", AutoSavePlan.lastSavedText(at(12, 21, 5), at(13, 10), zone))
        assertEquals("Dec 9", AutoSavePlan.lastSavedText(at(9, 8), at(13, 10), zone))
    }
}
