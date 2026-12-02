package ca.etsmtl.reservationets.domain

/**
 * Responsibility: strategy interface of the Strategy pattern for the home-screen filters. One class per
 * filter; a room is shown when it is available and every selected strategy accepts it.
 */
interface RoomFilter {
    /**
     * Checks whether a room passes this filter.
     * @param state The live state of the room.
     * @return True when the room matches.
     */
    fun matches(state: RoomState): Boolean
}

/**
 * Responsibility: "Seul" filter strategy: at least one free seat.
 */
class AloneFilter : RoomFilter {
    override fun matches(state: RoomState): Boolean = state.freeSeats >= 1
}

/**
 * Responsibility: "Au calme" filter strategy: the noise level is Silencieux or Calme.
 */
class QuietFilter : RoomFilter {
    override fun matches(state: RoomState): Boolean = Noise.isQuiet(state.noiseLevel)
}

/**
 * Responsibility: "En équipe" filter strategy: at least teamSize free seats, in a room made for that many.
 * @param teamSize Number of people in the team.
 */
class TeamFilter(private val teamSize: Int) : RoomFilter {
    override fun matches(state: RoomState): Boolean =
        state.freeSeats >= teamSize
                && state.room.capacityMin <= teamSize
                && teamSize <= state.room.capacityMax
}

/**
 * Responsibility: "Prises électriques" filter strategy: enough free outlets.
 * @param minimumFree Outlets needed (1 alone, the team size with "En équipe").
 */
class OutletsFilter(private val minimumFree: Int) : RoomFilter {
    override fun matches(state: RoomState): Boolean = state.room.outletsFree >= minimumFree
}

/**
 * Responsibility: what the user selected in the filter chips.
 * @property isAlone "Seul" is selected.
 * @property isQuiet "Au calme" is selected.
 * @property isTeam "En équipe" is selected.
 * @property teamSize Team size used by "En équipe" (and by "Prises" when both are selected).
 * @property isOutlets "Prises électriques" is selected.
 */
data class FilterSelection(
    val isAlone: Boolean = false,
    val isQuiet: Boolean = false,
    val isTeam: Boolean = false,
    val teamSize: Int,
    val isOutlets: Boolean = false,
) {
    /** True when no chip is selected. */
    val isEmpty: Boolean get() = !isAlone && !isQuiet && !isTeam && !isOutlets
}

/**
 * Responsibility: context of the Strategy pattern: build the filter strategies of a selection and apply them.
 */
object RoomFilters {
    /** Smallest team the "En équipe" stepper accepts. */
    const val MIN_TEAM_SIZE = 2

    /** Largest team the "En équipe" stepper accepts. */
    const val MAX_TEAM_SIZE = 12

    /**
     * Builds one strategy per selected chip.
     * @param selection The chips.
     * @return The strategies (empty when nothing is selected).
     */
    fun fromSelection(selection: FilterSelection): List<RoomFilter> {
        val filters = ArrayList<RoomFilter>()
        if (selection.isAlone) {
            filters.add(AloneFilter())
        }
        if (selection.isQuiet) {
            filters.add(QuietFilter())
        }
        if (selection.isTeam) {
            filters.add(TeamFilter(selection.teamSize))
        }
        if (selection.isOutlets) {
            // a team needs one outlet per person, someone alone needs one
            val needed = if (selection.isTeam) selection.teamSize else 1
            filters.add(OutletsFilter(needed))
        }
        return filters
    }

    /**
     * Checks whether a room is available and passes every filter.
     * @param state The live state of the room.
     * @param filters The strategies.
     * @return True when the room should be listed.
     */
    fun matchesAll(state: RoomState, filters: List<RoomFilter>): Boolean {
        if (!state.isAvailable)
            return false
        return filters.all { it.matches(state) }
    }
}
