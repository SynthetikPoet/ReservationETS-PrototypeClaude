package ca.etsmtl.reservationets.domain

import ca.etsmtl.reservationets.domain.model.Reservation
import ca.etsmtl.reservationets.domain.model.ReservationLimits

import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import kotlin.random.Random

/**
 * Responsibility: where a reservation stands compared to now.
 */
enum class ReservationStatus {
    UPCOMING,
    ACTIVE,
    PAST,
}

/**
 * Responsibility: the rules of the simulated booking: start slots, durations, overlaps and codes.
 */
object ReservationRules {
    /** Every confirmation number starts with this. */
    const val CODE_PREFIX = "RES-"

    /** Characters after the prefix. */
    const val CODE_LENGTH = 6

    // no 0/O or 1/I: the code is read aloud or copied by hand
    private const val CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

    private const val MINUTES_PER_HOUR = 60
    private const val MINUTES_PER_DAY = 24 * MINUTES_PER_HOUR

    /**
     * Lists the start times the user can pick: now, then every step (on the clock: 15:00, 15:30…), as long
     * as the shortest reservation still fits before freeUntil.
     * @param now The current time (seconds are dropped).
     * @param freeUntil When the room stops being free.
     * @param limits The duration limits.
     * @return The start times, now first (empty when even the shortest reservation does not fit).
     */
    fun startSlots(now: LocalTime, freeUntil: LocalTime, limits: ReservationLimits): List<LocalTime> {
        val start = now.withSecond(0).withNano(0)
        val slots = ArrayList<LocalTime>()
        if (fits(start, limits.minMinutes, freeUntil)) {
            slots.add(start)
        }

        val minutesOfDay = start.hour * MINUTES_PER_HOUR + start.minute
        var slotMinutes = (minutesOfDay / limits.stepMinutes + 1) * limits.stepMinutes
        while (slotMinutes < MINUTES_PER_DAY) {
            val slot = LocalTime.of(slotMinutes / MINUTES_PER_HOUR, slotMinutes % MINUTES_PER_HOUR)
            if (!fits(slot, limits.minMinutes, freeUntil))
                break
            slots.add(slot)
            slotMinutes += limits.stepMinutes
        }
        return slots
    }

    /**
     * Lists the durations the user can pick for a start time: minMinutes to maxMinutes in steps, never
     * past freeUntil.
     * @param start The chosen start time.
     * @param freeUntil When the room stops being free.
     * @param limits The duration limits.
     * @return The durations in minutes, shortest first (empty when none fits).
     */
    fun durations(start: LocalTime, freeUntil: LocalTime, limits: ReservationLimits): List<Int> {
        val durations = ArrayList<Int>()
        var minutes = limits.minMinutes
        while (minutes <= limits.maxMinutes && fits(start, minutes, freeUntil)) {
            durations.add(minutes)
            minutes += limits.stepMinutes
        }
        return durations
    }

    /**
     * Finds an existing reservation of the user that overlaps a new time range on the same day, in any room
     * (a person cannot be in two rooms at once).
     * @param reservations The user's reservations.
     * @param date The day of the new reservation.
     * @param start Start of the new reservation.
     * @param end End of the new reservation.
     * @return The first overlapping reservation, or null when there is none.
     */
    fun findOverlap(reservations: List<Reservation>, date: LocalDate, start: LocalTime, end: LocalTime): Reservation? =
        reservations.firstOrNull { it.date == date && it.start.isBefore(end) && start.isBefore(it.end) }

    /**
     * Creates a confirmation number.
     * @param random Source of randomness (seeded in tests).
     * @return "RES-" followed by CODE_LENGTH characters.
     */
    fun createCode(random: Random): String {
        val builder = StringBuilder(CODE_PREFIX)
        repeat(CODE_LENGTH) {
            builder.append(CODE_ALPHABET[random.nextInt(CODE_ALPHABET.length)])
        }
        return builder.toString()
    }

    /**
     * Gets where a reservation stands compared to now.
     * @param reservation The reservation.
     * @param now The current campus time.
     * @return UPCOMING, ACTIVE or PAST.
     */
    fun statusOf(reservation: Reservation, now: LocalDateTime): ReservationStatus {
        val start = reservation.date.atTime(reservation.start)
        val end = reservation.date.atTime(reservation.end)
        if (now.isBefore(start))
            return ReservationStatus.UPCOMING
        if (now.isBefore(end))
            return ReservationStatus.ACTIVE
        return ReservationStatus.PAST
    }

    private fun fits(start: LocalTime, minutes: Int, freeUntil: LocalTime): Boolean {
        val available = Duration.between(start, freeUntil).toMinutes()
        return available >= minutes
    }
}
