package ca.etsmtl.reservationets.data

import ca.etsmtl.reservationets.domain.CampusSnapshot
import ca.etsmtl.reservationets.domain.LiveDrift
import ca.etsmtl.reservationets.domain.model.Campus
import ca.etsmtl.reservationets.domain.time.SimulatedClock

import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Responsibility: subject of the Observer pattern for the live data (through StateFlow) and Repository of the
 * campus data. Every liveRefreshSeconds, or when the user taps refresh, it lets occupants drift and publishes
 * a new campus snapshot to its observers (the ViewModels).
 *
 * The ticker only runs while a screen collects the snapshot, so nothing drifts in the background.
 * @param campus The static data.
 * @param clock The campus clock.
 * @param scope Scope of the application, which outlives the screens.
 * @param random Source of the drift.
 */
class LiveCampusRepository(
    val campus: Campus,
    val clock: SimulatedClock,
    scope: CoroutineScope,
    private val random: Random = Random.Default,
) {
    private var occupancy: Map<String, Int> = LiveDrift.initial(campus)

    // one buffered slot, so a tap on refresh is never lost while the snapshot is being computed
    private val refreshRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    /** The latest snapshot; screens observe it. */
    val snapshot: StateFlow<CampusSnapshot> = flow {
        val refreshMillis = campus.rules.liveRefreshSeconds * MILLIS_PER_SECOND
        while (true) {
            emit(nextSnapshot())
            withTimeoutOrNull(refreshMillis) { refreshRequests.first() }
        }
    }.stateIn(scope, SharingStarted.WhileSubscribed(STOP_DELAY_MILLIS), firstSnapshot())

    /**
     * Asks for an immediate update ("Actualiser" button).
     */
    fun refresh() {
        refreshRequests.tryEmit(Unit)
    }

    private fun firstSnapshot(): CampusSnapshot = CampusSnapshot.evaluate(campus, occupancy, clock.now(), clock.isDemo)

    private fun nextSnapshot(): CampusSnapshot {
        occupancy = LiveDrift.step(campus, occupancy, random)
        return CampusSnapshot.evaluate(campus, occupancy, clock.now(), clock.isDemo)
    }

    private companion object {
        const val MILLIS_PER_SECOND = 1000L

        // keeps the ticker alive across a screen rotation
        const val STOP_DELAY_MILLIS = 5000L
    }
}
