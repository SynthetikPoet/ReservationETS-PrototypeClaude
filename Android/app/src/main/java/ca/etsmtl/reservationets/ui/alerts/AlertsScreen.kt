package ca.etsmtl.reservationets.ui.alerts

import ca.etsmtl.reservationets.R
import ca.etsmtl.reservationets.data.AppContainer
import ca.etsmtl.reservationets.domain.CampusSnapshot
import ca.etsmtl.reservationets.domain.model.Alert
import ca.etsmtl.reservationets.ui.common.AlertCard
import ca.etsmtl.reservationets.ui.common.EmptyMessage
import ca.etsmtl.reservationets.ui.common.SCREEN_PADDING
import ca.etsmtl.reservationets.ui.common.ScreenScaffold
import ca.etsmtl.reservationets.ui.common.SectionTitle
import ca.etsmtl.reservationets.ui.common.UpdateBar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.StateFlow

/** The list stays one readable column on tablets. */
private val LIST_MAX_WIDTH = 720.dp

/**
 * Responsibility: give the alert screen the live snapshot (its alerts are already sorted by severity).
 *
 * Patterns: ViewModel of the MVVM pattern (the screen is the View, the repositories are the Model), and
 * observer of the Observer pattern: it collects the repositories' flows and publishes its own StateFlow.
 * @param container The repositories.
 */
class AlertsViewModel(private val container: AppContainer) : ViewModel() {
    /** The live campus. */
    val snapshot: StateFlow<CampusSnapshot> = container.campusRepository.snapshot

    /**
     * Forces a live update.
     */
    fun refresh() {
        container.campusRepository.refresh()
    }
}

/**
 * Shows the alerts in progress and those coming later today, the most serious first. Tapping an alert opens
 * the building or floor it affects.
 * @param container The repositories.
 * @param onOpenPlace Opens a building (floor null) or a floor.
 */
@Composable
fun AlertsScreen(container: AppContainer, onOpenPlace: (String, Int?) -> Unit) {
    // Factory Method pattern: the lambda is the ViewModelProvider.Factory; it runs only when this screen
    // has no ViewModel yet, so the state survives a rotation. MVVM: this composable is the View.
    val viewModel: AlertsViewModel = viewModel { AlertsViewModel(container) }
    val snapshot by viewModel.snapshot.collectAsStateWithLifecycle()

    ScreenScaffold(title = stringResource(R.string.nav_alerts), breadcrumb = emptyList(), onBack = null) { padding ->
        Box(
                contentAlignment = Alignment.TopCenter,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)) {
            LazyColumn(
                    contentPadding = PaddingValues(SCREEN_PADDING),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.widthIn(max = LIST_MAX_WIDTH)) {
                item { UpdateBar(snapshot, onRefresh = viewModel::refresh) }
                alertSection(
                        title = { stringResource(R.string.alerts_active) },
                        empty = { stringResource(R.string.alerts_none) },
                        alerts = snapshot.activeAlerts,
                        snapshot = snapshot,
                        onOpenPlace = onOpenPlace)
                alertSection(
                        title = { stringResource(R.string.alerts_upcoming) },
                        empty = { stringResource(R.string.alerts_none_upcoming) },
                        alerts = snapshot.upcomingAlerts,
                        snapshot = snapshot,
                        onOpenPlace = onOpenPlace)
            }
        }
    }
}

private fun LazyListScope.alertSection(
        title: @Composable () -> String,
        empty: @Composable () -> String,
        alerts: List<Alert>,
        snapshot: CampusSnapshot,
        onOpenPlace: (String, Int?) -> Unit) {
    item { SectionTitle(title()) }
    if (alerts.isEmpty()) {
        item { EmptyMessage(empty()) }
        return
    }
    items(alerts, key = { it.id }) { alert ->
        AlertCard(alert, snapshot, onClick = { onOpenPlace(alert.buildingId, alert.floor) })
    }
}
