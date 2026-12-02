package ca.etsmtl.reservationets.ui.itinerary

import ca.etsmtl.reservationets.R
import ca.etsmtl.reservationets.data.AppContainer
import ca.etsmtl.reservationets.domain.CorridorPart
import ca.etsmtl.reservationets.domain.ItineraryStep
import ca.etsmtl.reservationets.domain.RoomSide
import ca.etsmtl.reservationets.ui.common.EmptyMessage
import ca.etsmtl.reservationets.ui.common.FloorPlan
import ca.etsmtl.reservationets.ui.common.FloorPlanLegend
import ca.etsmtl.reservationets.ui.common.MAX_CONTENT_WIDTH
import ca.etsmtl.reservationets.ui.common.SCREEN_PADDING
import ca.etsmtl.reservationets.ui.common.ScreenScaffold
import ca.etsmtl.reservationets.ui.common.SectionTitle
import ca.etsmtl.reservationets.ui.common.WIDE_LAYOUT_MIN_WIDTH
import ca.etsmtl.reservationets.ui.common.severityIcon
import ca.etsmtl.reservationets.ui.theme.ReservationEtsTheme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

/** Diameter of a stop on the transit line. */
private val STOP_SIZE = 32.dp

/** Width of the column that holds the line and its stops. */
private val STOP_COLUMN_WIDTH = 36.dp

/** Thickness of the route line and of the stops' outline. */
private val LINE_WIDTH = 4.dp

/**
 * Shows the way from the building entrance to a room: the steps as a transit line, then the floor plan with the route.
 * @param container The repositories.
 * @param roomId The destination.
 * @param onBack Goes back.
 */
@Composable
fun ItineraryScreen(container: AppContainer, roomId: String, onBack: () -> Unit) {
    // Factory Method pattern: the lambda is the ViewModelProvider.Factory; it runs only when this screen
    // has no ViewModel yet, so the state survives a rotation. MVVM: this composable is the View.
    val viewModel: ItineraryViewModel = viewModel { ItineraryViewModel(container, roomId) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val itinerary = state.itinerary
    val floor = state.floor

    ScreenScaffold(
            title = stringResource(R.string.itinerary_title, roomId),
            breadcrumb = listOfNotNull(
                    stringResource(R.string.nav_home),
                    state.building?.name,
                    floor?.label,
                    roomId,
                    stringResource(R.string.action_itinerary)),
            onBack = onBack) { padding ->
        if (itinerary == null || floor == null) {
            EmptyMessage(stringResource(R.string.not_found), Modifier.padding(padding))
            return@ScreenScaffold
        }
        val side = stringResource(if (itinerary.side == RoomSide.LEFT) R.string.side_left else R.string.side_right)
        val planDescription = stringResource(R.string.itinerary_plan_description, floor.label, roomId, side)

        val steps: @Composable () -> Unit = {
            Column {
                itinerary.steps.forEachIndexed { index, step -> StepRow(index + 1, itinerary.steps.size, step) }
            }
        }
        val plan: @Composable () -> Unit = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionTitle(stringResource(R.string.itinerary_plan_title))
                FloorPlan(
                        floor = floor,
                        states = state.floorRooms,
                        rules = state.snapshot.campus.rules,
                        onRoomClick = null,
                        highlightedRoomId = roomId,
                        route = itinerary.route,
                        modifier = Modifier.semantics { contentDescription = planDescription })
                FloorPlanLegend(showRoute = true)
            }
        }

        BoxWithConstraints(
                contentAlignment = Alignment.TopCenter,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)) {
            val isWide = maxWidth >= WIDE_LAYOUT_MIN_WIDTH
            Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier
                        .widthIn(max = MAX_CONTENT_WIDTH)
                        .verticalScroll(rememberScrollState())
                        .padding(SCREEN_PADDING)) {
                if (isWide) {
                    Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                        Column(Modifier.weight(1f)) { steps() }
                        Column(Modifier.weight(1.4f)) { plan() }
                    }
                } else {
                    steps()
                    plan()
                }
            }
        }
    }
}

@Composable
private fun StepRow(number: Int, count: Int, step: ItineraryStep) {
    val tokens = ReservationEtsTheme.extended
    val stepLabel = stringResource(R.string.step_number, number)
    val text = stepText(step)
    val isFirst = number == 1
    val isLast = number == count
    val lineColor = tokens.route
    val paper = MaterialTheme.colorScheme.surface

    // transit line: one vertical route line through every stop; the last stop is the destination (filled)
    Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .clearAndSetSemantics { contentDescription = "$stepLabel. $text" }) {
        Box(
                contentAlignment = Alignment.TopCenter,
                modifier = Modifier
                    .width(STOP_COLUMN_WIDTH)
                    .fillMaxHeight()
                    .drawBehind {
                        val x = size.width / 2
                        val stopY = STOP_SIZE.toPx() / 2
                        val width = LINE_WIDTH.toPx()
                        if (!isFirst) drawLine(lineColor, Offset(x, 0f), Offset(x, stopY), strokeWidth = width)
                        if (!isLast) drawLine(lineColor, Offset(x, stopY), Offset(x, size.height), strokeWidth = width)
                    }) {
            Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(STOP_SIZE)
                        .clip(CircleShape)
                        .background(if (isLast) tokens.route else paper)
                        .border(LINE_WIDTH, tokens.route, CircleShape)) {
                if (step is ItineraryStep.Notice) {
                    Icon(
                            severityIcon(step.alert.severity),
                            contentDescription = null,
                            tint = if (isLast) paper else tokens.ink,
                            modifier = Modifier.size(18.dp))
                } else {
                    Text(
                            text = number.toString(),
                            color = if (isLast) paper else tokens.ink,
                            style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp))
                }
            }
        }
        Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier
                    .weight(1f)
                    .padding(top = 4.dp, bottom = if (isLast) 0.dp else 20.dp))
    }
}

@Composable
private fun stepText(step: ItineraryStep): String = when (step) {
    is ItineraryStep.Enter -> stringResource(R.string.step_enter, step.buildingName, step.entrance)
    is ItineraryStep.Notice -> stringResource(R.string.step_notice, step.alert.message)
    is ItineraryStep.TakeElevator -> stringResource(R.string.step_elevator, step.floorLabel)
    is ItineraryStep.StayOnFloor -> stringResource(R.string.step_stay, step.floorLabel)
    is ItineraryStep.FollowCorridor -> when (step.part) {
        CorridorPart.START -> stringResource(R.string.step_corridor_start)
        CorridorPart.MIDDLE -> stringResource(R.string.step_corridor_middle)
        CorridorPart.END -> stringResource(R.string.step_corridor_end)
    }
    is ItineraryStep.RoomOnSide -> when (step.side) {
        RoomSide.LEFT -> stringResource(R.string.step_side_left, step.roomId)
        RoomSide.RIGHT -> stringResource(R.string.step_side_right, step.roomId)
    }
}
