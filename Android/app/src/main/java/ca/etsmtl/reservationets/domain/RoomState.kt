package ca.etsmtl.reservationets.domain

import ca.etsmtl.reservationets.domain.model.Alert
import ca.etsmtl.reservationets.domain.model.Room
import ca.etsmtl.reservationets.domain.model.ScheduleEntry

import java.time.LocalTime

/**
 * Responsibility: why a room is not available right now.
 */
enum class UnavailableReason {
    BUILDING_CLOSED,
    CLASS_IN_PROGRESS,
    ALERT,
    FULL,
}

/**
 * Responsibility: the live state of one room at one moment (what every screen shows about it).
 * @property room The room as described in campus.json.
 * @property occupants People present now (the class's enrolled students during a class).
 * @property noiseDb Estimated noise now.
 * @property noiseLevel Level of noiseDb.
 * @property currentClass Class in progress, or null when there is none.
 * @property blockingAlert Active alert that closes the room, or null when there is none.
 * @property unavailableReason Why the room is not available, or null when it is available.
 * @property freeUntil When the room stops being free, or null when it is not available now.
 */
data class RoomState(
    val room: Room,
    val occupants: Int,
    val noiseDb: Double,
    val noiseLevel: NoiseLevel,
    val currentClass: ScheduleEntry?,
    val blockingAlert: Alert?,
    val unavailableReason: UnavailableReason?,
    val freeUntil: LocalTime?,
) {
    /** True when a student can walk in and sit down now. */
    val isAvailable: Boolean get() = unavailableReason == null

    /** Places left before capacityMax, never negative. */
    val freeSeats: Int get() = (room.capacityMax - occupants).coerceAtLeast(0)
}
