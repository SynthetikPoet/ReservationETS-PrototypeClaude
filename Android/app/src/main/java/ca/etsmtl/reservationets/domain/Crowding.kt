package ca.etsmtl.reservationets.domain

import ca.etsmtl.reservationets.domain.model.CrowdingRules

/**
 * Responsibility: the three crowding levels shown in green, yellow and red (Index Santé metaphor).
 */
enum class CrowdingLevel {
    CALM,
    MODERATE,
    FULL,
}

/**
 * Responsibility: crowding of a group of rooms (a building or a floor).
 * @property occupants People present in the rooms, classes in progress included.
 * @property capacity Sum of the rooms' capacityMax.
 * @property ratio occupants / capacity, 0 when the capacity is 0.
 * @property level Level that matches the ratio.
 */
data class CrowdingSummary(
    val occupants: Int,
    val capacity: Int,
    val ratio: Double,
    val level: CrowdingLevel,
) {
    /** The ratio as a whole percentage, for display. */
    val percent: Int get() = Math.round(ratio * PERCENT).toInt()

    private companion object {
        const val PERCENT = 100.0
    }
}

/**
 * Responsibility: compute crowding from occupants and capacities, using the thresholds of campus.json.
 */
object Crowding {
    /**
     * Gets the level of a crowding ratio.
     * @param ratio Occupants divided by capacity.
     * @param rules The thresholds.
     * @return CALM below greenBelow, MODERATE below yellowBelow, FULL otherwise.
     */
    fun levelOf(ratio: Double, rules: CrowdingRules): CrowdingLevel {
        if (ratio < rules.greenBelow)
            return CrowdingLevel.CALM
        if (ratio < rules.yellowBelow)
            return CrowdingLevel.MODERATE
        return CrowdingLevel.FULL
    }

    /**
     * Summarizes the crowding of a group of rooms.
     * @param states The live states of the rooms.
     * @param rules The thresholds.
     * @return The summary (ratio 0 and CALM when the list is empty).
     */
    fun summarize(states: Collection<RoomState>, rules: CrowdingRules): CrowdingSummary {
        val occupants = states.sumOf { it.occupants }
        val capacity = states.sumOf { it.room.capacityMax }
        val ratio = if (capacity == 0) 0.0 else occupants.toDouble() / capacity
        return CrowdingSummary(occupants, capacity, ratio, levelOf(ratio, rules))
    }
}
