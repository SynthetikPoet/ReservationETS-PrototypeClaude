package ca.etsmtl.reservationets.domain

import ca.etsmtl.reservationets.domain.model.Alert
import ca.etsmtl.reservationets.domain.model.Building
import ca.etsmtl.reservationets.domain.model.Room
import ca.etsmtl.reservationets.domain.model.Rules
import ca.etsmtl.reservationets.domain.model.ScheduleEntry

import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Responsibility: decide whether a room is available now and until when (SPEC §2 and §3).
 */
object Availability {
    /**
     * Checks whether a building is open.
     * @param building The building.
     * @param time The time of day.
     * @return True when open <= time < close.
     */
    fun isOpen(building: Building, time: LocalTime): Boolean =
        !time.isBefore(building.open) && time.isBefore(building.close)

    /**
     * Finds the class in progress in a room.
     * @param room The room.
     * @param now The current campus time.
     * @return The class, or null when no class is in progress.
     */
    fun currentClass(room: Room, now: LocalDateTime): ScheduleEntry? {
        val day = now.dayOfWeek.value
        val time = now.toLocalTime()
        return room.schedule.firstOrNull { it.day == day && it.isInProgressAt(time) }
    }

    /**
     * Lists today's classes of a room, in time order.
     * @param room The room.
     * @param now The current campus time.
     * @return Today's classes (empty on a day without classes).
     */
    fun classesToday(room: Room, now: LocalDateTime): List<ScheduleEntry> {
        val day = now.dayOfWeek.value
        return room.schedule.filter { it.day == day }.sortedBy { it.start }
    }

    /**
     * Builds the live state of a room.
     * @param room The room.
     * @param building The room's building.
     * @param occupantsOutsideClass Simulated occupants, used when no class is in progress.
     * @param alerts Every alert of the day.
     * @param now The current campus time.
     * @param rules The thresholds.
     * @return The state, with freeUntil set only when the room is available.
     */
    fun evaluate(
            room: Room,
            building: Building,
            occupantsOutsideClass: Int,
            alerts: List<Alert>,
            now: LocalDateTime,
            rules: Rules): RoomState {
        val time = now.toLocalTime()
        val currentClass = currentClass(room, now)
        val occupants = currentClass?.enrolled ?: occupantsOutsideClass
        val noiseDb = Noise.estimate(room, occupants)
        val blockingAlert = alerts.firstOrNull { AlertRules.isActive(it, time) && AlertRules.blocks(it, room) }

        val reason = when {
            !isOpen(building, time) -> UnavailableReason.BUILDING_CLOSED
            currentClass != null -> UnavailableReason.CLASS_IN_PROGRESS
            blockingAlert != null -> UnavailableReason.ALERT
            occupants >= room.capacityMax -> UnavailableReason.FULL
            else -> null
        }
        val freeUntil = if (reason == null) freeUntil(room, building, alerts, now) else null

        return RoomState(
                room = room,
                occupants = occupants,
                noiseDb = noiseDb,
                noiseLevel = Noise.levelOf(noiseDb, rules.noise),
                currentClass = currentClass,
                blockingAlert = blockingAlert,
                unavailableReason = reason,
                freeUntil = freeUntil)
    }

    /**
     * Finds when a free room stops being free: the next class today, the next alert that would block it, or
     * the building's closing time, whichever comes first.
     * @param room The room.
     * @param building The room's building.
     * @param alerts Every alert of the day.
     * @param now The current campus time.
     * @return The time the room stops being free.
     */
    fun freeUntil(room: Room, building: Building, alerts: List<Alert>, now: LocalDateTime): LocalTime {
        val time = now.toLocalTime()
        var earliest = building.close

        for (entry in classesToday(room, now)) {
            if (entry.start.isAfter(time) && entry.start.isBefore(earliest)) {
                earliest = entry.start
            }
        }
        for (alert in alerts) {
            if (AlertRules.blocks(alert, room) && alert.start.isAfter(time) && alert.start.isBefore(earliest)) {
                earliest = alert.start
            }
        }
        return earliest
    }

    /**
     * Counts the minutes left before a free room stops being free.
     * @param state The room state.
     * @param now The current campus time.
     * @return The minutes left, or null when the room is not available.
     */
    fun minutesLeft(state: RoomState, now: LocalDateTime): Long? {
        val freeUntil = state.freeUntil
            ?: return null
        return Duration.between(now.toLocalTime(), freeUntil).toMinutes().coerceAtLeast(0)
    }

    /**
     * Checks whether the user should be warned that a class (or a closure) starts soon.
     * @param state The room state.
     * @param now The current campus time.
     * @param rules The thresholds (shortStayWarningMinutes).
     * @return True when the room is available but for less than shortStayWarningMinutes.
     */
    fun isShortStay(state: RoomState, now: LocalDateTime, rules: Rules): Boolean {
        val minutes = minutesLeft(state, now)
            ?: return false
        return minutes < rules.shortStayWarningMinutes
    }
}
