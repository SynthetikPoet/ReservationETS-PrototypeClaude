package ca.etsmtl.reservationets.domain

import ca.etsmtl.reservationets.domain.model.Alert
import ca.etsmtl.reservationets.domain.model.AlertSeverity
import ca.etsmtl.reservationets.domain.model.Room

import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AvailabilityTest {
    private val building = TestData.building()

    private fun evaluate(room: Room, now: LocalDateTime, alerts: List<Alert> = emptyList()): RoomState =
        Availability.evaluate(room, building, room.occupants, alerts, now, TestData.RULES)

    @Test
    fun classInProgress_shouldUseEnrolledAndMakeTheRoomUnavailable() {
        // Tuesday is day 2
        val room = TestData.room(capacityMax = 40, schedule = listOf(TestData.entry(2, "13:30", "15:00", enrolled = 33)))

        val state = evaluate(room, TestData.tuesdayAt(14, 0))

        assertEquals(33, state.occupants)
        assertEquals(UnavailableReason.CLASS_IN_PROGRESS, state.unavailableReason)
        assertNull(state.freeUntil)
    }

    @Test
    fun classEnd_shouldBeExcluded() {
        val room = TestData.room(schedule = listOf(TestData.entry(2, "13:30", "15:00")))

        assertTrue(evaluate(room, TestData.tuesdayAt(15, 0)).isAvailable)
    }

    @Test
    fun classOnAnotherDay_shouldBeIgnored() {
        val room = TestData.room(schedule = listOf(TestData.entry(3, "13:30", "15:00")))

        assertTrue(evaluate(room, TestData.tuesdayAt(14, 0)).isAvailable)
    }

    @Test
    fun criticalAlertOnBuilding_shouldBlockEveryFloor() {
        val alert = TestData.alert(AlertSeverity.CRITICAL, floor = null, start = "13:00", end = "13:30")

        val state = evaluate(TestData.room(), TestData.tuesdayAt(13, 10), listOf(alert))

        assertEquals(UnavailableReason.ALERT, state.unavailableReason)
        assertEquals(alert, state.blockingAlert)
    }

    @Test
    fun closureAlert_shouldBlockOnlyItsFloor() {
        val closure = TestData.alert(AlertSeverity.INFO, floor = 3, start = "07:00", end = "17:00")

        assertFalse(evaluate(TestData.room(id = "B-3001", floor = 3), TestData.tuesdayAt(10, 0), listOf(closure)).isAvailable)
        assertTrue(evaluate(TestData.room(id = "B-2001", floor = 2), TestData.tuesdayAt(10, 0), listOf(closure)).isAvailable)
    }

    @Test
    fun warningAlert_shouldNotBlock() {
        val warning = TestData.alert(AlertSeverity.WARNING, start = "11:00", end = "15:00")

        assertTrue(evaluate(TestData.room(), TestData.tuesdayAt(12, 0), listOf(warning)).isAvailable)
    }

    @Test
    fun alertOfAnotherBuilding_shouldNotBlock() {
        val alert = TestData.alert(AlertSeverity.CRITICAL, buildingId = "D")

        assertTrue(evaluate(TestData.room(), TestData.tuesdayAt(13, 10), listOf(alert)).isAvailable)
    }

    @Test
    fun fullRoom_shouldBeUnavailable() {
        val state = evaluate(TestData.room(capacityMax = 10, occupants = 10), TestData.tuesdayAt(10, 0))

        assertEquals(UnavailableReason.FULL, state.unavailableReason)
        assertEquals(0, state.freeSeats)
    }

    @Test
    fun closedBuilding_shouldBeUnavailable() {
        val state = evaluate(TestData.room(), TestData.tuesdayAt(23, 30))

        assertEquals(UnavailableReason.BUILDING_CLOSED, state.unavailableReason)
    }

    @Test
    fun freeUntil_shouldBeTheNextClass() {
        val room = TestData.room(schedule = listOf(
                TestData.entry(2, "15:30", "17:00"),
                TestData.entry(2, "18:00", "19:00"),
                TestData.entry(2, "08:00", "09:00")))

        val state = evaluate(room, TestData.tuesdayAt(13, 32))

        assertEquals(TestData.time("15:30"), state.freeUntil)
        assertEquals(118L, Availability.minutesLeft(state, TestData.tuesdayAt(13, 32)))
    }

    @Test
    fun freeUntil_shouldBeTheNextBlockingAlertWhenItComesFirst() {
        val drill = TestData.alert(AlertSeverity.CRITICAL, start = "13:00", end = "13:30")
        val room = TestData.room(schedule = listOf(TestData.entry(2, "15:30", "17:00")))

        assertEquals(TestData.time("13:00"), evaluate(room, TestData.tuesdayAt(12, 0), listOf(drill)).freeUntil)
    }

    @Test
    fun freeUntil_shouldIgnoreWarningAlerts() {
        val warning = TestData.alert(AlertSeverity.WARNING, start = "16:00", end = "17:00")

        assertEquals(TestData.time("23:00"), evaluate(TestData.room(), TestData.tuesdayAt(12, 0), listOf(warning)).freeUntil)
    }

    @Test
    fun freeUntil_shouldBeClosingTimeWithoutClasses() {
        assertEquals(TestData.time("23:00"), evaluate(TestData.room(), TestData.tuesdayAt(20, 0)).freeUntil)
    }

    @Test
    fun shortStay_shouldWarnBelowThirtyMinutes() {
        val room = TestData.room(schedule = listOf(TestData.entry(2, "15:30", "17:00")))

        assertTrue(Availability.isShortStay(evaluate(room, TestData.tuesdayAt(15, 1)), TestData.tuesdayAt(15, 1), TestData.RULES))
        assertFalse(Availability.isShortStay(evaluate(room, TestData.tuesdayAt(15, 0)), TestData.tuesdayAt(15, 0), TestData.RULES))
    }
}
