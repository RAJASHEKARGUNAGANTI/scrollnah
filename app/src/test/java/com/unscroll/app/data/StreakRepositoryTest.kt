package com.unscroll.app.data

import com.unscroll.app.data.db.DailySummary
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class StreakRepositoryTest {

    private val installDay = LocalDate.of(2026, 12, 15)

    @Test
    fun aNewInstallCountsFromTheInstallDay() {
        assertEquals(installDay, StreakRepository.countFrom(installDay, emptyList()))
    }

    @Test
    fun aRestoredBackupFillsTheGapUpToTheInstall() {
        // The backup was saved with days up to 11 Dec; ScrollNah was reinstalled on 15 Dec.
        val saved = listOf("2026-12-09", "2026-12-10", "2026-12-11")
        assertEquals(LocalDate.of(2026, 12, 12), StreakRepository.countFrom(installDay, saved))
    }

    @Test
    fun daysSavedAfterTheInstallDontMoveTheStart() {
        // Only saved days from before the install say "there's restored history".
        val saved = listOf("2026-12-10", "2026-12-15", "2026-12-16")
        assertEquals(LocalDate.of(2026, 12, 11), StreakRepository.countFrom(installDay, saved))
        assertEquals(installDay, StreakRepository.countFrom(installDay, listOf("2026-12-16")))
    }

    @Test
    fun aBackupFromTheDayBeforeLeavesNoGap() {
        assertEquals(installDay, StreakRepository.countFrom(installDay, listOf("2026-12-14")))
    }

    @Test
    fun theFilledGapKeepsTheStreak() {
        // 9 good days restored, 3 good days filled in after the reinstall: one streak of 12.
        val restored = (1..9).map { DailySummary("2026-12-0$it", 30, 60) }
        val filled = listOf("2026-12-10", "2026-12-11", "2026-12-12").map { DailySummary(it, 40, 60) }
        assertEquals(12 to 12, StreakRepository.computeStreaks(restored + filled, LocalDate.of(2026, 12, 13)))
        // Without the filled days the streak would be gone.
        assertEquals(0 to 9, StreakRepository.computeStreaks(restored, LocalDate.of(2026, 12, 13)))
    }
}
