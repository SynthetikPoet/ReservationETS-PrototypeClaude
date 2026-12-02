package ca.etsmtl.reservationets.data

import ca.etsmtl.reservationets.domain.FilterSelection
import ca.etsmtl.reservationets.domain.RoomFilters

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Responsibility: hold the filter chips selected on the home screen, so the building and floor screens can
 * mark the rooms that match them too. Subject of the Observer pattern (through StateFlow): the home, building
 * and floor ViewModels observe the selection.
 * @param defaultTeamSize Team size proposed by "En équipe" (rules.defaultTeamSize).
 */
class FilterRepository(defaultTeamSize: Int) {
    private val mutableSelection = MutableStateFlow(FilterSelection(teamSize = defaultTeamSize))

    /** The current selection. */
    val selection: StateFlow<FilterSelection> = mutableSelection.asStateFlow()

    /**
     * Replaces the selection.
     * @param transform Function that receives the current selection and returns the new one.
     */
    fun update(transform: (FilterSelection) -> FilterSelection) {
        mutableSelection.update { current ->
            val next = transform(current)
            next.copy(teamSize = next.teamSize.coerceIn(RoomFilters.MIN_TEAM_SIZE, RoomFilters.MAX_TEAM_SIZE))
        }
    }
}
