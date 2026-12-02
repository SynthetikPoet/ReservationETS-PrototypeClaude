package ca.etsmtl.reservationets.ui.reservation

import ca.etsmtl.reservationets.R
import ca.etsmtl.reservationets.data.AppContainer
import ca.etsmtl.reservationets.domain.ReservationStatus
import ca.etsmtl.reservationets.domain.time.TimeText
import ca.etsmtl.reservationets.ui.common.EmptyMessage
import ca.etsmtl.reservationets.ui.common.FRENCH
import ca.etsmtl.reservationets.ui.common.MIN_TOUCH_TARGET
import ca.etsmtl.reservationets.ui.common.SCREEN_PADDING
import ca.etsmtl.reservationets.ui.common.ScreenScaffold
import ca.etsmtl.reservationets.ui.common.StatusPill
import ca.etsmtl.reservationets.ui.theme.AppTheme
import ca.etsmtl.reservationets.ui.theme.ReservationEtsTheme
import ca.etsmtl.reservationets.ui.theme.StatusColor

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.time.format.DateTimeFormatter

/** Dates are written "mardi 1 décembre". */
val DATE_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE d MMMM", FRENCH)

/** The list stays one readable column on tablets. */
private val LIST_MAX_WIDTH = 720.dp

/**
 * Shows "Mes réservations": every reservation with its status, and a cancel button with confirmation.
 * @param container The repositories.
 * @param onOpenRoom Opens the reserved room.
 */
@Composable
fun ReservationsScreen(container: AppContainer, onOpenRoom: (String) -> Unit) {
    // Factory Method pattern: the lambda is the ViewModelProvider.Factory; it runs only when this screen
    // has no ViewModel yet, so the state survives a rotation. MVVM: this composable is the View.
    val viewModel: ReservationsViewModel = viewModel { ReservationsViewModel(container) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var codeToCancel by rememberSaveable { mutableStateOf<String?>(null) }

    ScreenScaffold(title = stringResource(R.string.reservations_title), breadcrumb = emptyList(), onBack = null) { padding ->
        Box(
                contentAlignment = Alignment.TopCenter,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)) {
            if (state.items.isEmpty()) {
                EmptyMessage(stringResource(R.string.reservations_empty))
                return@Box
            }
            LazyColumn(
                    contentPadding = PaddingValues(SCREEN_PADDING),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.widthIn(max = LIST_MAX_WIDTH)) {
                items(state.items, key = { it.reservation.code }) { item ->
                    ReservationCard(
                            item = item,
                            onOpen = { onOpenRoom(item.reservation.roomId) },
                            onCancel = { codeToCancel = item.reservation.code })
                }
            }
        }
    }

    val pending = codeToCancel?.let { state.find(it) }
    if (pending != null) {
        val reservation = pending.reservation
        AlertDialog(
                onDismissRequest = { codeToCancel = null },
                title = { Text(stringResource(R.string.cancel_dialog_title)) },
                text = {
                    Text(
                            stringResource(
                                    R.string.cancel_dialog_text,
                                    reservation.code,
                                    reservation.roomId,
                                    stringResource(
                                            R.string.schedule_time_range,
                                            TimeText.clock(reservation.start),
                                            TimeText.clock(reservation.end))))
                },
                confirmButton = {
                    TextButton(onClick = {
                        viewModel.cancel(reservation.code)
                        codeToCancel = null
                    }) {
                        Text(stringResource(R.string.cancel_dialog_confirm))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { codeToCancel = null }) {
                        Text(stringResource(R.string.cancel_dialog_dismiss))
                    }
                })
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReservationCard(item: ReservationItem, onOpen: () -> Unit, onCancel: () -> Unit) {
    val reservation = item.reservation
    val tokens = ReservationEtsTheme.extended
    val (statusText, statusColor) = statusStyle(item.status)
    val place = listOfNotNull(item.building?.name, item.floorLabel).joinToString(", ")
    val time = stringResource(
            R.string.schedule_time_range,
            TimeText.clock(reservation.start),
            TimeText.clock(reservation.end))
    val description = "${reservation.roomId}, $place. ${reservation.date.format(DATE_FORMAT)}, $time, " +
            stringResource(R.string.people_value, reservation.people)
    // a past reservation is a spent ticket: the same shape, its stub in the quiet color
    Ticket(
            description = description,
            modifier = Modifier.clickable(onClick = onOpen),
            top = { TicketDetails(reservation, place, isBig = false) },
            stub = {
                FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        itemVerticalAlignment = Alignment.CenterVertically) {
                    Text(
                            text = reservation.code,
                            style = MaterialTheme.typography.headlineMedium,
                            color = if (item.status == ReservationStatus.PAST) tokens.inkSoft else tokens.ink)
                    StatusPill(statusText, statusColor.container, statusColor.onContainer)
                }
                if (item.status != ReservationStatus.PAST) {
                    TextButton(onClick = onCancel, modifier = Modifier.heightIn(min = MIN_TOUCH_TARGET)) {
                        Icon(Icons.Filled.Delete, contentDescription = null, tint = tokens.ink)
                        Text(stringResource(R.string.reservation_cancel), Modifier.padding(start = 8.dp), color = tokens.ink)
                    }
                }
            })
}

@Composable
private fun statusStyle(status: ReservationStatus): Pair<String, StatusColor> = when (status) {
    ReservationStatus.ACTIVE -> stringResource(R.string.reservation_status_active) to AppTheme.statusColors.calm
    ReservationStatus.UPCOMING -> stringResource(R.string.reservation_status_upcoming) to StatusColor(
            ReservationEtsTheme.extended.route,
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer)
    ReservationStatus.PAST -> stringResource(R.string.reservation_status_past) to AppTheme.statusColors.unavailable
}
