package ca.etsmtl.reservationets.domain

import ca.etsmtl.reservationets.domain.model.AlertSeverity

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Checks the real campus.json and the snapshot built from it, so a change in the generator is caught here.
 */
class CampusDataTest {
    private val campus = TestData.realCampus()

    @Test
    fun campusJson_shouldHaveTheExpectedSize() {
        assertEquals(6, campus.buildings.size)
        assertEquals(107, campus.rooms.size)
        assertEquals(3, campus.alerts.size)
        assertEquals(30, campus.rules.liveRefreshSeconds)
    }

    @Test
    fun everyFloorRoomId_shouldExistInTheSameBuildingAndFloor() {
        for (building in campus.buildings) {
            for (floor in building.floors) {
                for (roomId in floor.roomIds) {
                    val room = campus.findRoom(roomId)
                    assertNotNull(roomId, room)
                    assertEquals(building.id, room!!.buildingId)
                    assertEquals(floor.floor, room.floor)
                }
            }
        }
        assertEquals(campus.rooms.size, campus.buildings.sumOf { b -> b.floors.sumOf { it.roomIds.size } })
    }

    @Test
    fun drillInBuildingD_shouldCloseEveryRoomOfD() {
        // AL-1: critical, pavillon D, 13:00-13:30
        val snapshot = CampusSnapshot.evaluate(campus, LiveDrift.initial(campus), TestData.tuesdayAt(13, 10), false)

        assertTrue(snapshot.statesOf("D").none { it.isAvailable })
        assertEquals(0, snapshot.summarize(campus.findBuilding("D")!!, emptyList()).matchingCount)
        assertEquals(AlertSeverity.CRITICAL, snapshot.activeAlerts.first().severity)
    }

    @Test
    fun closedFloorOfE_shouldHaveNoFreeRoom() {
        val snapshot = CampusSnapshot.evaluate(campus, LiveDrift.initial(campus), TestData.tuesdayAt(10, 0), false)

        assertTrue(snapshot.statesOf("E", 3).none { it.isAvailable })
    }

    @Test
    fun drift_shouldStayBetweenZeroAndCapacity() {
        var occupancy = LiveDrift.initial(campus)
        val random = Random(7)
        repeat(200) {
            occupancy = LiveDrift.step(campus, occupancy, random)
        }

        for (room in campus.rooms) {
            val occupants = occupancy.getValue(room.id)
            assertTrue(room.id, occupants in 0..room.capacityMax)
        }
        assertFalse(occupancy == LiveDrift.initial(campus))
    }

    @Test
    fun filters_shouldNarrowTheBuildingCounts() {
        val snapshot = CampusSnapshot.evaluate(campus, LiveDrift.initial(campus), TestData.tuesdayAt(10, 0), false)
        val filters = RoomFilters.fromSelection(FilterSelection(isQuiet = true, isTeam = true, teamSize = 4))

        for (building in campus.buildings) {
            val all = snapshot.summarize(building, emptyList()).matchingCount
            val filtered = snapshot.summarize(building, filters).matchingCount
            assertTrue(building.id, filtered <= all)
        }
    }
}
