package ca.etsmtl.reservationets.ui.reservation

import ca.etsmtl.reservationets.R
import ca.etsmtl.reservationets.data.AppContainer
import ca.etsmtl.reservationets.domain.model.Reservation
import ca.etsmtl.reservationets.domain.time.TimeText
import ca.etsmtl.reservationets.ui.common.EmptyMessage
import ca.etsmtl.reservationets.ui.common.MIN_TOUCH_TARGET
import ca.etsmtl.reservationets.ui.common.SCREEN_PADDING
import ca.etsmtl.reservationets.ui.common.ScreenScaffold
import ca.etsmtl.reservationets.ui.common.SectionTitle
import ca.etsmtl.reservationets.ui.common.Stepper
import ca.etsmtl.reservationets.ui.common.freeUntilText
import ca.etsmtl.reservationets.ui.theme.OutlineWidth
import ca.etsmtl.reservationets.ui.theme.ReservationEtsTheme
import ca.etsmtl.reservationets.ui.theme.TileShape

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.time.LocalTime

/** The form is a single column; wider than this it is hard to read. */
private val FORM_MAX_WIDTH = 640.dp

/**
 * Shows the simulated reservation form: start slot, duration (never past "free until"), number of people,
 * overlap warning, then confirmation.
 * @param container The repositories.
 * @param roomId The room to book.
 * @param onBack Goes back.
 * @param onItinerary Opens the itinerary (offered when the room cannot be booked).
 * @param onConfirmed Called with the confirmation number once the reservation is saved.
 */
@Composable
fun ReserveScreen(
        container: AppContainer,
        roomId: String,
        onBack: () -> Unit,
        onItinerary: () -> Unit,
        onConfirmed: (String) -> Unit) {
    // Factory Method pattern: the lambda is the ViewModelProvider.Factory; it runs only when this screen
    // has no ViewModel yet, so the state survives a rotation. MVVM: this composable is the View.
    val viewModel: ReserveViewModel = viewModel { ReserveViewModel(container, roomId) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val room = state.room

    LaunchedEffect(state.confirmedCode) {
        state.confirmedCode?.let(onConfirmed)
    }

    ScreenScaffold(
            title = stringResource(R.string.reserve_title, roomId),
            breadcrumb = listOfNotNull(
                    stringResource(R.string.nav_home),
                    state.building?.name,
                    state.floor?.label,
                    roomId,
                    stringResource(R.string.action_reserve)),
            onBack = onBack) { padding ->
        if (room == null) {
            EmptyMessage(stringResource(R.string.not_found), Modifier.padding(padding))
            return@ScreenScaffold
        }
        Box(
                contentAlignment = Alignment.TopCenter,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)) {
            Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .widthIn(max = FORM_MAX_WIDTH)
                        .verticalScroll(rememberScrollState())
                        .padding(SCREEN_PADDING)) {
                Column {
                    Text(room.room.id, style = MaterialTheme.typography.headlineLarge)
                    Text(
                            text = listOfNotNull(room.room.kindLabel, state.building?.name, state.floor?.label).joinToString(", "),
                            style = MaterialTheme.typography.bodyLarge,
                            color = ReservationEtsTheme.extended.inkSoft)
                    freeUntilText(room, state.snapshot.now)?.let {
                        Text(it, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 4.dp))
                    }
                }

                val limits = state.snapshot.campus.rules.reservation
                val blockedMessage = when {
                    !room.room.reservable -> stringResource(R.string.first_come)
                    room.freeUntil == null -> stringResource(R.string.reserve_unavailable)
                    state.slots.isEmpty() -> stringResource(
                            R.string.reserve_too_short,
                            TimeText.duration(limits.minMinutes.toLong()),
                            TimeText.clock(room.freeUntil))
                    else -> null
                }
                if (blockedMessage != null) {
                    InfoCard(blockedMessage)
                    OutlinedButton(
                            onClick = onItinerary,
                            border = BorderStroke(OutlineWidth, ReservationEtsTheme.extended.ink),
                            modifier = Modifier.heightIn(min = MIN_TOUCH_TARGET)) {
                        Text(stringResource(R.string.action_itinerary))
                    }
                    return@Column
                }

                InfoCard(stringResource(R.string.reserve_simulation))
                StartSection(state, viewModel::selectStart)
                DurationSection(state, viewModel::selectDuration)
                PeopleSection(state, viewModel::selectPeople)
                state.overlap?.let { OverlapWarning(it) }

                Button(
                        onClick = viewModel::confirm,
                        enabled = state.end != null && state.confirmedCode == null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = MIN_TOUCH_TARGET)) {
                    Text(
                            stringResource(
                                    if (state.overlap == null) R.string.reserve_confirm else R.string.reserve_confirm_anyway))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StartSection(state: ReserveUiState, onSelect: (LocalTime) -> Unit) {
    Column {
        SectionTitle(stringResource(R.string.reserve_start))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            state.slots.forEachIndexed { index, slot ->
                val label = if (index == 0) {
                    stringResource(R.string.reserve_start_now, TimeText.clock(slot))
                } else {
                    TimeText.clock(slot)
                }
                FilterChip(
                        selected = slot == state.start,
                        onClick = { onSelect(slot) },
                        label = { Text(label) },
                        modifier = Modifier.heightIn(min = MIN_TOUCH_TARGET))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DurationSection(state: ReserveUiState, onSelect: (Int) -> Unit) {
    val limits = state.snapshot.campus.rules.reservation
    Column {
        SectionTitle(stringResource(R.string.reserve_duration))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (minutes in state.durations) {
                FilterChip(
                        selected = minutes == state.durationMinutes,
                        onClick = { onSelect(minutes) },
                        label = { Text(TimeText.duration(minutes.toLong())) },
                        modifier = Modifier.heightIn(min = MIN_TOUCH_TARGET))
            }
        }
        state.end?.let { end ->
            Text(
                    text = stringResource(R.string.reserve_end, TimeText.clock(end)),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold)
        }
        state.room?.freeUntil?.let { freeUntil ->
            Text(
                    text = stringResource(
                            R.string.reserve_limits,
                            TimeText.duration(limits.maxMinutes.toLong()),
                            TimeText.clock(freeUntil)),
                    style = MaterialTheme.typography.bodySmall,
                    color = ReservationEtsTheme.extended.inkSoft)
        }
    }
}

@Composable
private fun PeopleSection(state: ReserveUiState, onSelect: (Int) -> Unit) {
    val room = state.room?.room
        ?: return
    Column {
        SectionTitle(stringResource(R.string.reserve_people))
        Stepper(
                value = state.people,
                range = room.capacityMin..room.capacityMax,
                valueText = stringResource(R.string.people_value, state.people),
                decreaseDescription = stringResource(R.string.people_decrease),
                increaseDescription = stringResource(R.string.people_increase),
                onChange = onSelect)
        Text(
                text = stringResource(R.string.reserve_people_range, room.capacityMin, room.capacityMax),
                style = MaterialTheme.typography.bodySmall,
                color = ReservationEtsTheme.extended.inkSoft)
    }
}

@Composable
private fun OverlapWarning(overlap: Reservation) {
    val tokens = ReservationEtsTheme.extended
    val range = stringResource(R.string.schedule_time_range, TimeText.clock(overlap.start), TimeText.clock(overlap.end))
    // a yellow band on the left, like the crowding bar of the home tiles, with a warning triangle
    Row(
            Modifier
                .fillMaxWidth()
                .clip(TileShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(OutlineWidth, tokens.ink, TileShape)
                .semantics(mergeDescendants = true) {}) {
        Box(
                Modifier
                    .width(8.dp)
                    .fillMaxHeight()
                    .background(tokens.busy))
        Row(Modifier.padding(SCREEN_PADDING), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Icons.Filled.Warning, contentDescription = null, tint = tokens.ink)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                        text = stringResource(R.string.reserve_overlap, overlap.code, overlap.roomId, range),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold)
                Text(stringResource(R.string.reserve_overlap_hint), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun InfoCard(text: String) {
    Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = ReservationEtsTheme.extended.inkSoft,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, ReservationEtsTheme.extended.rule, TileShape)
                .padding(12.dp))
}
