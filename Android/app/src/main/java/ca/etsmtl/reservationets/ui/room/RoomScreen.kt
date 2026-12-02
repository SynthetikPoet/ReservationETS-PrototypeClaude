package ca.etsmtl.reservationets.ui.room

import ca.etsmtl.reservationets.R
import ca.etsmtl.reservationets.data.AppContainer
import ca.etsmtl.reservationets.domain.Availability
import ca.etsmtl.reservationets.domain.NoiseLevel
import ca.etsmtl.reservationets.domain.RoomState
import ca.etsmtl.reservationets.domain.model.ScheduleEntry
import ca.etsmtl.reservationets.domain.time.TimeText
import ca.etsmtl.reservationets.ui.common.EmptyMessage
import ca.etsmtl.reservationets.ui.common.BigNumber
import ca.etsmtl.reservationets.ui.common.InkPanel
import ca.etsmtl.reservationets.ui.common.RuleLine
import ca.etsmtl.reservationets.ui.common.SeatMeter
import ca.etsmtl.reservationets.ui.common.HATCH_ALPHA
import ca.etsmtl.reservationets.ui.common.crowdingFill
import ca.etsmtl.reservationets.ui.common.hatched
import ca.etsmtl.reservationets.ui.common.roomCrowding
import ca.etsmtl.reservationets.ui.theme.OutlineWidth
import ca.etsmtl.reservationets.ui.theme.ReservationEtsTheme
import ca.etsmtl.reservationets.ui.theme.TileShape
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

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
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

private val NOISE_BAR_WIDTH = 8.dp
private val NOISE_BAR_BASE_HEIGHT = 10.dp
private val NOISE_BAR_STEP = 7.dp

/** Height of the strip on top of the availability panel: solid when free, hatched when not. */
private val STATUS_STRIP_HEIGHT = 12.dp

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
                                tint = ReservationEtsTheme.extended.ink)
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
                AvailabilityPanel(room, state)
                Actions(room, onItinerary, onReserve)
                if (isWide) {
                    Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Facts(room, state)
                            NoisePanel(room)
                            Features(room)
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Schedule(room, state)
                        }
                    }
                } else {
                    Facts(room, state)
                    NoisePanel(room)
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
        Text(room.room.id, style = MaterialTheme.typography.headlineLarge)
        Text(room.room.kindLabel, style = MaterialTheme.typography.titleMedium)
        Text(
                text = listOfNotNull(buildingName, floorLabel).joinToString(", "),
                style = MaterialTheme.typography.bodyLarge,
                color = ReservationEtsTheme.extended.inkSoft)
    }
}

@Composable
private fun AvailabilityPanel(room: RoomState, state: RoomUiState) {
    val tokens = ReservationEtsTheme.extended
    val rules = state.snapshot.campus.rules
    val stripColor = if (room.isAvailable) crowdingFill(roomCrowding(room, rules)) else tokens.ink.copy(alpha = HATCH_ALPHA)
    Column(
            Modifier
                .fillMaxWidth()
                .clip(TileShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(OutlineWidth, tokens.ink, TileShape)
                .semantics(mergeDescendants = true) {}) {
        Box(
                Modifier
                    .fillMaxWidth()
                    .height(STATUS_STRIP_HEIGHT)
                    .then(if (room.isAvailable) Modifier.background(stripColor) else Modifier.hatched(stripColor, 5.dp)))
        HorizontalDivider(thickness = OutlineWidth, color = tokens.ink)
        Column(Modifier.padding(SCREEN_PADDING), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(longStatus(room), style = MaterialTheme.typography.titleMedium)
            room.freeUntil?.takeIf { room.isAvailable }?.let { freeUntil ->
                Text(TimeText.clock(freeUntil), style = MaterialTheme.typography.displayLarge)
            }
            Text(
                    text = freeUntilText(room, state.snapshot.now) ?: stringResource(R.string.not_free_now),
                    style = MaterialTheme.typography.bodyLarge,
                    color = tokens.inkSoft)
            if (state.isShortStay) {
                StatusPill(
                        text = stringResource(R.string.short_stay_warning, rules.shortStayWarningMinutes),
                        container = tokens.busy,
                        content = tokens.onBusy,
                        icon = Icons.Filled.Warning,
                        modifier = Modifier.padding(top = 6.dp))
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
                    border = BorderStroke(OutlineWidth, ReservationEtsTheme.extended.ink),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = MIN_TOUCH_TARGET)) {
                Text(stringResource(R.string.action_itinerary))
            }
            if (room.room.reservable) {
                Button(
                        onClick = onReserve,
                        enabled = room.isAvailable,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = MIN_TOUCH_TARGET)) {
                    Text(stringResource(R.string.action_reserve))
                }
            }
        }
        if (!room.room.reservable) {
            Text(
                    text = stringResource(R.string.first_come),
                    style = MaterialTheme.typography.bodyMedium,
                    color = ReservationEtsTheme.extended.inkSoft)
        } else if (!room.isAvailable) {
            Text(
                    text = stringResource(R.string.reserve_unavailable),
                    style = MaterialTheme.typography.bodyMedium,
                    color = ReservationEtsTheme.extended.inkSoft)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Facts(room: RoomState, state: RoomUiState) {
    val tileModifier = Modifier.widthIn(min = 140.dp)
    val ratio = if (room.room.capacityMax == 0) 0.0 else room.occupants.toDouble() / room.room.capacityMax
    InkPanel {
        FlowRow(
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
            BigNumber(
                    stringResource(R.string.capacity_value, room.room.capacityMin, room.room.capacityMax),
                    stringResource(R.string.capacity_label),
                    tileModifier)
            BigNumber(room.occupants.toString(), stringResource(R.string.present_label), tileModifier)
            BigNumber(room.freeSeats.toString(), stringResource(R.string.free_seats_label), tileModifier)
            BigNumber(
                    stringResource(R.string.outlets_value, room.room.outletsFree, room.room.outlets),
                    stringResource(R.string.outlets_label),
                    tileModifier)
        }
        // the same seat meter as the home tiles and the floors: people present against the capacity
        SeatMeter(ratio, roomCrowding(room, state.snapshot.campus.rules), pipHeight = 12.dp, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun NoisePanel(room: RoomState) {
    val tokens = ReservationEtsTheme.extended
    val level = room.noiseLevel
    val label = noiseLabel(level)
    InkPanel(Modifier.semantics(mergeDescendants = true) {}) {
        Text(stringResource(R.string.noise_label), style = MaterialTheme.typography.bodyMedium, color = tokens.inkSoft)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            NoiseMeter(level)
            Text(
                    text = stringResource(R.string.noise_value, label, roundedDb(room.noiseDb)),
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.weight(1f))
        }
        // report §5.5: say what "calme" means, so nobody takes it for an official silent zone
        Text(
                text = stringResource(R.string.noise_explanation, label),
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.inkSoft)
    }
}

@Composable
private fun NoiseMeter(level: NoiseLevel) {
    // one bar per level: the number of filled bars says the level without color
    val tokens = ReservationEtsTheme.extended
    val active = when (level) {
        NoiseLevel.SILENT, NoiseLevel.QUIET -> tokens.calm
        NoiseLevel.LIVELY -> tokens.busy
        NoiseLevel.LOUD -> tokens.full
    }
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.Bottom) {
        for (index in NoiseLevel.entries.indices) {
            val isOn = index <= level.ordinal
            Box(
                    Modifier
                        .width(NOISE_BAR_WIDTH)
                        .height(NOISE_BAR_BASE_HEIGHT + NOISE_BAR_STEP * index)
                        .clip(TileShape)
                        .background(if (isOn) active else tokens.rule)
                        .border(1.dp, tokens.ink.copy(alpha = if (isOn) 1f else 0.35f), TileShape))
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
                        container = MaterialTheme.colorScheme.surface,
                        content = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .padding(vertical = 4.dp)
                            .border(1.dp, ReservationEtsTheme.extended.rule, CircleShape))
            }
        }
    }
}

@Composable
private fun Schedule(room: RoomState, state: RoomUiState) {
    val tokens = ReservationEtsTheme.extended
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
                    color = if (day == today) tokens.route else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = 6.dp))
            if (entries.isEmpty()) {
                Text(
                        stringResource(R.string.schedule_empty_day),
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.inkSoft)
            }
            for (entry in entries) {
                ScheduleRow(entry, isInProgress = day == today && entry.isInProgressAt(now))
            }
            RuleLine(Modifier.padding(top = 4.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScheduleRow(entry: ScheduleEntry, isInProgress: Boolean) {
    val tokens = ReservationEtsTheme.extended
    Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp)
                .semantics(mergeDescendants = true) {}) {
        // a hatched bar marks the class in progress, the same symbol as on the plan
        Box(
                Modifier
                    .width(8.dp)
                    .fillMaxHeight()
                    .heightIn(min = 40.dp)
                    .then(if (isInProgress) Modifier.hatched(tokens.ink, 5.dp) else Modifier.background(tokens.rule))
                    .border(1.dp, tokens.ink.copy(alpha = if (isInProgress) 1f else 0f)))
        Column(Modifier.weight(1f)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                        text = stringResource(R.string.schedule_time_range, TimeText.clock(entry.start), TimeText.clock(entry.end)),
                        style = MaterialTheme.typography.titleSmall)
                if (isInProgress) {
                    Text(
                            text = stringResource(R.string.schedule_in_progress),
                            style = MaterialTheme.typography.labelLarge,
                            color = tokens.full)
                }
            }
            Text(
                    text = stringResource(R.string.schedule_details, entry.course, entry.type, entry.enrolled),
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.inkSoft)
        }
    }
}
