package ca.etsmtl.reservationets.ui.building

import ca.etsmtl.reservationets.R
import ca.etsmtl.reservationets.data.AppContainer
import ca.etsmtl.reservationets.domain.AreaSummary
import ca.etsmtl.reservationets.domain.model.Building
import ca.etsmtl.reservationets.domain.model.Floor
import ca.etsmtl.reservationets.domain.time.TimeText
import ca.etsmtl.reservationets.ui.common.AlertCard
import ca.etsmtl.reservationets.ui.common.AlertPill
import ca.etsmtl.reservationets.ui.common.CrowdingBar
import ca.etsmtl.reservationets.ui.common.CrowdingIndicator
import ca.etsmtl.reservationets.ui.common.EmptyMessage
import ca.etsmtl.reservationets.ui.common.MAX_CONTENT_WIDTH
import ca.etsmtl.reservationets.ui.common.SCREEN_PADDING
import ca.etsmtl.reservationets.ui.common.ScreenScaffold
import ca.etsmtl.reservationets.ui.common.SectionTitle
import ca.etsmtl.reservationets.ui.common.UpdateBar
import ca.etsmtl.reservationets.ui.common.noiseLabel

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

/** Smallest width of a floor card. */
private val FLOOR_CARD_MIN_WIDTH = 300.dp

/**
 * Shows a building: its crowding, hours, entrance, alerts and one card per floor.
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
            LazyVerticalGrid(
                    columns = GridCells.Adaptive(FLOOR_CARD_MIN_WIDTH),
                    contentPadding = PaddingValues(SCREEN_PADDING),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.widthIn(max = MAX_CONTENT_WIDTH)) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    BuildingHeader(building, summary, state.hasFilters)
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    UpdateBar(state.snapshot, onRefresh = viewModel::refresh)
                }
                for (alert in summary.activeAlerts) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        val floor = alert.floor
                        AlertCard(
                                alert = alert,
                                snapshot = state.snapshot,
                                onClick = if (floor != null) ({ onOpenFloor(building.id, floor) }) else null)
                    }
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    SectionTitle(stringResource(R.string.floors_title))
                }
                items(state.floors, key = { it.first.floor }) { (floor, floorSummary) ->
                    FloorCard(floor, floorSummary, state.hasFilters) { onOpenFloor(building.id, floor.floor) }
                }
            }
        }
    }
}

@Composable
private fun BuildingHeader(building: Building, summary: AreaSummary, hasFilters: Boolean) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(SCREEN_PADDING), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CrowdingIndicator(summary.crowding)
            CrowdingBar(summary.crowding)
            Text(roomCountText(summary, hasFilters), style = MaterialTheme.typography.bodyLarge)
            Text(
                    text = stringResource(R.string.open_hours, TimeText.clock(building.open), TimeText.clock(building.close)),
                    style = MaterialTheme.typography.bodyMedium)
            Text(
                    text = stringResource(R.string.entrance_label, building.entrance),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun FloorCard(floor: Floor, summary: AreaSummary, hasFilters: Boolean, onClick: () -> Unit) {
    ElevatedCard(
            onClick = onClick,
            modifier = Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {}) {
        Column(Modifier.padding(SCREEN_PADDING), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(floor.label, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                AlertPill(summary.activeAlerts)
            }
            CrowdingIndicator(summary.crowding)
            CrowdingBar(summary.crowding)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(roomCountText(summary, hasFilters), style = MaterialTheme.typography.bodyLarge)
                    val quietest = summary.quietestMatchingRoom
                    Text(
                            text = if (quietest == null) {
                                stringResource(R.string.floor_no_free)
                            } else {
                                stringResource(R.string.floor_quietest, quietest.room.id, noiseLabel(quietest.noiseLevel))
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
            }
        }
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
