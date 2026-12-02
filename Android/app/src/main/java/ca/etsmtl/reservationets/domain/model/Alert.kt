package ca.etsmtl.reservationets.domain.model

import ca.etsmtl.reservationets.domain.time.LocalTimeSerializer

import java.time.LocalTime
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Responsibility: an event that affects a building or one of its floors during part of the day.
 * @property id Alert id.
 * @property severity How serious it is.
 * @property title Short title.
 * @property message Full message.
 * @property buildingId Building affected.
 * @property floor Floor affected, or null when the whole building is affected.
 * @property start Start time (every day of the prototype).
 * @property end End time.
 */
@Serializable
data class Alert(
    val id: String,
    val severity: AlertSeverity,
    val title: String,
    val message: String,
    val buildingId: String,
    val floor: Int? = null,
    @Serializable(with = LocalTimeSerializer::class) val start: LocalTime,
    @Serializable(with = LocalTimeSerializer::class) val end: LocalTime,
)

/**
 * Responsibility: the three alert severities, from the least to the most serious.
 */
@Serializable
enum class AlertSeverity {
    @SerialName("info") INFO,
    @SerialName("warning") WARNING,
    @SerialName("critical") CRITICAL,
}
