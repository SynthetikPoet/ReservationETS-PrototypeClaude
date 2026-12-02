package ca.etsmtl.reservationets.domain

import ca.etsmtl.reservationets.data.CampusJson
import ca.etsmtl.reservationets.domain.model.Alert
import ca.etsmtl.reservationets.domain.model.AlertSeverity
import ca.etsmtl.reservationets.domain.model.Building
import ca.etsmtl.reservationets.domain.model.Campus
import ca.etsmtl.reservationets.domain.model.CrowdingRules
import ca.etsmtl.reservationets.domain.model.Floor
import ca.etsmtl.reservationets.domain.model.MapPoint
import ca.etsmtl.reservationets.domain.model.NoiseRules
import ca.etsmtl.reservationets.domain.model.PlanRect
import ca.etsmtl.reservationets.domain.model.ReservationLimits
import ca.etsmtl.reservationets.domain.model.Room
import ca.etsmtl.reservationets.domain.model.Rules
import ca.etsmtl.reservationets.domain.model.ScheduleEntry

import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Responsibility: small hand-made campus objects for the tests (default arguments act as a builder).
 */
object TestData {
    /** Tuesday 1 December 2026, the day the prototype was written. */
    val TUESDAY: LocalDate = LocalDate.of(2026, 12, 1)

    val RULES = Rules(
            crowding = CrowdingRules(greenBelow = 0.5, yellowBelow = 0.8),
            noise = NoiseRules(silentBelowDb = 40, quietBelowDb = 50, moderateBelowDb = 60),
            reservation = ReservationLimits(minMinutes = 30, maxMinutes = 240, stepMinutes = 30),
            shortStayWarningMinutes = 30,
            defaultTeamSize = 4,
            liveRefreshSeconds = 30)

    // corridor from y = 42 to y = 58, like every floor of campus.json
    val CORRIDOR = PlanRect(0.0, 42.0, 100.0, 16.0)
    val ELEVATOR = PlanRect(0.0, 45.0, 5.0, 10.0)

    fun tuesdayAt(hour: Int, minute: Int): LocalDateTime = TUESDAY.atTime(hour, minute)

    fun time(text: String): LocalTime = LocalTime.parse(text)

    fun room(
            id: String = "B-2504",
            floor: Int = 2,
            capacityMin: Int = 1,
            capacityMax: Int = 10,
            occupants: Int = 2,
            noiseDb: Double = 45.0,
            outletsFree: Int = 4,
            reservable: Boolean = true,
            plan: PlanRect = PlanRect(5.0, 5.0, 40.0, 35.0),
            schedule: List<ScheduleEntry> = emptyList()): Room =
        Room(
                id = id,
                buildingId = id.substringBefore('-'),
                floor = floor,
                number = id.substringAfter('-'),
                kind = "study",
                kindLabel = "Salle d'étude",
                capacityMin = capacityMin,
                capacityMax = capacityMax,
                occupants = occupants,
                noiseDb = noiseDb,
                outlets = 8,
                outletsFree = outletsFree,
                reservable = reservable,
                features = emptyList(),
                plan = plan,
                schedule = schedule)

    fun entry(day: Int, start: String, end: String, enrolled: Int = 20): ScheduleEntry =
        ScheduleEntry(day, time(start), time(end), "LOG121", "Cours", enrolled)

    fun floor(number: Int, vararg roomIds: String): Floor =
        Floor(number, "${number}e étage", ELEVATOR, CORRIDOR, roomIds.toList())

    fun building(id: String = "B", floors: List<Floor> = listOf(floor(1), floor(2, "B-2504"))): Building =
        Building(
                id = id,
                name = "Pavillon $id",
                shortName = id,
                entrance = "Entrée principale",
                map = MapPoint(50.0, 50.0),
                open = time("07:00"),
                close = time("23:00"),
                floors = floors)

    fun alert(
            severity: AlertSeverity,
            buildingId: String = "B",
            floor: Int? = null,
            start: String = "13:00",
            end: String = "14:00"): Alert =
        Alert("AL", severity, "Titre", "Message", buildingId, floor, time(start), time(end))

    fun campus(rooms: List<Room>, buildings: List<Building>, alerts: List<Alert> = emptyList()): Campus =
        Campus(RULES, buildings, rooms, alerts)

    /**
     * Loads the real shared/campus.json (path given by the build, or found from the module folder).
     * @return The parsed campus.
     */
    fun realCampus(): Campus {
        val path = System.getProperty("campusJson") ?: "../../shared/campus.json"
        return CampusJson.parseCampus(File(path).readText(Charsets.UTF_8))
    }
}
