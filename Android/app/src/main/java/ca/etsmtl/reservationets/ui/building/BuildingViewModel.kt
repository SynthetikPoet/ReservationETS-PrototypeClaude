package ca.etsmtl.reservationets.ui.building

import ca.etsmtl.reservationets.data.AppContainer
import ca.etsmtl.reservationets.domain.AreaSummary
import ca.etsmtl.reservationets.domain.CampusSnapshot
import ca.etsmtl.reservationets.domain.FilterSelection
import ca.etsmtl.reservationets.domain.RoomFilters
import ca.etsmtl.reservationets.domain.model.Building
import ca.etsmtl.reservationets.domain.model.Floor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/**
 * Responsibility: what the building screen shows.
 * @property snapshot The live campus.
 * @property building The building, or null when the id is unknown.
 * @property summary Summary of the whole building, or null when the building is unknown.
 * @property floors Every floor with its summary, from the lowest.
 * @property hasFilters Whether home-screen filters are active (counts then mean "matching rooms").
 */
data class BuildingUiState(
    val snapshot: CampusSnapshot,
    val building: Building?,
    val summary: AreaSummary?,
    val floors: List<Pair<Floor, AreaSummary>>,
    val hasFilters: Boolean,
)

/**
 * Responsibility: prepare the building screen (floors and their crowding) from the live campus.
 *
 * Patterns: ViewModel of the MVVM pattern (the screen is the View, the repositories are the Model), and
 * observer of the Observer pattern: it collects the repositories' flows and publishes its own StateFlow.
 * @param container The repositories.
 * @param buildingId The building shown.
 */
class BuildingViewModel(private val container: AppContainer, private val buildingId: String) : ViewModel() {
    /** The screen state. */
    val uiState: StateFlow<BuildingUiState> = combine(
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

    private fun buildState(snapshot: CampusSnapshot, selection: FilterSelection): BuildingUiState {
        val building = snapshot.campus.findBuilding(buildingId)
            ?: return BuildingUiState(snapshot, null, null, emptyList(), !selection.isEmpty)
        val filters = RoomFilters.fromSelection(selection)
        return BuildingUiState(
                snapshot = snapshot,
                building = building,
                summary = snapshot.summarize(building, filters),
                floors = building.floors.map { it to snapshot.summarize(building, it, filters) },
                hasFilters = !selection.isEmpty)
    }

    private companion object {
        const val STOP_DELAY_MILLIS = 5000L
    }
}
