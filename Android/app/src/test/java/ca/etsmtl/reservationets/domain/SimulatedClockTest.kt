package ca.etsmtl.reservationets.domain

import ca.etsmtl.reservationets.domain.time.CampusHours
import ca.etsmtl.reservationets.domain.time.SimulatedClock

import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SimulatedClockTest {
    @Test
    fun weekdayAfternoon_shouldUseRealTime() {
        val real = TestData.tuesdayAt(10, 15)
        val clock = SimulatedClock { real }

        assertFalse(clock.isDemo)
        assertEquals(real, clock.now())
    }

    @Test
    fun lateEvening_shouldJumpToNextWeekdayAt1430() {
        // Tuesday 23:30 -> Wednesday 14:30
        val demo = CampusHours.nextDemoTime(TestData.tuesdayAt(23, 30))

        assertEquals(LocalDateTime.of(2026, 12, 2, 14, 30), demo)
    }

    @Test
    fun earlyMorning_shouldUseTodayAt1430() {
        val demo = CampusHours.nextDemoTime(TestData.tuesdayAt(5, 0))

        assertEquals(TestData.tuesdayAt(14, 30), demo)
    }

    @Test
    fun saturday_shouldJumpToMonday() {
        val saturday = LocalDateTime.of(2026, 12, 5, 11, 0)

        assertFalse(CampusHours.isDuringCampusHours(saturday))
        assertEquals(LocalDateTime.of(2026, 12, 7, 14, 30), CampusHours.nextDemoTime(saturday))
    }

    @Test
    fun fridayNight_shouldJumpToMonday() {
        val fridayNight = LocalDateTime.of(2026, 12, 4, 23, 0)

        assertFalse(CampusHours.isDuringCampusHours(fridayNight))
        assertEquals(LocalDateTime.of(2026, 12, 7, 14, 30), CampusHours.nextDemoTime(fridayNight))
    }

    @Test
    fun demoClock_shouldMoveWithRealTime() {
        var real = LocalDateTime.of(2026, 12, 5, 11, 0)
        val clock = SimulatedClock { real }
        real = real.plusMinutes(3)

        assertTrue(clock.isDemo)
        assertEquals(LocalDateTime.of(2026, 12, 7, 14, 33), clock.now())
    }

    @Test
    fun boundaries_shouldIncludeSevenAndExcludeEleven() {
        assertTrue(CampusHours.isDuringCampusHours(TestData.tuesdayAt(7, 0)))
        assertTrue(CampusHours.isDuringCampusHours(TestData.tuesdayAt(22, 59)))
        assertFalse(CampusHours.isDuringCampusHours(TestData.tuesdayAt(23, 0)))
        assertFalse(CampusHours.isDuringCampusHours(TestData.tuesdayAt(6, 59)))
    }
}
