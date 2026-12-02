package ca.etsmtl.reservationets.ui.room

import ca.etsmtl.reservationets.data.AppContainer
import ca.etsmtl.reservationets.domain.Availability
import ca.etsmtl.reservationets.domain.CampusSnapshot
import ca.etsmtl.reservationets.domain.RoomState
import ca.etsmtl.reservationets.domain.model.Building
import ca.etsmtl.reservationets.domain.model.Floor
import ca.etsmtl.reservationets.domain.model.ScheduleEntry

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Responsibility: what the room screen shows.
 * @property snapshot The live campus.
 * @property room The room's live state, or null when the id is unknown.
 * @property building The room's building, or null when unknown.
 * @property floor The room's floor, or null when unknown.
 * @property isFavorite Whether the user starred the room.
 * @property isShortStay Whether the room is free for less than rules.shortStayWarningMinutes.
 * @property week Classes by weekday (1 = Monday … 5 = Friday), each day sorted by time.
 */
data class RoomUiState(
    val snapshot: CampusSnapshot,
    val room: RoomState?,
    val building: Building?,
    val floor: Floor?,
    val isFavorite: Boolean,
    val isShortStay: Boolean,
    val week: Map<Int, List<ScheduleEntry>>,
)

/**
 * Responsibility: prepare the room screen and toggle the room as a favorite.
 *
 * Patterns: ViewModel of the MVVM pattern (the screen is the View, the repositories are the Model), and
 * observer of the Observer pattern: it collects the repositories' flows and publishes its own StateFlow.
 * @param container The repositories.
 * @param roomId The room shown.
 */
class RoomViewModel(private val container: AppContainer, private val roomId: String) : ViewModel() {
    /** The screen state. */
    val uiState: StateFlow<RoomUiState> = combine(
            container.campusRepository.snapshot,
            container.userRepository.favorites) { snapshot, favorites ->
        buildState(snapshot, roomId in favorites)
    }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_DELAY_MILLIS),
            buildState(container.campusRepository.snapshot.value, false))

    /**
     * Stars or unstars the room.
     */
    fun toggleFavorite() {
        viewModelScope.launch { container.userRepository.toggleFavorite(roomId) }
    }

    /**
     * Forces a live update.
     */
    fun refresh() {
        container.campusRepository.refresh()
    }

    private fun buildState(snapshot: CampusSnapshot, isFavorite: Boolean): RoomUiState {
        val state = snapshot.stateOf(roomId)
        val building = state?.let { snapshot.campus.findBuilding(it.room.buildingId) }
        val week = state?.room?.schedule
            ?.groupBy { it.day }
            ?.mapValues { (_, entries) -> entries.sortedBy { it.start } }
            ?: emptyMap()
        return RoomUiState(
                snapshot = snapshot,
                room = state,
                building = building,
                floor = state?.let { building?.findFloor(it.room.floor) },
                isFavorite = isFavorite,
                isShortStay = state != null && Availability.isShortStay(state, snapshot.now, snapshot.campus.rules),
                week = week)
    }

    private companion object {
        const val STOP_DELAY_MILLIS = 5000L
    }
}
