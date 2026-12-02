package ca.etsmtl.reservationets.domain.model

import ca.etsmtl.reservationets.domain.time.LocalTimeSerializer

import java.time.LocalTime
import kotlinx.serialization.Serializable

/**
 * Responsibility: describe one campus building and its floors.
 * @property id Short id used in room ids (A, B, D, E, F, BIB).
 * @property name Display name, for example "Pavillon B".
 * @property shortName Letter or short label shown in the mini-map.
 * @property entrance Entrance used by the itinerary.
 * @property map Position on the campus mini-map (0–100).
 * @property open Opening time.
 * @property close Closing time.
 * @property floors Floors from the lowest to the highest.
 */
@Serializable
data class Building(
    val id: String,
    val name: String,
    val shortName: String,
    val entrance: String,
    val map: MapPoint,
    @Serializable(with = LocalTimeSerializer::class) val open: LocalTime,
    @Serializable(with = LocalTimeSerializer::class) val close: LocalTime,
    val floors: List<Floor>,
) {
    /**
     * Finds a floor by its number.
     * @param floorNumber The floor number.
     * @return The floor, or null when the building has no such floor.
     */
    fun findFloor(floorNumber: Int): Floor? = floors.firstOrNull { it.floor == floorNumber }
}

/**
 * Responsibility: describe one floor and the shapes of its schematic plan.
 * @property floor Floor number.
 * @property label Display label, for example "2e étage".
 * @property elevator Elevator rectangle on the plan.
 * @property corridor Corridor rectangle on the plan.
 * @property roomIds Rooms of this floor.
 */
@Serializable
data class Floor(
    val floor: Int,
    val label: String,
    val elevator: PlanRect,
    val corridor: PlanRect,
    val roomIds: List<String>,
)

/**
 * Responsibility: a point on the campus mini-map, both coordinates from 0 to 100.
 * @property x Horizontal position.
 * @property y Vertical position.
 */
@Serializable
data class MapPoint(val x: Double, val y: Double)

/**
 * Responsibility: a rectangle on a 0–100 × 0–100 floor plan.
 * @property x Left edge.
 * @property y Top edge.
 * @property w Width.
 * @property h Height.
 */
@Serializable
data class PlanRect(val x: Double, val y: Double, val w: Double, val h: Double) {
    val centerX: Double get() = x + w / 2
    val centerY: Double get() = y + h / 2
    val bottom: Double get() = y + h
    val right: Double get() = x + w
}
