package ca.etsmtl.reservationets.domain.model

import ca.etsmtl.reservationets.domain.time.LocalDateSerializer
import ca.etsmtl.reservationets.domain.time.LocalTimeSerializer

import java.time.LocalDate
import java.time.LocalTime
import kotlinx.serialization.Serializable

/**
 * Responsibility: one simulated booking made by the user, stored on the device.
 * @property code Confirmation number, "RES-" followed by 6 characters.
 * @property roomId Booked room.
 * @property date Day of the booking.
 * @property start Start time.
 * @property end End time.
 * @property people Number of people announced.
 */
@Serializable
data class Reservation(
    val code: String,
    val roomId: String,
    @Serializable(with = LocalDateSerializer::class) val date: LocalDate,
    @Serializable(with = LocalTimeSerializer::class) val start: LocalTime,
    @Serializable(with = LocalTimeSerializer::class) val end: LocalTime,
    val people: Int,
)
