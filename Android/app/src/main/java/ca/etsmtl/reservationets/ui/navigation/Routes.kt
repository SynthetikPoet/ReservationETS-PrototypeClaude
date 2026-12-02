package ca.etsmtl.reservationets.ui.navigation

import kotlinx.serialization.Serializable

// Type-safe Navigation Compose destinations. Arguments are ids only; screens read the rest from the
// repositories, so a destination restored after process death still shows live data.

/** Home screen (building cards, search, filters, favorites). */
@Serializable
object HomeRoute

/**
 * Responsibility: destination of the building screen (its floors).
 * @property buildingId The building id.
 */
@Serializable
data class BuildingRoute(val buildingId: String)

/**
 * Responsibility: destination of the floor screen (plan and rooms).
 * @property buildingId The building id.
 * @property floor The floor number.
 */
@Serializable
data class FloorRoute(val buildingId: String, val floor: Int)

/**
 * Responsibility: destination of the room screen.
 * @property roomId The room id.
 */
@Serializable
data class RoomRoute(val roomId: String)

/**
 * Responsibility: destination of the itinerary to a room.
 * @property roomId The room id.
 */
@Serializable
data class ItineraryRoute(val roomId: String)

/**
 * Responsibility: destination of the reservation form of a room.
 * @property roomId The room id.
 */
@Serializable
data class ReserveRoute(val roomId: String)

/**
 * Responsibility: destination of the confirmation of a new reservation.
 * @property code The reservation's confirmation number.
 */
@Serializable
data class ConfirmationRoute(val code: String)

/** "Mes réservations" tab. */
@Serializable
object ReservationsRoute

/** "Alertes" tab. */
@Serializable
object AlertsRoute
