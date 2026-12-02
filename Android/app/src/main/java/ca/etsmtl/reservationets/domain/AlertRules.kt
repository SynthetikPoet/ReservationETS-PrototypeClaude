package ca.etsmtl.reservationets.domain

import ca.etsmtl.reservationets.domain.model.Alert
import ca.etsmtl.reservationets.domain.model.AlertSeverity
import ca.etsmtl.reservationets.domain.model.Room

import java.time.LocalTime

/**
 * Responsibility: decide when an alert is active and which rooms it affects or blocks.
 */
object AlertRules {
    /**
     * Checks whether an alert is in progress.
     * @param alert The alert.
     * @param time The current time of day.
     * @return True when start <= time < end.
     */
    fun isActive(alert: Alert, time: LocalTime): Boolean = !time.isBefore(alert.start) && time.isBefore(alert.end)

    /**
     * Checks whether an alert has not started yet today.
     * @param alert The alert.
     * @param time The current time of day.
     * @return True when the alert starts after the given time.
     */
    fun isUpcoming(alert: Alert, time: LocalTime): Boolean = alert.start.isAfter(time)

    /**
     * Checks whether an alert concerns a floor (or the whole building when floor is null).
     * @param alert The alert.
     * @param buildingId The building id.
     * @param floor The floor number, or null to accept an alert on any floor of the building.
     * @return True when the alert is on this building and, if given, this floor.
     */
    fun concerns(alert: Alert, buildingId: String, floor: Int?): Boolean {
        if (alert.buildingId != buildingId)
            return false
        if (floor == null || alert.floor == null)
            return true
        return alert.floor == floor
    }

    /**
     * Checks whether an alert makes a room unusable: a critical alert on its building or floor, or a
     * closure (info) alert on its floor. A warning alert only informs.
     * @param alert The alert.
     * @param room The room.
     * @return True when the room is not available while the alert is active.
     */
    fun blocks(alert: Alert, room: Room): Boolean {
        if (!concerns(alert, room.buildingId, room.floor))
            return false
        return when (alert.severity) {
            AlertSeverity.CRITICAL -> true
            AlertSeverity.INFO -> alert.floor == room.floor
            AlertSeverity.WARNING -> false
        }
    }

    /**
     * Sorts alerts from the most to the least serious, then by start time.
     * @param alerts The alerts.
     * @return A new sorted list.
     */
    fun bySeverity(alerts: List<Alert>): List<Alert> =
        alerts.sortedWith(compareByDescending<Alert> { it.severity.ordinal }.thenBy { it.start })
}
