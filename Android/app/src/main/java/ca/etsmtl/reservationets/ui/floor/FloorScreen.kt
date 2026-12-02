package ca.etsmtl.reservationets.ui.floor

import ca.etsmtl.reservationets.R
import ca.etsmtl.reservationets.data.AppContainer
import ca.etsmtl.reservationets.ui.common.AlertCard
import ca.etsmtl.reservationets.ui.common.CrowdingBadge
import ca.etsmtl.reservationets.ui.common.EmptyMessage
import ca.etsmtl.reservationets.ui.common.FloorPlan
import ca.etsmtl.reservationets.ui.common.FloorPlanLegend
import ca.etsmtl.reservationets.ui.common.MAX_CONTENT_WIDTH
import ca.etsmtl.reservationets.ui.common.RoomRow
import ca.etsmtl.reservationets.ui.common.SCREEN_PADDING
import ca.etsmtl.reservationets.ui.common.ScreenScaffold
import ca.etsmtl.reservationets.ui.common.SectionTitle
import ca.etsmtl.reservationets.ui.common.SeatMeter
import ca.etsmtl.reservationets.ui.common.UpdateBar
import ca.etsmtl.reservationets.ui.common.WIDE_LAYOUT_MIN_WIDTH
import ca.etsmtl.reservationets.ui.theme.ReservationEtsTheme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

/**
 * Shows a floor: its plan (rooms colored by state, tappable) and the list of its rooms. On wide screens
 * the plan and the list sit side by side.
 * @param container The repositories.
 * @param buildingId The building.
 * @param floorNumber The floor.
 * @param onBack Goes back.
 * @param onOpenRoom Opens a room.
 */
@Composable
fun FloorScreen(
        container: AppContainer,
        buildingId: String,
        floorNumber: Int,
        onBack: () -> Unit,
        onOpenRoom: (String) -> Unit) {
    // Factory Method pattern: the lambda is the ViewModelProvider.Factory; it runs only when this screen
    // has no ViewModel yet, so the state survives a rotation. MVVM: this composable is the View.
    val viewModel: FloorViewModel = viewModel { FloorViewModel(container, buildingId, floorNumber) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val building = state.building
    val floor = state.floor
    val summary = state.summary

    ScreenScaffold(
            title = floor?.label ?: "",
            breadcrumb = listOfNotNull(stringResource(R.string.nav_home), building?.name, floor?.label),
            onBack = onBack) { padding ->
        if (building == null || floor == null || summary == null) {
            EmptyMessage(stringResource(R.string.not_found), Modifier.padding(padding))
            return@ScreenScaffold
        }

        val planSection: @Composable () -> Unit = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionTitle(stringResource(R.string.plan_title))
                FloorPlan(floor, state.rooms, state.snapshot.campus.rules, onRoomClick = onOpenRoom)
                FloorPlanLegend()
                Text(
                        text = stringResource(R.string.plan_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = ReservationEtsTheme.extended.inkSoft)
            }
        }
        val listSection: @Composable () -> Unit = {
            Column {
                SectionTitle(stringResource(R.string.rooms_title))
                for (room in state.rooms) {
                    RoomRow(
                            state = room,
                            snapshot = state.snapshot,
                            onClick = { onOpenRoom(room.room.id) },
                            isMatch = room.room.id in state.matchingIds)
                }
            }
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
                CrowdingBadge(summary.crowding)
                SeatMeter(summary.crowding.ratio, summary.crowding.level, pipHeight = 14.dp)
                UpdateBar(state.snapshot, onRefresh = viewModel::refresh)
                for (alert in summary.activeAlerts) {
                    AlertCard(alert, state.snapshot, onClick = null)
                }
                if (isWide) {
                    Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                        Column(Modifier.weight(1.4f)) { planSection() }
                        Column(Modifier.weight(1f)) { listSection() }
                    }
                } else {
                    planSection()
                    listSection()
                }
            }
        }
    }
}
