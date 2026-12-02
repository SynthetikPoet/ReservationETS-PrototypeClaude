package ca.etsmtl.reservationets.domain.model

import kotlinx.serialization.Serializable

/**
 * Responsibility: hold everything read from campus.json (rules, buildings, rooms and alerts).
 * @property rules Every threshold the app uses.
 * @property buildings The campus buildings, in display order.
 * @property rooms Every room of every building.
 * @property alerts The alerts of the day (they repeat every day of the prototype).
 */
@Serializable
data class Campus(
    val rules: Rules,
    val buildings: List<Building>,
    val rooms: List<Room>,
    val alerts: List<Alert>,
) {
    private val roomsById: Map<String, Room> by lazy { rooms.associateBy { it.id } }
    private val buildingsById: Map<String, Building> by lazy { buildings.associateBy { it.id } }

    /**
     * Finds a room by its id.
     * @param roomId The room id, for example "B-2504".
     * @return The room, or null when no room has this id.
     */
    fun findRoom(roomId: String): Room? = roomsById[roomId]

    /**
     * Finds a building by its id.
     * @param buildingId The building id, for example "B" or "BIB".
     * @return The building, or null when no building has this id.
     */
    fun findBuilding(buildingId: String): Building? = buildingsById[buildingId]

    /**
     * Lists the rooms of one building, in floor order then in the order of the floor plan.
     * @param buildingId The building id.
     * @return The rooms of the building (empty when the building is unknown).
     */
    fun roomsOf(buildingId: String): List<Room> {
        val building = findBuilding(buildingId)
            ?: return emptyList()
        return building.floors.flatMap { floor -> floor.roomIds.mapNotNull { findRoom(it) } }
    }

    /**
     * Lists the rooms of one floor, in the order of the floor plan.
     * @param buildingId The building id.
     * @param floorNumber The floor number.
     * @return The rooms of the floor (empty when the floor is unknown).
     */
    fun roomsOf(buildingId: String, floorNumber: Int): List<Room> {
        val floor = findBuilding(buildingId)?.findFloor(floorNumber)
            ?: return emptyList()
        return floor.roomIds.mapNotNull { findRoom(it) }
    }
}
