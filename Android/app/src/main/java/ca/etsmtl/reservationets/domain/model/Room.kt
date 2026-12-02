package ca.etsmtl.reservationets.domain.model

import ca.etsmtl.reservationets.domain.time.LocalTimeSerializer

import java.time.LocalTime
import kotlinx.serialization.Serializable

/**
 * Responsibility: describe one room as it is in campus.json (the live values live in RoomState).
 * @property id Full id, for example "B-2504".
 * @property buildingId Id of the building.
 * @property floor Floor number.
 * @property number Room number without the building, for example "2504".
 * @property kind Machine-readable kind (classroom, lab, open, study, team).
 * @property kindLabel French label of the kind.
 * @property capacityMin Smallest group the room is meant for.
 * @property capacityMax Most people allowed.
 * @property occupants People present when the file was generated.
 * @property noiseDb Noise measured when the file was generated.
 * @property outlets Number of power outlets.
 * @property outletsFree Outlets not in use.
 * @property reservable Whether the room can be booked; otherwise it is "premier arrivé, premier servi".
 * @property features Equipment and comfort features.
 * @property plan Rectangle of the room on its floor plan.
 * @property schedule Classes of the week.
 */
@Serializable
data class Room(
    val id: String,
    val buildingId: String,
    val floor: Int,
    val number: String,
    val kind: String,
    val kindLabel: String,
    val capacityMin: Int,
    val capacityMax: Int,
    val occupants: Int,
    val noiseDb: Double,
    val outlets: Int,
    val outletsFree: Int,
    val reservable: Boolean,
    val features: List<String>,
    val plan: PlanRect,
    val schedule: List<ScheduleEntry>,
)

/**
 * Responsibility: one class booked in a room on one weekday.
 * @property day Day of the week, 1 = Monday … 5 = Friday.
 * @property start Start time.
 * @property end End time.
 * @property course Course code, for example "LOG121".
 * @property type Kind of class ("Cours", "Laboratoire", "Examen", …).
 * @property enrolled Students expected in the room.
 */
@Serializable
data class ScheduleEntry(
    val day: Int,
    @Serializable(with = LocalTimeSerializer::class) val start: LocalTime,
    @Serializable(with = LocalTimeSerializer::class) val end: LocalTime,
    val course: String,
    val type: String,
    val enrolled: Int,
) {
    /**
     * Checks whether the class is in progress at a given time of its day.
     * @param time The time to check.
     * @return True when start <= time < end.
     */
    fun isInProgressAt(time: LocalTime): Boolean = !time.isBefore(start) && time.isBefore(end)
}
