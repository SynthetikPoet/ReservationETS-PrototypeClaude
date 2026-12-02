package ca.etsmtl.reservationets.domain

import ca.etsmtl.reservationets.domain.model.Alert
import ca.etsmtl.reservationets.domain.model.AlertSeverity
import ca.etsmtl.reservationets.domain.model.Building
import ca.etsmtl.reservationets.domain.model.Floor
import ca.etsmtl.reservationets.domain.model.Room

/**
 * Responsibility: which side of the corridor a room is on, walking from the elevator.
 */
enum class RoomSide {
    LEFT,
    RIGHT,
}

/**
 * Responsibility: how far along the corridor a room is.
 */
enum class CorridorPart {
    START,
    MIDDLE,
    END,
}

/**
 * Responsibility: one numbered step of an itinerary. The UI turns each kind into a French sentence.
 */
sealed interface ItineraryStep {
    /**
     * Responsibility: enter the building.
     * @property buildingName Name of the building.
     * @property entrance Entrance to use.
     */
    data class Enter(val buildingName: String, val entrance: String) : ItineraryStep

    /**
     * Responsibility: warn about an alert in progress on the building or the floor.
     * @property alert The alert.
     */
    data class Notice(val alert: Alert) : ItineraryStep

    /**
     * Responsibility: take the elevator.
     * @property floorLabel Destination floor, for example "3e étage".
     */
    data class TakeElevator(val floorLabel: String) : ItineraryStep

    /**
     * Responsibility: say that the room is on the entrance floor, so no elevator is needed.
     * @property floorLabel The floor.
     */
    data class StayOnFloor(val floorLabel: String) : ItineraryStep

    /**
     * Responsibility: walk along the corridor.
     * @property part How far to walk.
     */
    data class FollowCorridor(val part: CorridorPart) : ItineraryStep

    /**
     * Responsibility: find the door.
     * @property roomId The room.
     * @property side Side of the corridor.
     */
    data class RoomOnSide(val roomId: String, val side: RoomSide) : ItineraryStep
}

/**
 * Responsibility: a point on a 0–100 floor plan.
 * @property x Horizontal position.
 * @property y Vertical position.
 */
data class PlanPoint(val x: Double, val y: Double)

/**
 * Responsibility: the steps and the drawn route from the building entrance to a room.
 * @property steps Numbered steps.
 * @property route Polyline on the floor plan, from the elevator to the room's door.
 * @property side Side of the corridor the room is on.
 */
data class Itinerary(
    val steps: List<ItineraryStep>,
    val route: List<PlanPoint>,
    val side: RoomSide,
)

/**
 * Responsibility: plan the way from a building's entrance to one of its rooms.
 */
object ItineraryPlanner {
    /** The corridor is split in three equal parts: start, middle and end. */
    private const val CORRIDOR_THIRD = 100.0 / 3

    /**
     * Plans the itinerary.
     * @param building The room's building.
     * @param floor The room's floor.
     * @param room The room.
     * @param activeAlerts Alerts in progress (only those on this building and floor are kept).
     * @return The itinerary.
     */
    fun plan(building: Building, floor: Floor, room: Room, activeAlerts: List<Alert>): Itinerary {
        val side = sideOf(floor, room)
        val steps = ArrayList<ItineraryStep>()

        steps.add(ItineraryStep.Enter(building.name, building.entrance))
        for (alert in activeAlerts) {
            if (alert.severity != AlertSeverity.INFO && AlertRules.concerns(alert, building.id, floor.floor)) {
                steps.add(ItineraryStep.Notice(alert))
            }
        }

        val entranceFloor = building.floors.minOf { it.floor }
        if (floor.floor == entranceFloor) {
            steps.add(ItineraryStep.StayOnFloor(floor.label))
        } else {
            steps.add(ItineraryStep.TakeElevator(floor.label))
        }
        steps.add(ItineraryStep.FollowCorridor(corridorPartOf(room)))
        steps.add(ItineraryStep.RoomOnSide(room.id, side))

        return Itinerary(steps, route(floor, room), side)
    }

    /**
     * Finds the side of a room: rooms drawn above the corridor are on the left, rooms below on the right.
     * @param floor The floor.
     * @param room The room.
     * @return LEFT or RIGHT.
     */
    fun sideOf(floor: Floor, room: Room): RoomSide =
        if (room.plan.centerY < floor.corridor.centerY) RoomSide.LEFT else RoomSide.RIGHT

    /**
     * Finds how far along the corridor a room's door is.
     * @param room The room.
     * @return START, MIDDLE or END.
     */
    fun corridorPartOf(room: Room): CorridorPart {
        val x = room.plan.centerX
        if (x < CORRIDOR_THIRD)
            return CorridorPart.START
        if (x < 2 * CORRIDOR_THIRD)
            return CorridorPart.MIDDLE
        return CorridorPart.END
    }

    /**
     * Builds the route: out of the elevator, along the middle of the corridor, then up or down to the door.
     * @param floor The floor.
     * @param room The room.
     * @return The points of the route.
     */
    fun route(floor: Floor, room: Room): List<PlanPoint> {
        val elevator = floor.elevator
        val corridorY = floor.corridor.centerY
        val doorX = room.plan.centerX
        val doorY = if (sideOf(floor, room) == RoomSide.LEFT) room.plan.bottom else room.plan.y

        return listOf(
                PlanPoint(elevator.centerX, elevator.centerY),
                PlanPoint(elevator.right, corridorY),
                PlanPoint(doorX, corridorY),
                PlanPoint(doorX, doorY))
    }
}
