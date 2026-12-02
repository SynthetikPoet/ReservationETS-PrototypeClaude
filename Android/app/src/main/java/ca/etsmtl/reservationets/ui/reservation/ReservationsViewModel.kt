package ca.etsmtl.reservationets.ui.reservation

import ca.etsmtl.reservationets.data.AppContainer
import ca.etsmtl.reservationets.domain.CampusSnapshot
import ca.etsmtl.reservationets.domain.ReservationRules
import ca.etsmtl.reservationets.domain.ReservationStatus
import ca.etsmtl.reservationets.domain.model.Building
import ca.etsmtl.reservationets.domain.model.Reservation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Responsibility: one reservation as listed, with what is needed to describe it.
 * @property reservation The reservation.
 * @property building The room's building, or null when the room no longer exists.
 * @property floorLabel The room's floor label, or null when unknown.
 * @property status Where it stands compared to now.
 */
data class ReservationItem(
    val reservation: Reservation,
    val building: Building?,
    val floorLabel: String?,
    val status: ReservationStatus,
)

/**
 * Responsibility: what "Mes réservations" and the confirmation screen show.
 * @property snapshot The live campus.
 * @property items Reservations: in progress first, then upcoming, then past.
 */
data class ReservationsUiState(
    val snapshot: CampusSnapshot,
    val items: List<ReservationItem>,
) {
    /**
     * Finds a reservation by its confirmation number.
     * @param code The confirmation number.
     * @return The item, or null when it was cancelled or never existed.
     */
    fun find(code: String): ReservationItem? = items.firstOrNull { it.reservation.code == code }
}

/**
 * Responsibility: list the user's reservations with their status, and cancel them.
 *
 * Patterns: ViewModel of the MVVM pattern (the screen is the View, the repositories are the Model), and
 * observer of the Observer pattern: it collects the repositories' flows and publishes its own StateFlow.
 * @param container The repositories.
 */
class ReservationsViewModel(private val container: AppContainer) : ViewModel() {
    /** The screen state. */
    val uiState: StateFlow<ReservationsUiState> = combine(
            container.campusRepository.snapshot,
            container.userRepository.reservations) { snapshot, reservations ->
        buildState(snapshot, reservations)
    }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_DELAY_MILLIS),
            buildState(container.campusRepository.snapshot.value, emptyList()))

    /**
     * Cancels a reservation.
     * @param code Its confirmation number.
     */
    fun cancel(code: String) {
        viewModelScope.launch { container.userRepository.cancelReservation(code) }
    }

    private fun buildState(snapshot: CampusSnapshot, reservations: List<Reservation>): ReservationsUiState {
        val items = reservations.map { reservation ->
            val room = snapshot.campus.findRoom(reservation.roomId)
            val building = room?.let { snapshot.campus.findBuilding(it.buildingId) }
            ReservationItem(
                    reservation = reservation,
                    building = building,
                    floorLabel = room?.let { building?.findFloor(it.floor)?.label },
                    status = ReservationRules.statusOf(reservation, snapshot.now))
        }
        val sorted = items.sortedWith(
                compareBy<ReservationItem> { STATUS_ORDER.indexOf(it.status) }
                    .thenBy { it.reservation.date }
                    .thenBy { it.reservation.start })
        return ReservationsUiState(snapshot, sorted)
    }

    private companion object {
        const val STOP_DELAY_MILLIS = 5000L
        val STATUS_ORDER = listOf(ReservationStatus.ACTIVE, ReservationStatus.UPCOMING, ReservationStatus.PAST)
    }
}
