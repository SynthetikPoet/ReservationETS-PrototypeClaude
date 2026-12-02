package ca.etsmtl.reservationets.ui.reservation

import ca.etsmtl.reservationets.data.AppContainer
import ca.etsmtl.reservationets.domain.CampusSnapshot
import ca.etsmtl.reservationets.domain.ReservationRules
import ca.etsmtl.reservationets.domain.RoomState
import ca.etsmtl.reservationets.domain.model.Building
import ca.etsmtl.reservationets.domain.model.Floor
import ca.etsmtl.reservationets.domain.model.Reservation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.time.LocalTime
import kotlin.random.Random
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Responsibility: the choices the user made in the reservation form.
 * @property start Chosen start time, or null for the first slot ("Maintenant").
 * @property durationMinutes Chosen duration, or null for the default one.
 * @property people Chosen number of people, or null for the room's minimum.
 */
private data class ReserveForm(
    val start: LocalTime? = null,
    val durationMinutes: Int? = null,
    val people: Int? = null,
)

/**
 * Responsibility: what the reservation form shows.
 * @property snapshot The live campus.
 * @property room The room's state, or null when the id is unknown.
 * @property building The room's building, or null when unknown.
 * @property floor The room's floor, or null when unknown.
 * @property slots Start times the user can pick (empty when the room cannot be booked now).
 * @property start Selected start, or null when there is no slot.
 * @property durations Durations allowed for the selected start, in minutes.
 * @property durationMinutes Selected duration, or null when there is no slot.
 * @property end End of the selected range, or null when there is no slot.
 * @property people Selected number of people.
 * @property overlap The user's reservation that overlaps the selected range, or null when there is none.
 * @property confirmedCode Code of the reservation just saved, or null before confirmation.
 */
data class ReserveUiState(
    val snapshot: CampusSnapshot,
    val room: RoomState?,
    val building: Building?,
    val floor: Floor?,
    val slots: List<LocalTime>,
    val start: LocalTime?,
    val durations: List<Int>,
    val durationMinutes: Int?,
    val end: LocalTime?,
    val people: Int,
    val overlap: Reservation?,
    val confirmedCode: String?,
)

/**
 * Responsibility: run the simulated reservation form: offer only valid slots and durations, warn about an
 * overlapping reservation, then save the reservation.
 *
 * Patterns: ViewModel of the MVVM pattern (the screen is the View, the repositories are the Model), and
 * observer of the Observer pattern: it collects the repositories' flows and publishes its own StateFlow.
 * @param container The repositories.
 * @param roomId The room to book.
 */
class ReserveViewModel(private val container: AppContainer, private val roomId: String) : ViewModel() {
    private val form = MutableStateFlow(ReserveForm())
    private val confirmedCode = MutableStateFlow<String?>(null)

    /** The screen state. */
    val uiState: StateFlow<ReserveUiState> = combine(
            container.campusRepository.snapshot,
            container.userRepository.reservations,
            form,
            confirmedCode) { snapshot, reservations, currentForm, code ->
        buildState(snapshot, reservations, currentForm, code)
    }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_DELAY_MILLIS),
            buildState(container.campusRepository.snapshot.value, emptyList(), ReserveForm(), null))

    /**
     * Selects a start time.
     * @param start One of the offered slots.
     */
    fun selectStart(start: LocalTime) {
        form.update { it.copy(start = start) }
    }

    /**
     * Selects a duration.
     * @param minutes One of the offered durations.
     */
    fun selectDuration(minutes: Int) {
        form.update { it.copy(durationMinutes = minutes) }
    }

    /**
     * Changes the number of people.
     * @param people The new number (kept within the room's capacity by the state).
     */
    fun selectPeople(people: Int) {
        form.update { it.copy(people = people) }
    }

    /**
     * Saves the reservation shown in the form; the screen then navigates to the confirmation.
     */
    fun confirm() {
        val state = uiState.value
        val room = state.room
        val start = state.start
        val end = state.end
        if (room == null || start == null || end == null || state.confirmedCode != null)
            return

        val reservation = Reservation(
                code = ReservationRules.createCode(Random.Default),
                roomId = room.room.id,
                date = state.snapshot.now.toLocalDate(),
                start = start,
                end = end,
                people = state.people)
        viewModelScope.launch {
            container.userRepository.addReservation(reservation)
            confirmedCode.value = reservation.code
        }
    }

    private fun buildState(
            snapshot: CampusSnapshot,
            reservations: List<Reservation>,
            currentForm: ReserveForm,
            code: String?): ReserveUiState {
        val room = snapshot.stateOf(roomId)
        val building = room?.let { snapshot.campus.findBuilding(it.room.buildingId) }
        val floor = room?.let { building?.findFloor(it.room.floor) }
        val limits = snapshot.campus.rules.reservation
        val freeUntil = room?.freeUntil
        val slots = if (room != null && room.room.reservable && freeUntil != null) {
            ReservationRules.startSlots(snapshot.now.toLocalTime(), freeUntil, limits)
        } else {
            emptyList()
        }
        // a chosen slot can disappear as time passes; fall back to the first one ("Maintenant")
        val start = currentForm.start?.takeIf { it in slots } ?: slots.firstOrNull()
        val durations = if (start != null && freeUntil != null) {
            ReservationRules.durations(start, freeUntil, limits)
        } else {
            emptyList()
        }
        val duration = currentForm.durationMinutes?.takeIf { it in durations }
            ?: durations.lastOrNull { it <= DEFAULT_DURATION_MINUTES }
        val end = if (start != null && duration != null) start.plusMinutes(duration.toLong()) else null
        val capacity = room?.let { it.room.capacityMin..it.room.capacityMax } ?: 1..1
        val people = (currentForm.people ?: capacity.first).coerceIn(capacity)
        val overlap = if (start != null && end != null && code == null) {
            ReservationRules.findOverlap(reservations, snapshot.now.toLocalDate(), start, end)
        } else {
            null
        }

        return ReserveUiState(
                snapshot = snapshot,
                room = room,
                building = building,
                floor = floor,
                slots = slots,
                start = start,
                durations = durations,
                durationMinutes = duration,
                end = end,
                people = people,
                overlap = overlap,
                confirmedCode = code)
    }

    private companion object {
        const val STOP_DELAY_MILLIS = 5000L

        // proposed first when it fits; the user picks any other allowed duration
        const val DEFAULT_DURATION_MINUTES = 60
    }
}
