package ca.etsmtl.reservationets.ui.building

import ca.etsmtl.reservationets.R
import ca.etsmtl.reservationets.data.AppContainer
import ca.etsmtl.reservationets.domain.AreaSummary
import ca.etsmtl.reservationets.domain.model.Building
import ca.etsmtl.reservationets.domain.model.Floor
import ca.etsmtl.reservationets.domain.time.TimeText
import ca.etsmtl.reservationets.ui.common.AlertCard
import ca.etsmtl.reservationets.ui.common.AlertPill
import ca.etsmtl.reservationets.ui.common.EmptyMessage
import ca.etsmtl.reservationets.ui.common.CrowdingBadge
import ca.etsmtl.reservationets.ui.common.InkPanel
import ca.etsmtl.reservationets.ui.common.MIN_TOUCH_TARGET
import ca.etsmtl.reservationets.ui.common.SeatMeter
import ca.etsmtl.reservationets.ui.theme.OutlineWidth
import ca.etsmtl.reservationets.ui.theme.ReservationEtsTheme
import ca.etsmtl.reservationets.ui.theme.TileShape
import ca.etsmtl.reservationets.ui.common.SCREEN_PADDING
import ca.etsmtl.reservationets.ui.common.ScreenScaffold
import ca.etsmtl.reservationets.ui.common.SectionTitle
import ca.etsmtl.reservationets.ui.common.UpdateBar
import ca.etsmtl.reservationets.ui.common.noiseLabel

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

/** The building screen is a single readable column, even on a tablet. */
private val BUILDING_MAX_WIDTH = 720.dp

/**
 * Shows a building: its crowding, hours, entrance, alerts and one row per floor.
 * @param container The repositories.
 * @param buildingId The building.
 * @param onBack Goes back.
 * @param onOpenFloor Opens a floor (building id, floor number).
 */
@Composable
fun BuildingScreen(
        container: AppContainer,
        buildingId: String,
        onBack: () -> Unit,
        onOpenFloor: (String, Int) -> Unit) {
    // Factory Method pattern: the lambda is the ViewModelProvider.Factory; it runs only when this screen
    // has no ViewModel yet, so the state survives a rotation. MVVM: this composable is the View.
    val viewModel: BuildingViewModel = viewModel { BuildingViewModel(container, buildingId) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val building = state.building
    val home = stringResource(R.string.nav_home)

    ScreenScaffold(
            title = building?.name ?: buildingId,
            breadcrumb = listOf(home, building?.name ?: buildingId),
            onBack = onBack) { padding ->
        val summary = state.summary
        if (building == null || summary == null) {
            EmptyMessage(stringResource(R.string.not_found), Modifier.padding(padding))
            return@ScreenScaffold
        }
        Box(
                contentAlignment = Alignment.TopCenter,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)) {
            LazyColumn(
                    contentPadding = PaddingValues(SCREEN_PADDING),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.widthIn(max = BUILDING_MAX_WIDTH)) {
                item { BuildingHeader(building, summary, state.hasFilters) }
                item { UpdateBar(state.snapshot, onRefresh = viewModel::refresh) }
                items(summary.activeAlerts) { alert ->
                    val floor = alert.floor
                    AlertCard(
                            alert = alert,
                            snapshot = state.snapshot,
                            onClick = if (floor != null) ({ onOpenFloor(building.id, floor) }) else null)
                }
                item { SectionTitle(stringResource(R.string.floors_title)) }
                // the floors are stacked like a section drawing of the building: one outline, one row per floor
                item {
                    Column(
                            Modifier
                                .fillMaxWidth()
                                .clip(TileShape)
                                .background(MaterialTheme.colorScheme.surface)
                                .border(OutlineWidth, ReservationEtsTheme.extended.ink, TileShape)) {
                        state.floors.forEachIndexed { index, (floor, floorSummary) ->
                            if (index > 0) {
                                HorizontalDivider(thickness = OutlineWidth, color = ReservationEtsTheme.extended.ink)
                            }
                            FloorRow(floor, floorSummary, state.hasFilters) { onOpenFloor(building.id, floor.floor) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BuildingHeader(building: Building, summary: AreaSummary, hasFilters: Boolean) {
    val tokens = ReservationEtsTheme.extended
    InkPanel {
        CrowdingBadge(summary.crowding)
        SeatMeter(summary.crowding.ratio, summary.crowding.level, pipHeight = 18.dp)
        Text(
                text = roomCountText(summary, hasFilters),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 4.dp))
        Text(
                text = stringResource(R.string.open_hours, TimeText.clock(building.open), TimeText.clock(building.close)),
                style = MaterialTheme.typography.bodyMedium)
        Text(
                text = stringResource(R.string.entrance_label, building.entrance),
                style = MaterialTheme.typography.bodyMedium,
                color = tokens.inkSoft)
    }
}

@Composable
private fun FloorRow(floor: Floor, summary: AreaSummary, hasFilters: Boolean, onClick: () -> Unit) {
    Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = MIN_TOUCH_TARGET)
                .clickable(onClick = onClick)
                .padding(SCREEN_PADDING)
                .semantics(mergeDescendants = true) {}) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(floor.label, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
                AlertPill(summary.activeAlerts)
            }
            SeatMeter(summary.crowding.ratio, summary.crowding.level, pipHeight = 12.dp)
            CrowdingBadge(summary.crowding)
            Text(roomCountText(summary, hasFilters), style = MaterialTheme.typography.bodyLarge)
            val quietest = summary.quietestMatchingRoom
            Text(
                    text = if (quietest == null) {
                        stringResource(R.string.floor_no_free)
                    } else {
                        stringResource(R.string.floor_quietest, quietest.room.id, noiseLabel(quietest.noiseLevel))
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = ReservationEtsTheme.extended.inkSoft)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
    }
}

@Composable
private fun roomCountText(summary: AreaSummary, hasFilters: Boolean): String {
    val count = if (hasFilters) {
        pluralStringResource(R.plurals.matching_rooms, summary.matchingCount, summary.matchingCount)
    } else {
        pluralStringResource(R.plurals.free_rooms, summary.matchingCount, summary.matchingCount)
    }
    return "$count ${stringResource(R.string.rooms_out_of, summary.roomCount)}"
}
