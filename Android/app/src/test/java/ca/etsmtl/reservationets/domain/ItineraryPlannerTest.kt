package ca.etsmtl.reservationets.domain

import ca.etsmtl.reservationets.domain.model.AlertSeverity
import ca.etsmtl.reservationets.domain.model.PlanRect

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ItineraryPlannerTest {
    // plan, 0-100:
    //   [ B-2504 ]            top    -> left side
    //   ==E======corridor====
    //              [ B-2510 ] bottom -> right side
    private val topRoom = TestData.room(id = "B-2504", plan = PlanRect(5.0, 5.0, 26.0, 35.0))
    private val bottomRoom = TestData.room(id = "B-2510", plan = PlanRect(70.0, 60.0, 25.0, 35.0))
    private val floorTwo = TestData.floor(2, "B-2504", "B-2510")
    private val building = TestData.building(floors = listOf(TestData.floor(1), floorTwo))

    @Test
    fun topRoom_shouldBeOnTheLeftAtTheStartOfTheCorridor() {
        val itinerary = ItineraryPlanner.plan(building, floorTwo, topRoom, emptyList())

        assertEquals(RoomSide.LEFT, itinerary.side)
        assertEquals(
                listOf(
                        ItineraryStep.Enter("Pavillon B", "Entrée principale"),
                        ItineraryStep.TakeElevator("2e étage"),
                        ItineraryStep.FollowCorridor(CorridorPart.START),
                        ItineraryStep.RoomOnSide("B-2504", RoomSide.LEFT)),
                itinerary.steps)
    }

    @Test
    fun bottomRoom_shouldBeOnTheRightAtTheEnd() {
        val itinerary = ItineraryPlanner.plan(building, floorTwo, bottomRoom, emptyList())

        assertEquals(RoomSide.RIGHT, itinerary.side)
        assertTrue(itinerary.steps.contains(ItineraryStep.FollowCorridor(CorridorPart.END)))
    }

    @Test
    fun firstFloor_shouldNotTakeTheElevator() {
        val floorOne = TestData.floor(1, "B-1001")
        val room = TestData.room(id = "B-1001", floor = 1)

        val steps = ItineraryPlanner.plan(building, floorOne, room, emptyList()).steps

        assertTrue(steps.contains(ItineraryStep.StayOnFloor("1e étage")))
    }

    @Test
    fun warningOnTheBuilding_shouldBeAStepRightAfterTheEntrance() {
        val protest = TestData.alert(AlertSeverity.WARNING)

        val steps = ItineraryPlanner.plan(building, floorTwo, topRoom, listOf(protest)).steps

        assertEquals(ItineraryStep.Notice(protest), steps[1])
    }

    @Test
    fun route_shouldGoFromTheElevatorAlongTheCorridorToTheDoor() {
        val route = ItineraryPlanner.route(floorTwo, topRoom)

        // elevator center, corridor middle line (y = 50), room center x, room bottom edge (door)
        assertEquals(PlanPoint(2.5, 50.0), route.first())
        assertEquals(PlanPoint(18.0, 50.0), route[2])
        assertEquals(PlanPoint(18.0, 40.0), route.last())
    }
}
