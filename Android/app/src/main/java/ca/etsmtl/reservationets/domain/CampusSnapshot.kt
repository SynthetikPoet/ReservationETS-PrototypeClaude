package ca.etsmtl.reservationets.domain

import ca.etsmtl.reservationets.domain.model.Alert
import ca.etsmtl.reservationets.domain.model.Building
import ca.etsmtl.reservationets.domain.model.Campus
import ca.etsmtl.reservationets.domain.model.Floor

import java.time.LocalDateTime

/**
 * Responsibility: the whole campus at one moment: every room state plus the alerts of that moment.
 *
 * Its summarize methods are a Facade (Facade pattern): one call runs AlertRules, RoomFilters and Crowding
 * in order for a building or a floor.
 * @property campus The static data.
 * @property now The campus time of this snapshot (also the "Mis à jour à" time).
 * @property isDemo Whether `now` is a demo time.
 * @property roomStates Live state of every room, by room id.
 */
data class CampusSnapshot(
    val campus: Campus,
    val now: LocalDateTime,
    val isDemo: Boolean,
    val roomStates: Map<String, RoomState>,
) {
    /** Alerts in progress, the most serious first. */
    val activeAlerts: List<Alert> by lazy {
        AlertRules.bySeverity(campus.alerts.filter { AlertRules.isActive(it, now.toLocalTime()) })
    }

    /** Alerts that start later today, the most serious first. */
    val upcomingAlerts: List<Alert> by lazy {
        AlertRules.bySeverity(campus.alerts.filter { AlertRules.isUpcoming(it, now.toLocalTime()) })
    }

    /**
     * Gets the state of a room.
     * @param roomId The room id.
     * @return The state, or null when the room is unknown.
     */
    fun stateOf(roomId: String): RoomState? = roomStates[roomId]

    /**
     * Lists the states of a building's rooms.
     * @param buildingId The building id.
     * @return The states, in floor order.
     */
    fun statesOf(buildingId: String): List<RoomState> =
        campus.roomsOf(buildingId).mapNotNull { roomStates[it.id] }

    /**
     * Lists the states of a floor's rooms.
     * @param buildingId The building id.
     * @param floorNumber The floor number.
     * @return The states, in plan order.
     */
    fun statesOf(buildingId: String, floorNumber: Int): List<RoomState> =
        campus.roomsOf(buildingId, floorNumber).mapNotNull { roomStates[it.id] }

    /**
     * Lists the alerts in progress on a building or one of its floors.
     * @param buildingId The building id.
     * @param floorNumber The floor, or null for any floor of the building.
     * @return The active alerts that concern it.
     */
    fun activeAlertsOn(buildingId: String, floorNumber: Int?): List<Alert> =
        activeAlerts.filter { AlertRules.concerns(it, buildingId, floorNumber) }

    /**
     * Summarizes one building for the home screen.
     * @param building The building.
     * @param filters The active filters (empty for "every free room").
     * @return The summary.
     */
    fun summarize(building: Building, filters: List<RoomFilter>): AreaSummary =
        summarizeStates(statesOf(building.id), activeAlertsOn(building.id, null), filters)

    /**
     * Summarizes one floor for the building screen.
     * @param building The building.
     * @param floor The floor.
     * @param filters The active filters (empty for "every free room").
     * @return The summary.
     */
    fun summarize(building: Building, floor: Floor, filters: List<RoomFilter>): AreaSummary =
        summarizeStates(statesOf(building.id, floor.floor), activeAlertsOn(building.id, floor.floor), filters)

    private fun summarizeStates(states: List<RoomState>, alerts: List<Alert>, filters: List<RoomFilter>): AreaSummary {
        val matching = states.filter { RoomFilters.matchesAll(it, filters) }
        val quietest = matching.minByOrNull { it.noiseDb }
        return AreaSummary(
                crowding = Crowding.summarize(states, campus.rules.crowding),
                matchingRooms = matching,
                roomCount = states.size,
                activeAlerts = alerts,
                quietestMatchingRoom = quietest)
    }

    companion object {
        /**
         * Evaluates every room of the campus.
         * @param campus The static data.
         * @param occupancy Simulated occupants of each room (outside classes), by room id.
         * @param now The campus time.
         * @param isDemo Whether `now` is a demo time.
         * @return The snapshot.
         */
        fun evaluate(campus: Campus, occupancy: Map<String, Int>, now: LocalDateTime, isDemo: Boolean): CampusSnapshot {
            val states = LinkedHashMap<String, RoomState>(campus.rooms.size)
            for (room in campus.rooms) {
                val building = campus.findBuilding(room.buildingId)
                    ?: continue
                val occupants = occupancy[room.id] ?: room.occupants
                states[room.id] = Availability.evaluate(room, building, occupants, campus.alerts, now, campus.rules)
            }
            return CampusSnapshot(campus, now, isDemo, states)
        }
    }
}

/**
 * Responsibility: what a building card or a floor row shows.
 * @property crowding Crowding of every room, available or not.
 * @property matchingRooms Available rooms that pass the active filters.
 * @property roomCount Number of rooms in the area.
 * @property activeAlerts Alerts in progress on the area.
 * @property quietestMatchingRoom Quietest matching room, or null when no room matches.
 */
data class AreaSummary(
    val crowding: CrowdingSummary,
    val matchingRooms: List<RoomState>,
    val roomCount: Int,
    val activeAlerts: List<Alert>,
    val quietestMatchingRoom: RoomState?,
) {
    val matchingCount: Int get() = matchingRooms.size
}
