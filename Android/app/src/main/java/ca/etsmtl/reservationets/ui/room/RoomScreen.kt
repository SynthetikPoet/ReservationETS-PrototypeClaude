package ca.etsmtl.reservationets.ui.room

import ca.etsmtl.reservationets.R
import ca.etsmtl.reservationets.data.AppContainer
import ca.etsmtl.reservationets.domain.Availability
import ca.etsmtl.reservationets.domain.NoiseLevel
import ca.etsmtl.reservationets.domain.RoomState
import ca.etsmtl.reservationets.domain.model.ScheduleEntry
import ca.etsmtl.reservationets.domain.time.TimeText
import ca.etsmtl.reservationets.ui.common.EmptyMessage
import ca.etsmtl.reservationets.ui.common.FactTile
import ca.etsmtl.reservationets.ui.common.MAX_CONTENT_WIDTH
import ca.etsmtl.reservationets.ui.common.MIN_TOUCH_TARGET
import ca.etsmtl.reservationets.ui.common.SCREEN_PADDING
import ca.etsmtl.reservationets.ui.common.ScreenScaffold
import ca.etsmtl.reservationets.ui.common.SectionTitle
import ca.etsmtl.reservationets.ui.common.StatusPill
import ca.etsmtl.reservationets.ui.common.UpdateBar
import ca.etsmtl.reservationets.ui.common.WIDE_LAYOUT_MIN_WIDTH
import ca.etsmtl.reservationets.ui.common.freeUntilText
import ca.etsmtl.reservationets.ui.common.longStatus
import ca.etsmtl.reservationets.ui.common.noiseLabel
import ca.etsmtl.reservationets.ui.common.roundedDb
import ca.etsmtl.reservationets.ui.theme.AppTheme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

/** Monday … Friday, as in schedule entries. */
private val WEEKDAYS = 1..5

private val NOISE_BAR_WIDTH = 6.dp
private val NOISE_BAR_BASE_HEIGHT = 8.dp
private val NOISE_BAR_STEP = 5.dp

/**
 * Shows everything about a room: live status, "Libre jusqu'à", capacity, people, noise, outlets,
 * equipment, today's and the week's schedule, and the two separate actions "Itinéraire" and "Réserver".
 * @param container The repositories.
 * @param roomId The room.
 * @param onBack Goes back.
 * @param onItinerary Opens the itinerary to the room.
 * @param onReserve Opens the reservation form.
 */
@Composable
fun RoomScreen(
        container: AppContainer,
        roomId: String,
        onBack: () -> Unit,
        onItinerary: () -> Unit,
        onReserve: () -> Unit) {
    // Factory Method pattern: the lambda is the ViewModelProvider.Factory; it runs only when this screen
    // has no ViewModel yet, so the state survives a rotation. MVVM: this composable is the View.
    val viewModel: RoomViewModel = viewModel { RoomViewModel(container, roomId) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val room = state.room

    ScreenScaffold(
            title = roomId,
            breadcrumb = listOfNotNull(stringResource(R.string.nav_home), state.building?.name, state.floor?.label, roomId),
            onBack = onBack,
            actions = {
                IconButton(onClick = viewModel::toggleFavorite) {
                    if (state.isFavorite) {
                        Icon(
                                Icons.Filled.Favorite,
                                contentDescription = stringResource(R.string.favorite_remove),
                                tint = MaterialTheme.colorScheme.primary)
                    } else {
                        Icon(Icons.Filled.FavoriteBorder, contentDescription = stringResource(R.string.favorite_add))
                    }
                }
            }) { padding ->
        if (room == null) {
            EmptyMessage(stringResource(R.string.not_found), Modifier.padding(padding))
            return@ScreenScaffold
        }
        BoxWithConstraints(
                contentAlignment = Alignment.TopCenter,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)) {
            val isWide = maxWidth >= WIDE_LAYOUT_MIN_WIDTH
            Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .widthIn(max = MAX_CONTENT_WIDTH)
                        .verticalScroll(rememberScrollState())
                        .padding(SCREEN_PADDING)) {
                RoomHeader(room, state.building?.name, state.floor?.label)
                UpdateBar(state.snapshot, onRefresh = viewModel::refresh)
                AvailabilityCard(room, state)
                Actions(room, onItinerary, onReserve)
                if (isWide) {
                    Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Facts(room)
                            NoiseCard(room)
                            Features(room)
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Schedule(room, state)
                        }
                    }
                } else {
                    Facts(room)
                    NoiseCard(room)
                    Features(room)
                    Schedule(room, state)
                }
            }
        }
    }
}

@Composable
private fun RoomHeader(room: RoomState, buildingName: String?, floorLabel: String?) {
    Column {
        Text(room.room.id, style = MaterialTheme.typography.headlineMedium)
        Text(
                text = listOfNotNull(room.room.kindLabel, buildingName, floorLabel).joinToString(" · "),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun AvailabilityCard(room: RoomState, state: RoomUiState) {
    val colors = if (room.isAvailable) AppTheme.statusColors.calm else AppTheme.statusColors.unavailable
    Card(
            colors = CardDefaults.cardColors(containerColor = colors.container, contentColor = colors.onContainer),
            modifier = Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {}) {
        Column(Modifier.padding(SCREEN_PADDING), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                        if (room.isAvailable) Icons.Filled.CheckCircle else Icons.Filled.Lock,
                        contentDescription = null,
                        tint = colors.accent)
                Text(longStatus(room), style = MaterialTheme.typography.titleLarge)
            }
            val freeUntil = freeUntilText(room, state.snapshot.now)
            Text(
                    text = freeUntil ?: stringResource(R.string.not_free_now),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold)
            if (state.isShortStay) {
                val warning = AppTheme.statusColors.moderate
                StatusPill(
                        text = stringResource(R.string.short_stay_warning, state.snapshot.campus.rules.shortStayWarningMinutes),
                        container = warning.container,
                        content = warning.onContainer,
                        icon = Icons.Filled.Warning)
            }
            room.blockingAlert?.let { alert ->
                Text(alert.message, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Actions(room: RoomState, onItinerary: () -> Unit, onReserve: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // the buttons share a line when both labels fit; otherwise each takes a full-width line of its own,
        // instead of squeezing its label onto two lines (narrow screen or large font)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                    onClick = onItinerary,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = MIN_TOUCH_TARGET)) {
                Icon(Icons.Filled.Place, contentDescription = null, modifier = Modifier.size(18.dp))
                Text(stringResource(R.string.action_itinerary), Modifier.padding(start = 8.dp))
            }
            if (room.room.reservable) {
                Button(
                        onClick = onReserve,
                        enabled = room.isAvailable,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = MIN_TOUCH_TARGET)) {
                    Icon(Icons.Filled.DateRange, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(stringResource(R.string.action_reserve), Modifier.padding(start = 8.dp))
                }
            }
        }
        if (!room.room.reservable) {
            Text(
                    text = stringResource(R.string.first_come),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else if (!room.isAvailable) {
            Text(
                    text = stringResource(R.string.reserve_unavailable),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Facts(room: RoomState) {
    val tileModifier = Modifier.widthIn(min = 150.dp)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FactTile(
                stringResource(R.string.capacity_label),
                stringResource(R.string.capacity_value, room.room.capacityMin, room.room.capacityMax),
                tileModifier)
        FactTile(stringResource(R.string.present_label), room.occupants.toString(), tileModifier)
        FactTile(stringResource(R.string.free_seats_label), room.freeSeats.toString(), tileModifier)
        FactTile(
                stringResource(R.string.outlets_label),
                stringResource(R.string.outlets_value, room.room.outletsFree, room.room.outlets),
                tileModifier)
    }
}

@Composable
private fun NoiseCard(room: RoomState) {
    val level = room.noiseLevel
    val colors = when (level) {
        NoiseLevel.SILENT, NoiseLevel.QUIET -> AppTheme.statusColors.calm
        NoiseLevel.LIVELY -> AppTheme.statusColors.moderate
        NoiseLevel.LOUD -> AppTheme.statusColors.full
    }
    val label = noiseLabel(level)
    Card(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
        Column(Modifier.padding(SCREEN_PADDING), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.noise_label), style = MaterialTheme.typography.labelLarge)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NoiseMeter(level)
                StatusPill(
                        text = stringResource(R.string.noise_value, label, roundedDb(room.noiseDb)),
                        container = colors.container,
                        content = colors.onContainer)
            }
            // report §5.5: say what "calme" means, so nobody takes it for an official silent zone
            Text(
                    text = stringResource(R.string.noise_explanation, label),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun NoiseMeter(level: NoiseLevel) {
    // one bar per level: the number of filled bars says the level without color
    val active = when (level) {
        NoiseLevel.SILENT, NoiseLevel.QUIET -> AppTheme.statusColors.calm.accent
        NoiseLevel.LIVELY -> AppTheme.statusColors.moderate.accent
        NoiseLevel.LOUD -> AppTheme.statusColors.full.accent
    }
    val inactive = MaterialTheme.colorScheme.outlineVariant
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.Bottom) {
        for (index in NoiseLevel.entries.indices) {
            Box(
                    Modifier
                        .width(NOISE_BAR_WIDTH)
                        .height(NOISE_BAR_BASE_HEIGHT + NOISE_BAR_STEP * index)
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (index <= level.ordinal) active else inactive))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Features(room: RoomState) {
    Column {
        SectionTitle(stringResource(R.string.features_title))
        if (room.room.features.isEmpty()) {
            Text(stringResource(R.string.features_none), style = MaterialTheme.typography.bodyMedium)
            return@Column
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (feature in room.room.features) {
                StatusPill(
                        text = feature,
                        container = MaterialTheme.colorScheme.secondaryContainer,
                        content = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(vertical = 4.dp))
            }
        }
    }
}

@Composable
private fun Schedule(room: RoomState, state: RoomUiState) {
    val today = state.snapshot.now.dayOfWeek.value
    val now = state.snapshot.now.toLocalTime()
    val dayNames = stringArrayResource(R.array.weekdays)

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        SectionTitle(stringResource(R.string.schedule_today))
        val todayClasses = Availability.classesToday(room.room, state.snapshot.now)
        if (todayClasses.isEmpty()) {
            Text(stringResource(R.string.schedule_empty_day), style = MaterialTheme.typography.bodyMedium)
        }
        for (entry in todayClasses) {
            ScheduleRow(entry, isInProgress = entry.isInProgressAt(now))
        }

        SectionTitle(stringResource(R.string.schedule_week))
        for (day in WEEKDAYS) {
            val entries = state.week[day].orEmpty()
            Text(
                    text = dayNames[day - 1],
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (day == today) FontWeight.Bold else FontWeight.Normal,
                    color = if (day == today) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = 6.dp))
            if (entries.isEmpty()) {
                Text(
                        stringResource(R.string.schedule_empty_day),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            for (entry in entries) {
                ScheduleRow(entry, isInProgress = day == today && entry.isInProgressAt(now))
            }
            HorizontalDivider(Modifier.padding(top = 4.dp))
        }
    }
}

@Composable
private fun ScheduleRow(entry: ScheduleEntry, isInProgress: Boolean) {
    Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp)
                .semantics(mergeDescendants = true) {}) {
        Text(
                text = stringResource(R.string.schedule_time_range, TimeText.clock(entry.start), TimeText.clock(entry.end)),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.width(130.dp))
        Text(
                text = stringResource(R.string.schedule_details, entry.course, entry.type, entry.enrolled),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f))
        if (isInProgress) {
            val colors = AppTheme.statusColors.full
            StatusPill(stringResource(R.string.schedule_in_progress), colors.container, colors.onContainer)
        }
    }
}
