package ca.etsmtl.reservationets.domain

import ca.etsmtl.reservationets.domain.model.NoiseRules
import ca.etsmtl.reservationets.domain.model.Room

/**
 * Responsibility: the four noise levels, from the quietest to the loudest.
 */
enum class NoiseLevel {
    SILENT,
    QUIET,
    LIVELY,
    LOUD,
}

/**
 * Responsibility: turn decibels into a noise level, and estimate the noise of a room from its occupants.
 */
object Noise {
    /** Each person more (or less) than in campus.json adds (or removes) about this many decibels. */
    const val DB_PER_PERSON = 1.5

    /** The simulated noise never goes below this: an empty room still has ventilation noise. */
    const val MIN_DB = 30.0

    /** The simulated noise never goes above this. */
    const val MAX_DB = 85.0

    /**
     * Gets the level of a measured noise.
     * @param noiseDb The noise in decibels.
     * @param rules The thresholds.
     * @return SILENT, QUIET, LIVELY or LOUD.
     */
    fun levelOf(noiseDb: Double, rules: NoiseRules): NoiseLevel {
        if (noiseDb < rules.silentBelowDb)
            return NoiseLevel.SILENT
        if (noiseDb < rules.quietBelowDb)
            return NoiseLevel.QUIET
        if (noiseDb < rules.moderateBelowDb)
            return NoiseLevel.LIVELY
        return NoiseLevel.LOUD
    }

    /**
     * Estimates the noise of a room for a number of occupants, starting from the measure in campus.json.
     * @param room The room and its measured noise.
     * @param occupants The people present now.
     * @return The estimated noise, between MIN_DB and MAX_DB.
     */
    fun estimate(room: Room, occupants: Int): Double {
        val difference = occupants - room.occupants
        return (room.noiseDb + DB_PER_PERSON * difference).coerceIn(MIN_DB, MAX_DB)
    }

    /**
     * Checks whether a level counts as "au calme" for the filter of the same name.
     * @param level The noise level.
     * @return True for SILENT and QUIET.
     */
    fun isQuiet(level: NoiseLevel): Boolean = level == NoiseLevel.SILENT || level == NoiseLevel.QUIET
}
