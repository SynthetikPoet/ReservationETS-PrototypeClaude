package ca.etsmtl.reservationets.domain.model

import kotlinx.serialization.Serializable

/**
 * Responsibility: hold every threshold of the app, as written in the `rules` object of campus.json.
 * @property crowding Crowding color thresholds.
 * @property noise Noise level thresholds.
 * @property reservation Reservation duration limits.
 * @property shortStayWarningMinutes Below this many free minutes, the room shows a "short stay" warning.
 * @property defaultTeamSize Team size proposed by the "En équipe" filter.
 * @property liveRefreshSeconds Delay between two simulated live updates.
 */
@Serializable
data class Rules(
    val crowding: CrowdingRules,
    val noise: NoiseRules,
    val reservation: ReservationLimits,
    val shortStayWarningMinutes: Int,
    val defaultTeamSize: Int,
    val liveRefreshSeconds: Int,
)

/**
 * Responsibility: hold the crowding ratios that separate green, yellow and red.
 * @property greenBelow A ratio below this is green ("Calme").
 * @property yellowBelow A ratio below this (and not green) is yellow ("Moyen"); otherwise red ("Plein").
 */
@Serializable
data class CrowdingRules(
    val greenBelow: Double,
    val yellowBelow: Double,
)

/**
 * Responsibility: hold the decibel limits of the four noise levels.
 * @property silentBelowDb Below this, the room is "Silencieux".
 * @property quietBelowDb Below this, the room is "Calme".
 * @property moderateBelowDb Below this, the room is "Animé"; otherwise "Bruyant".
 */
@Serializable
data class NoiseRules(
    val silentBelowDb: Int,
    val quietBelowDb: Int,
    val moderateBelowDb: Int,
)

/**
 * Responsibility: hold the duration limits of a reservation.
 * @property minMinutes Shortest reservation.
 * @property maxMinutes Longest reservation (users must book again to stay longer).
 * @property stepMinutes Durations and later start slots move in steps of this size.
 */
@Serializable
data class ReservationLimits(
    val minMinutes: Int,
    val maxMinutes: Int,
    val stepMinutes: Int,
)
