package ca.etsmtl.reservationets.ui.floor

import ca.etsmtl.reservationets.data.AppContainer
import ca.etsmtl.reservationets.domain.AreaSummary
import ca.etsmtl.reservationets.domain.CampusSnapshot
import ca.etsmtl.reservationets.domain.FilterSelection
import ca.etsmtl.reservationets.domain.RoomFilters
import ca.etsmtl.reservationets.domain.RoomState
import ca.etsmtl.reservationets.domain.model.Building
import ca.etsmtl.reservationets.domain.model.Floor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/**
 * Responsibility: what the floor screen shows.
 * @property snapshot The live campus.
 * @property building The building, or null when unknown.
 * @property floor The floor, or null when unknown.
 * @property summary Summary of the floor, or null when unknown.
 * @property rooms States of the floor's rooms, in plan order.
 * @property matchingIds Rooms that match the home-screen filters (empty without filters).
 */
data class FloorUiState(
    val snapshot: CampusSnapshot,
    val building: Building?,
    val floor: Floor?,
    val summary: AreaSummary?,
    val rooms: List<RoomState>,
    val matchingIds: Set<String>,
)

/**
 * Responsibility: prepare the floor screen (plan and room list) from the live campus.
 *
 * Patterns: ViewModel of the MVVM pattern (the screen is the View, the repositories are the Model), and
 * observer of the Observer pattern: it collects the repositories' flows and publishes its own StateFlow.
 * @param container The repositories.
 * @param buildingId The building.
 * @param floorNumber The floor.
 */
class FloorViewModel(
        private val container: AppContainer,
        private val buildingId: String,
        private val floorNumber: Int) : ViewModel() {
    /** The screen state. */
    val uiState: StateFlow<FloorUiState> = combine(
            container.campusRepository.snapshot,
            container.filterRepository.selection) { snapshot, selection ->
        buildState(snapshot, selection)
    }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_DELAY_MILLIS),
            buildState(container.campusRepository.snapshot.value, container.filterRepository.selection.value))

    /**
     * Forces a live update.
     */
    fun refresh() {
        container.campusRepository.refresh()
    }

    private fun buildState(snapshot: CampusSnapshot, selection: FilterSelection): FloorUiState {
        val building = snapshot.campus.findBuilding(buildingId)
        val floor = building?.findFloor(floorNumber)
        if (building == null || floor == null)
            return FloorUiState(snapshot, building, null, null, emptyList(), emptySet())

        val filters = RoomFilters.fromSelection(selection)
        val summary = snapshot.summarize(building, floor, filters)
        val matchingIds = if (selection.isEmpty) emptySet() else summary.matchingRooms.map { it.room.id }.toSet()
        return FloorUiState(
                snapshot = snapshot,
                building = building,
                floor = floor,
                summary = summary,
                rooms = snapshot.statesOf(buildingId, floorNumber),
                matchingIds = matchingIds)
    }

    private companion object {
        const val STOP_DELAY_MILLIS = 5000L
    }
}
