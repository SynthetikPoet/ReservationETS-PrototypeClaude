package ca.etsmtl.reservationets.ui.home

import ca.etsmtl.reservationets.data.AppContainer
import ca.etsmtl.reservationets.domain.AreaSummary
import ca.etsmtl.reservationets.domain.CampusSearch
import ca.etsmtl.reservationets.domain.CampusSnapshot
import ca.etsmtl.reservationets.domain.FilterSelection
import ca.etsmtl.reservationets.domain.RoomFilters
import ca.etsmtl.reservationets.domain.RoomState
import ca.etsmtl.reservationets.domain.SearchResult
import ca.etsmtl.reservationets.domain.model.Building
import ca.etsmtl.reservationets.domain.model.Room

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/**
 * Responsibility: everything the home screen shows at one moment.
 * @property snapshot The live campus.
 * @property selection The filter chips.
 * @property buildings Every building with its summary under the current filters.
 * @property matchingRooms Free rooms that match the filters, best first (empty without filters).
 * @property favorites Live states of the starred rooms.
 */
data class HomeUiState(
    val snapshot: CampusSnapshot,
    val selection: FilterSelection,
    val buildings: List<Pair<Building, AreaSummary>>,
    val matchingRooms: List<RoomState>,
    val favorites: List<RoomState>,
)

/**
 * Responsibility: prepare the home screen state from the live campus, the filters and the favorites, and
 * answer the search bar.
 *
 * The search text itself stays in the screen (a TextField must be updated synchronously, or the cursor jumps).
 *
 * Patterns: ViewModel of the MVVM pattern (the screen is the View, the repositories are the Model), and
 * observer of the Observer pattern: it collects the repositories' flows and publishes its own StateFlow.
 * @param container The repositories.
 */
class HomeViewModel(private val container: AppContainer) : ViewModel() {
    private val campusRepository = container.campusRepository
    private val filterRepository = container.filterRepository

    /** The screen state. */
    val uiState: StateFlow<HomeUiState> = combine(
            campusRepository.snapshot,
            filterRepository.selection,
            container.userRepository.favorites) { snapshot, selection, favorites ->
        buildState(snapshot, selection, favorites)
    }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_DELAY_MILLIS),
            buildState(campusRepository.snapshot.value, filterRepository.selection.value, emptySet()))

    /**
     * Searches rooms and buildings.
     * @param text The search text.
     * @return Suggestions, best first (empty for a blank text).
     */
    fun search(text: String): List<SearchResult> = CampusSearch.search(campusRepository.campus, text, MAX_SEARCH_RESULTS)

    /**
     * Finds the room to open directly when the user submits the search.
     * @param text The search text.
     * @return The only room that matches exactly, or null.
     */
    fun exactRoom(text: String): Room? = CampusSearch.findExactRoom(campusRepository.campus, text)

    /**
     * Changes the filter chips.
     * @param transform Function from the current selection to the new one.
     */
    fun updateFilters(transform: (FilterSelection) -> FilterSelection) {
        filterRepository.update(transform)
    }

    /**
     * Forces a live update.
     */
    fun refresh() {
        campusRepository.refresh()
    }

    private fun buildState(
            snapshot: CampusSnapshot,
            selection: FilterSelection,
            favorites: Set<String>): HomeUiState {
        val filters = RoomFilters.fromSelection(selection)
        val buildings = snapshot.campus.buildings.map { it to snapshot.summarize(it, filters) }
        val matching = if (selection.isEmpty) {
            emptyList()
        } else {
            // the rooms with the most free seats first, then the quietest
            buildings.flatMap { it.second.matchingRooms }
                .sortedWith(compareByDescending<RoomState> { it.freeSeats }.thenBy { it.noiseDb })
        }
        val favoriteStates = favorites.sorted().mapNotNull { snapshot.stateOf(it) }

        return HomeUiState(
                snapshot = snapshot,
                selection = selection,
                buildings = buildings,
                matchingRooms = matching,
                favorites = favoriteStates)
    }

    private companion object {
        const val MAX_SEARCH_RESULTS = 6
        const val STOP_DELAY_MILLIS = 5000L
    }
}
