package ca.etsmtl.reservationets.domain

import ca.etsmtl.reservationets.domain.model.Campus

import kotlin.random.Random

/**
 * Responsibility: simulate people arriving and leaving, so the "live" data visibly changes.
 */
object LiveDrift {
    /** A room changes by at most this many people per update. */
    const val MAX_STEP = 1

    /**
     * Gets the occupants written in campus.json.
     * @param campus The static data.
     * @return Occupants by room id.
     */
    fun initial(campus: Campus): Map<String, Int> = campus.rooms.associate { it.id to it.occupants }

    /**
     * Moves every room by −1, 0 or +1 occupant, kept between 0 and capacityMax.
     * @param campus The static data.
     * @param occupancy Current occupants by room id.
     * @param random Source of randomness (seeded in tests).
     * @return New occupants by room id.
     */
    fun step(campus: Campus, occupancy: Map<String, Int>, random: Random): Map<String, Int> {
        val next = LinkedHashMap<String, Int>(campus.rooms.size)
        for (room in campus.rooms) {
            val current = occupancy[room.id] ?: room.occupants
            val change = random.nextInt(-MAX_STEP, MAX_STEP + 1)
            next[room.id] = (current + change).coerceIn(0, room.capacityMax)
        }
        return next
    }
}
