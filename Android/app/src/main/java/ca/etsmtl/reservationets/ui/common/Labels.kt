package ca.etsmtl.reservationets.ui.common

import ca.etsmtl.reservationets.R
import ca.etsmtl.reservationets.domain.Availability
import ca.etsmtl.reservationets.domain.CampusSnapshot
import ca.etsmtl.reservationets.domain.Crowding
import ca.etsmtl.reservationets.domain.CrowdingLevel
import ca.etsmtl.reservationets.domain.NoiseLevel
import ca.etsmtl.reservationets.domain.RoomState
import ca.etsmtl.reservationets.domain.UnavailableReason
import ca.etsmtl.reservationets.domain.model.Alert
import ca.etsmtl.reservationets.domain.model.AlertSeverity
import ca.etsmtl.reservationets.domain.model.Rules
import ca.etsmtl.reservationets.domain.time.TimeText

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import java.time.LocalDateTime
import java.util.Locale
import kotlin.math.roundToInt

/** Locale of every date shown in the app. */
val FRENCH: Locale = Locale.CANADA_FRENCH

/**
 * Gets the French label of a crowding level.
 * @param level The level.
 * @return "Calme", "Moyen" or "Plein".
 */
@Composable
@ReadOnlyComposable
fun crowdingLabel(level: CrowdingLevel): String = when (level) {
    CrowdingLevel.CALM -> stringResource(R.string.crowding_calm)
    CrowdingLevel.MODERATE -> stringResource(R.string.crowding_moderate)
    CrowdingLevel.FULL -> stringResource(R.string.crowding_full)
}

/**
 * Gets the French label of a noise level.
 * @param level The level.
 * @return "Silencieux", "Calme", "Animé" or "Bruyant".
 */
@Composable
@ReadOnlyComposable
fun noiseLabel(level: NoiseLevel): String = when (level) {
    NoiseLevel.SILENT -> stringResource(R.string.noise_silent)
    NoiseLevel.QUIET -> stringResource(R.string.noise_quiet)
    NoiseLevel.LIVELY -> stringResource(R.string.noise_lively)
    NoiseLevel.LOUD -> stringResource(R.string.noise_loud)
}

/**
 * Gets the French label of an alert severity.
 * @param severity The severity.
 * @return "Critique", "Avertissement" or "Information".
 */
@Composable
@ReadOnlyComposable
fun severityLabel(severity: AlertSeverity): String = when (severity) {
    AlertSeverity.CRITICAL -> stringResource(R.string.severity_critical)
    AlertSeverity.WARNING -> stringResource(R.string.severity_warning)
    AlertSeverity.INFO -> stringResource(R.string.severity_info)
}

/**
 * Writes where an alert applies: "Pavillon E, 3e étage" or "Pavillon D, tout le bâtiment".
 * @param alert The alert.
 * @param snapshot The snapshot, used to find the building and floor names.
 * @return The place.
 */
@Composable
@ReadOnlyComposable
fun alertPlace(alert: Alert, snapshot: CampusSnapshot): String {
    val building = snapshot.campus.findBuilding(alert.buildingId)
    val buildingName = building?.name ?: alert.buildingId
    val floor = alert.floor?.let { building?.findFloor(it) }
        ?: return stringResource(R.string.alert_where_building, buildingName)
    return stringResource(R.string.alert_where_floor, buildingName, floor.label)
}

/**
 * Writes the short status of a room, for lists and the plan.
 * @param state The room state.
 * @return "Libre", "Cours LOG121", "Fermée (alerte)", "Pavillon fermé" or "Pleine".
 */
@Composable
@ReadOnlyComposable
fun shortStatus(state: RoomState): String = when (state.unavailableReason) {
    null -> stringResource(R.string.status_available)
    UnavailableReason.CLASS_IN_PROGRESS -> stringResource(R.string.status_class_short, state.currentClass?.course ?: "")
    UnavailableReason.ALERT -> stringResource(R.string.status_alert_short)
    UnavailableReason.BUILDING_CLOSED -> stringResource(R.string.status_closed)
    UnavailableReason.FULL -> stringResource(R.string.status_full)
}

/**
 * Writes the full status of a room, for its detail screen.
 * @param state The room state.
 * @return For example "Cours en cours : LOG121 jusqu'à 16 h 00".
 */
@Composable
@ReadOnlyComposable
fun longStatus(state: RoomState): String {
    val currentClass = state.currentClass
    if (state.unavailableReason == UnavailableReason.CLASS_IN_PROGRESS && currentClass != null)
        return stringResource(R.string.status_class, currentClass.course, TimeText.clock(currentClass.end))
    val alert = state.blockingAlert
    if (state.unavailableReason == UnavailableReason.ALERT && alert != null)
        return stringResource(R.string.status_alert, alert.title)
    return shortStatus(state)
}

/**
 * Writes "Libre jusqu'à 15 h 30 (encore 1 h 58)".
 * @param state The room state.
 * @param now The current campus time.
 * @return The sentence, or null when the room is not available.
 */
@Composable
@ReadOnlyComposable
fun freeUntilText(state: RoomState, now: LocalDateTime): String? {
    val freeUntil = state.freeUntil
        ?: return null
    val minutes = Availability.minutesLeft(state, now)
        ?: return null
    return stringResource(R.string.free_until, TimeText.clock(freeUntil), TimeText.duration(minutes))
}

/**
 * Writes the one-line summary of a room for lists: "Libre · 12 places libres · Calme".
 * @param state The room state.
 * @return The summary.
 */
@Composable
@ReadOnlyComposable
fun roomSummary(state: RoomState): String =
    stringResource(R.string.room_summary, shortStatus(state), state.freeSeats, noiseLabel(state.noiseLevel))

/**
 * Gets how full a single room is, with the same thresholds as buildings.
 * @param state The room state.
 * @param rules The thresholds.
 * @return The level of occupants / capacityMax.
 */
fun roomCrowding(state: RoomState, rules: Rules): CrowdingLevel {
    val ratio = if (state.room.capacityMax == 0) 0.0 else state.occupants.toDouble() / state.room.capacityMax
    return Crowding.levelOf(ratio, rules.crowding)
}

/**
 * Rounds a noise measure for display.
 * @param noiseDb The noise in decibels.
 * @return The whole number of decibels.
 */
fun roundedDb(noiseDb: Double): Int = noiseDb.roundToInt()
