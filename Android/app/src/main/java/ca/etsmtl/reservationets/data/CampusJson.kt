package ca.etsmtl.reservationets.data

import ca.etsmtl.reservationets.domain.model.Campus
import ca.etsmtl.reservationets.domain.model.Reservation

import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/**
 * Responsibility: convert campus.json and the stored reservations from and to JSON.
 *
 * No Android imports here, so the parser is tested on the JVM against the real campus.json.
 */
object CampusJson {
    // campus.json has fields the app does not use (generatedWith, kindLabel duplicates…)
    private val JSON = Json { ignoreUnknownKeys = true }

    private val RESERVATIONS = ListSerializer(Reservation.serializer())

    /**
     * Parses campus.json.
     * @param text The file content.
     * @return The campus.
     */
    fun parseCampus(text: String): Campus = JSON.decodeFromString(Campus.serializer(), text)

    /**
     * Parses the stored reservations.
     * @param text JSON written by [writeReservations].
     * @return The reservations (empty for blank or unreadable text, so a bad save never crashes the app).
     */
    fun parseReservations(text: String?): List<Reservation> {
        if (text.isNullOrBlank())
            return emptyList()
        return try {
            JSON.decodeFromString(RESERVATIONS, text)
        } catch (exception: RuntimeException) {
            // SerializationException for bad JSON, DateTimeParseException for a bad date: both mean "start over"
            emptyList()
        }
    }

    /**
     * Writes reservations as JSON.
     * @param reservations The reservations.
     * @return The JSON text.
     */
    fun writeReservations(reservations: List<Reservation>): String = JSON.encodeToString(RESERVATIONS, reservations)
}
