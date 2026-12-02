package ca.etsmtl.reservationets.ui.itinerary

import ca.etsmtl.reservationets.data.AppContainer
import ca.etsmtl.reservationets.domain.CampusSnapshot
import ca.etsmtl.reservationets.domain.Itinerary
import ca.etsmtl.reservationets.domain.ItineraryPlanner
import ca.etsmtl.reservationets.domain.RoomState
import ca.etsmtl.reservationets.domain.model.Building
import ca.etsmtl.reservationets.domain.model.Floor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * Responsibility: what the itinerary screen shows.
 * @property snapshot The live campus.
 * @property room The destination's state, or null when the id is unknown.
 * @property building The destination's building, or null when unknown.
 * @property floor The destination's floor, or null when unknown.
 * @property floorRooms States of every room of that floor (drawn on the plan).
 * @property itinerary Steps and route, or null when the room is unknown.
 */
data class ItineraryUiState(
    val snapshot: CampusSnapshot,
    val room: RoomState?,
    val building: Building?,
    val floor: Floor?,
    val floorRooms: List<RoomState>,
    val itinerary: Itinerary?,
)

/**
 * Responsibility: plan the itinerary to a room and keep its floor plan live.
 *
 * Patterns: ViewModel of the MVVM pattern (the screen is the View, the repositories are the Model), and
 * observer of the Observer pattern: it collects the repositories' flows and publishes its own StateFlow.
 * @param container The repositories.
 * @param roomId The destination.
 */
class ItineraryViewModel(container: AppContainer, private val roomId: String) : ViewModel() {
    /** The screen state. */
    val uiState: StateFlow<ItineraryUiState> = container.campusRepository.snapshot
        .map { buildState(it) }
        .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(STOP_DELAY_MILLIS),
                buildState(container.campusRepository.snapshot.value))

    private fun buildState(snapshot: CampusSnapshot): ItineraryUiState {
        val room = snapshot.stateOf(roomId)
        val building = room?.let { snapshot.campus.findBuilding(it.room.buildingId) }
        val floor = room?.let { building?.findFloor(it.room.floor) }
        if (room == null || building == null || floor == null)
            return ItineraryUiState(snapshot, room, building, floor, emptyList(), null)

        return ItineraryUiState(
                snapshot = snapshot,
                room = room,
                building = building,
                floor = floor,
                floorRooms = snapshot.statesOf(building.id, floor.floor),
                itinerary = ItineraryPlanner.plan(building, floor, room.room, snapshot.activeAlerts))
    }

    private companion object {
        const val STOP_DELAY_MILLIS = 5000L
    }
}
