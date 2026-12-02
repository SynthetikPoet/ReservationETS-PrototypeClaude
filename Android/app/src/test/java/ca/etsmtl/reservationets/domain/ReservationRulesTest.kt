package ca.etsmtl.reservationets.domain

import ca.etsmtl.reservationets.data.CampusJson
import ca.etsmtl.reservationets.domain.model.Reservation

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReservationRulesTest {
    private val limits = TestData.RULES.reservation

    private fun reservation(start: String, end: String, code: String = "RES-AAAAAA"): Reservation =
        Reservation(code, "B-2504", TestData.TUESDAY, TestData.time(start), TestData.time(end), 2)

    @Test
    fun startSlots_shouldBeNowThenEveryHalfHourThatStillFits() {
        val slots = ReservationRules.startSlots(TestData.time("14:37:42"), TestData.time("16:00"), limits)

        assertEquals(listOf("14:37", "15:00", "15:30").map { TestData.time(it) }, slots)
    }

    @Test
    fun startSlots_shouldBeEmptyWhenLessThanThirtyMinutesRemain() {
        assertTrue(ReservationRules.startSlots(TestData.time("15:40"), TestData.time("16:00"), limits).isEmpty())
    }

    @Test
    fun durations_shouldNeverGoPastFreeUntil() {
        val durations = ReservationRules.durations(TestData.time("14:37"), TestData.time("16:00"), limits)

        // 14:37 + 90 min = 16:07, too late
        assertEquals(listOf(30, 60), durations)
    }

    @Test
    fun durations_shouldStopAtFourHours() {
        val durations = ReservationRules.durations(TestData.time("08:00"), TestData.time("23:00"), limits)

        assertEquals(listOf(30, 60, 90, 120, 150, 180, 210, 240), durations)
    }

    @Test
    fun overlap_shouldBeFoundEvenInAnotherRoom() {
        val existing = listOf(reservation("14:00", "15:00"))

        assertEquals(existing.first(), ReservationRules.findOverlap(existing, TestData.TUESDAY, TestData.time("14:30"), TestData.time("15:30")))
    }

    @Test
    fun touchingRanges_shouldNotOverlap() {
        val existing = listOf(reservation("14:00", "15:00"))

        assertNull(ReservationRules.findOverlap(existing, TestData.TUESDAY, TestData.time("15:00"), TestData.time("16:00")))
        assertNull(ReservationRules.findOverlap(existing, TestData.TUESDAY.plusDays(1), TestData.time("14:00"), TestData.time("15:00")))
    }

    @Test
    fun code_shouldBeResFollowedBySixCharacters() {
        val code = ReservationRules.createCode(Random(42))

        assertTrue(code, Regex("RES-[A-Z0-9]{6}").matches(code))
    }

    @Test
    fun status_shouldFollowTheClock() {
        val booking = reservation("14:00", "15:00")

        assertEquals(ReservationStatus.UPCOMING, ReservationRules.statusOf(booking, TestData.tuesdayAt(13, 59)))
        assertEquals(ReservationStatus.ACTIVE, ReservationRules.statusOf(booking, TestData.tuesdayAt(14, 0)))
        assertEquals(ReservationStatus.PAST, ReservationRules.statusOf(booking, TestData.tuesdayAt(15, 0)))
    }

    @Test
    fun reservations_shouldSurviveAJsonRoundTrip() {
        val saved = listOf(reservation("14:00", "15:00"), reservation("16:00", "17:30", "RES-BBBBBB"))

        assertEquals(saved, CampusJson.parseReservations(CampusJson.writeReservations(saved)))
        assertTrue(CampusJson.parseReservations("not json").isEmpty())
        assertTrue(CampusJson.parseReservations(null).isEmpty())
    }
}
