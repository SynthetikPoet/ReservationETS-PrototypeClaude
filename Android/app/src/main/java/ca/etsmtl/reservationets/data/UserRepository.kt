package ca.etsmtl.reservationets.data

import ca.etsmtl.reservationets.domain.model.Reservation

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Responsibility: Repository pattern over DataStore: keep the user's favorite rooms and reservations on the
 * device. Subject of the Observer pattern (through Flow): DataStore emits again after every edit.
 * @param dataStore The preferences store.
 */
class UserRepository(private val dataStore: DataStore<Preferences>) {
    /** Ids of the starred rooms. */
    val favorites: Flow<Set<String>> = dataStore.data.map { it[FAVORITES] ?: emptySet() }

    /** Reservations, in the order they were made. */
    val reservations: Flow<List<Reservation>> = dataStore.data.map { CampusJson.parseReservations(it[RESERVATIONS]) }

    /**
     * Stars or unstars a room.
     * @param roomId The room id.
     */
    suspend fun toggleFavorite(roomId: String) {
        dataStore.edit { preferences ->
            val current = preferences[FAVORITES] ?: emptySet()
            preferences[FAVORITES] = if (roomId in current) current - roomId else current + roomId
        }
    }

    /**
     * Saves a new reservation.
     * @param reservation The reservation.
     */
    suspend fun addReservation(reservation: Reservation) {
        dataStore.edit { preferences ->
            val current = CampusJson.parseReservations(preferences[RESERVATIONS])
            preferences[RESERVATIONS] = CampusJson.writeReservations(current + reservation)
        }
    }

    /**
     * Cancels (deletes) a reservation.
     * @param code The reservation's confirmation number.
     */
    suspend fun cancelReservation(code: String) {
        dataStore.edit { preferences ->
            val current = CampusJson.parseReservations(preferences[RESERVATIONS])
            preferences[RESERVATIONS] = CampusJson.writeReservations(current.filter { it.code != code })
        }
    }

    private companion object {
        val FAVORITES = stringSetPreferencesKey("favorite_room_ids")
        val RESERVATIONS = stringPreferencesKey("reservations_json")
    }
}
