package ca.etsmtl.reservationets.ui.reservation

import ca.etsmtl.reservationets.R
import ca.etsmtl.reservationets.data.AppContainer
import ca.etsmtl.reservationets.domain.time.TimeText
import ca.etsmtl.reservationets.ui.common.EmptyMessage
import ca.etsmtl.reservationets.ui.common.MIN_TOUCH_TARGET
import ca.etsmtl.reservationets.ui.common.SCREEN_PADDING
import ca.etsmtl.reservationets.ui.common.ScreenScaffold
import ca.etsmtl.reservationets.ui.theme.OutlineWidth
import ca.etsmtl.reservationets.ui.theme.ReservationEtsTheme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

/** The confirmation is a short single column. */
private val CONFIRMATION_MAX_WIDTH = 560.dp

/**
 * Shows the confirmation of a new reservation as a ticket: room, time range, date, people, number and the 4-hour reminder
 * (user 4 wanted a clear confirmation).
 * @param container The repositories.
 * @param code The confirmation number.
 * @param onBack Goes back (to the room).
 * @param onItinerary Opens the itinerary to the reserved room.
 * @param onReservations Opens "Mes réservations".
 * @param onHome Goes back to the home screen.
 */
@Composable
fun ConfirmationScreen(
        container: AppContainer,
        code: String,
        onBack: () -> Unit,
        onItinerary: (String) -> Unit,
        onReservations: () -> Unit,
        onHome: () -> Unit) {
    // Factory Method pattern: the lambda is the ViewModelProvider.Factory; it runs only when this screen
    // has no ViewModel yet, so the state survives a rotation. MVVM: this composable is the View.
    val viewModel: ReservationsViewModel = viewModel { ReservationsViewModel(container) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val item = state.find(code)

    ScreenScaffold(
            title = stringResource(R.string.confirmation_title),
            breadcrumb = listOf(stringResource(R.string.nav_reservations), code),
            onBack = onBack) { padding ->
        if (item == null) {
            EmptyMessage(stringResource(R.string.confirmation_missing), Modifier.padding(padding))
            return@ScreenScaffold
        }
        val reservation = item.reservation
        val maxMinutes = state.snapshot.campus.rules.reservation.maxMinutes.toLong()
        val tokens = ReservationEtsTheme.extended
        val place = listOfNotNull(item.building?.name, item.floorLabel).joinToString(", ")
        val room = listOfNotNull(reservation.roomId, item.building?.name, item.floorLabel).joinToString(", ")
        val time = stringResource(
                R.string.schedule_time_range,
                TimeText.clock(reservation.start),
                TimeText.clock(reservation.end))
        val description = "${stringResource(R.string.confirmation_room)} $room. " +
                "${stringResource(R.string.confirmation_date)} ${reservation.date.format(DATE_FORMAT)}. " +
                "${stringResource(R.string.confirmation_time)} $time. " +
                "${stringResource(R.string.confirmation_people)} ${reservation.people}"

        Box(
                contentAlignment = Alignment.TopCenter,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)) {
            Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier
                        .widthIn(max = CONFIRMATION_MAX_WIDTH)
                        .verticalScroll(rememberScrollState())
                        .padding(SCREEN_PADDING)) {
                Text(
                        text = stringResource(R.string.confirmation_title),
                        style = MaterialTheme.typography.headlineLarge,
                        modifier = Modifier.semantics { heading() })

                Ticket(
                        description = description,
                        top = { TicketDetails(reservation, place, isBig = true) },
                        stub = {
                            Column(Modifier.semantics(mergeDescendants = true) {}) {
                                Text(
                                        text = stringResource(R.string.confirmation_code_label),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = tokens.inkSoft)
                                Text(
                                        text = reservation.code,
                                        style = MaterialTheme.typography.headlineLarge.copy(letterSpacing = 1.sp))
                            }
                        })

                Text(
                        text = stringResource(R.string.confirmation_reminder, TimeText.duration(maxMinutes)),
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.inkSoft)

                Button(
                        onClick = { onItinerary(reservation.roomId) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = MIN_TOUCH_TARGET)) {
                    Text(stringResource(R.string.action_itinerary))
                }
                OutlinedButton(
                        onClick = onReservations,
                        border = BorderStroke(OutlineWidth, tokens.ink),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = MIN_TOUCH_TARGET)) {
                    Text(stringResource(R.string.confirmation_see_reservations))
                }
                TextButton(onClick = onHome, modifier = Modifier.heightIn(min = MIN_TOUCH_TARGET)) {
                    Text(stringResource(R.string.confirmation_home), color = tokens.ink)
                }
            }
        }
    }
}
