package ca.etsmtl.reservationets.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CampusSearchTest {
    private val campus = TestData.realCampus()
    private val anyRoom = campus.rooms.first { it.buildingId == "B" }

    @Test
    fun fullId_shouldFindTheRoomFirst() {
        val results = CampusSearch.search(campus, anyRoom.id, 8)

        assertEquals(SearchResult.RoomResult(anyRoom), results.first())
    }

    @Test
    fun idWithoutDashOrInLowercase_shouldFindTheRoom() {
        val compactId = anyRoom.id.replace("-", "").lowercase()

        assertEquals(anyRoom, CampusSearch.findExactRoom(campus, compactId))
        assertEquals(anyRoom, CampusSearch.findExactRoom(campus, " ${anyRoom.id.lowercase()} "))
    }

    @Test
    fun numberAlone_shouldJumpWhenItIsUnique() {
        val unique = campus.rooms.first { room -> campus.rooms.count { it.number == room.number } == 1 }

        assertEquals(unique, CampusSearch.findExactRoom(campus, unique.number))
    }

    @Test
    fun buildingNameWithoutAccent_shouldFindTheLibrary() {
        val results = CampusSearch.search(campus, "bibliotheque", 8)

        assertEquals("BIB", (results.first() as SearchResult.BuildingResult).building.id)
    }

    @Test
    fun kindLabel_shouldFindRoomsOfThatKind() {
        val results = CampusSearch.search(campus, "laboratoire", 50)

        assertTrue(results.isNotEmpty())
        assertTrue(results.all { it is SearchResult.RoomResult && it.room.kind == "lab" })
    }

    @Test
    fun blankQuery_shouldFindNothing() {
        assertTrue(CampusSearch.search(campus, "   ", 8).isEmpty())
        assertNull(CampusSearch.findExactRoom(campus, ""))
    }

    @Test
    fun limit_shouldBeRespected() {
        assertEquals(3, CampusSearch.search(campus, "B", 3).size)
    }
}
