package ca.etsmtl.reservationets.domain.time

import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Responsibility: give the campus time, which is the real time or, outside campus hours, a demo time.
 *
 * The demo offset is chosen once, when the clock is created, so that the demo time keeps moving with the
 * real time and "il y a 1 min" stays true.
 * @param realNow Source of the device time.
 */
class SimulatedClock(private val realNow: () -> LocalDateTime) {
    private val demoOffset: Duration?

    init {
        val start = realNow()
        demoOffset = if (CampusHours.isDuringCampusHours(start)) {
            null
        } else {
            Duration.between(start, CampusHours.nextDemoTime(start))
        }
    }

    /** True when the app shows a demo time instead of the real time ("Mode démo" badge). */
    val isDemo: Boolean get() = demoOffset != null

    /**
     * Gets the current campus time.
     * @return The real time, or the demo time moved forward by the time spent since the clock was created.
     */
    fun now(): LocalDateTime {
        val real = realNow()
        if (demoOffset == null)
            return real
        return real.plus(demoOffset)
    }
}

/**
 * Responsibility: rules about when the campus is "live" and which demo time replaces it otherwise.
 */
object CampusHours {
    /** First minute of real campus time. */
    val LIVE_START: LocalTime = LocalTime.of(7, 0)

    /** First minute after real campus time. */
    val LIVE_END: LocalTime = LocalTime.of(23, 0)

    /** Time of day of the demo clock. */
    val DEMO_TIME: LocalTime = LocalTime.of(14, 30)

    /**
     * Checks whether a time is a weekday between LIVE_START (included) and LIVE_END (excluded).
     * @param dateTime The time to check.
     * @return True when the real time can be used.
     */
    fun isDuringCampusHours(dateTime: LocalDateTime): Boolean {
        if (isWeekend(dateTime.dayOfWeek))
            return false
        val time = dateTime.toLocalTime()
        return !time.isBefore(LIVE_START) && time.isBefore(LIVE_END)
    }

    /**
     * Finds the next weekday at DEMO_TIME strictly after a given time.
     * @param dateTime The real time.
     * @return The demo time: today at 14:30 if that is still ahead on a weekday, else the next weekday.
     */
    fun nextDemoTime(dateTime: LocalDateTime): LocalDateTime {
        var candidate = dateTime.toLocalDate().atTime(DEMO_TIME)
        while (!candidate.isAfter(dateTime) || isWeekend(candidate.dayOfWeek)) {
            candidate = candidate.plusDays(1)
        }
        return candidate
    }

    /**
     * Checks whether a day is Saturday or Sunday.
     * @param day The day of the week.
     * @return True on a weekend.
     */
    fun isWeekend(day: DayOfWeek): Boolean = day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY
}
