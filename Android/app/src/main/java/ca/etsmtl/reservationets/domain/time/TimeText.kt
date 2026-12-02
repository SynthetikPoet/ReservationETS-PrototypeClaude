package ca.etsmtl.reservationets.domain.time

import java.time.LocalTime

/**
 * Responsibility: write times and durations the way the French UI shows them ("14 h 32", "1 h 58").
 *
 * The sentences around these values ("Libre jusqu'à …") stay in strings.xml; only the numbers are here,
 * so the format matches the web prototype and can be tested on the JVM.
 */
object TimeText {
    private const val MINUTES_PER_HOUR = 60

    /**
     * Writes a time of day.
     * @param time The time.
     * @return The time as "14 h 32" or "9 h 05".
     */
    fun clock(time: LocalTime): String = "${time.hour} h ${twoDigits(time.minute)}"

    /**
     * Writes a duration.
     * @param totalMinutes The duration in minutes (negative values are treated as 0).
     * @return "45 min", "2 h" or "1 h 58".
     */
    fun duration(totalMinutes: Long): String {
        val minutes = totalMinutes.coerceAtLeast(0)
        if (minutes < MINUTES_PER_HOUR)
            return "$minutes min"

        val hours = minutes / MINUTES_PER_HOUR
        val rest = minutes % MINUTES_PER_HOUR
        if (rest == 0L)
            return "$hours h"
        return "$hours h ${twoDigits(rest.toInt())}"
    }

    private fun twoDigits(value: Int): String = value.toString().padStart(2, '0')
}
