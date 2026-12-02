package ca.etsmtl.reservationets.domain

import ca.etsmtl.reservationets.domain.model.Room

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RoomFiltersTest {
    private fun state(room: Room): RoomState =
        Availability.evaluate(room, TestData.building(), room.occupants, emptyList(), TestData.tuesdayAt(10, 0), TestData.RULES)

    private fun matches(room: Room, selection: FilterSelection): Boolean =
        RoomFilters.matchesAll(state(room), RoomFilters.fromSelection(selection))

    @Test
    fun noSelection_shouldKeepEveryAvailableRoom() {
        val selection = FilterSelection(teamSize = 4)

        assertTrue(selection.isEmpty)
        assertTrue(matches(TestData.room(), selection))
        assertFalse(matches(TestData.room(capacityMax = 5, occupants = 5), selection))
    }

    @Test
    fun quiet_shouldKeepSilentAndQuietOnly() {
        val selection = FilterSelection(isQuiet = true, teamSize = 4)

        assertTrue(matches(TestData.room(noiseDb = 38.0), selection))
        assertTrue(matches(TestData.room(noiseDb = 49.0), selection))
        assertFalse(matches(TestData.room(noiseDb = 50.0), selection))
    }

    @Test
    fun team_shouldNeedEnoughFreeSeatsAndAMatchingCapacity() {
        val selection = FilterSelection(isTeam = true, teamSize = 4)

        // 6 free seats, made for 2 to 8 people
        assertTrue(matches(TestData.room(capacityMin = 2, capacityMax = 8, occupants = 2), selection))
        // only 3 free seats
        assertFalse(matches(TestData.room(capacityMin = 2, capacityMax = 8, occupants = 5), selection))
        // a lecture hall for 6 or more is not a team room for 4
        assertFalse(matches(TestData.room(capacityMin = 6, capacityMax = 40, occupants = 0), selection))
    }

    @Test
    fun outlets_shouldNeedOnePerTeamMemberWithTeam() {
        val alone = FilterSelection(isOutlets = true, teamSize = 4)
        val team = FilterSelection(isOutlets = true, isTeam = true, teamSize = 4)
        val room = TestData.room(capacityMin = 1, capacityMax = 10, occupants = 0, outletsFree = 3)

        assertTrue(matches(room, alone))
        assertFalse(matches(room, team))
        assertFalse(matches(TestData.room(outletsFree = 0), alone))
    }

    @Test
    fun fromSelection_shouldCreateOneStrategyPerChip() {
        val selection = FilterSelection(isAlone = true, isQuiet = true, isTeam = true, teamSize = 3, isOutlets = true)

        assertEquals(4, RoomFilters.fromSelection(selection).size)
    }
}
