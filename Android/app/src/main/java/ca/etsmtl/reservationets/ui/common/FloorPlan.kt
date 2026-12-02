package ca.etsmtl.reservationets.ui.common

import ca.etsmtl.reservationets.R
import ca.etsmtl.reservationets.domain.CrowdingLevel
import ca.etsmtl.reservationets.domain.PlanPoint
import ca.etsmtl.reservationets.domain.RoomState
import ca.etsmtl.reservationets.domain.model.Floor
import ca.etsmtl.reservationets.domain.model.PlanRect
import ca.etsmtl.reservationets.domain.model.Rules
import ca.etsmtl.reservationets.ui.theme.AppTheme
import ca.etsmtl.reservationets.ui.theme.StatusColor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Plans in campus.json are drawn on a 0–100 square. */
private const val PLAN_SIZE = 100.0

/** Plans are drawn wider than tall: floors are long corridors. */
private const val PLAN_ASPECT_RATIO = 1.6f

/** Space between two hatching lines of an unavailable room. */
private val HATCH_SPACING = 10.dp

/**
 * Draws a floor's schematic plan: corridor, elevator and one tappable rectangle per room, colored by its
 * state. Unavailable rooms are also hatched, so the state does not rely on color alone.
 * @param floor The floor (corridor and elevator shapes).
 * @param states The states of the floor's rooms.
 * @param rules The thresholds (room color).
 * @param onRoomClick Called with a room id when a room is tapped, or null for a plan that is only looked at.
 * @param modifier The modifier.
 * @param highlightedRoomId Room drawn with a thick outline (the destination), or null.
 * @param route Route drawn on top of the plan, or an empty list.
 */
@Composable
fun FloorPlan(
        floor: Floor,
        states: List<RoomState>,
        rules: Rules,
        onRoomClick: ((String) -> Unit)?,
        modifier: Modifier = Modifier,
        highlightedRoomId: String? = null,
        route: List<PlanPoint> = emptyList()) {
    val corridorColor = MaterialTheme.colorScheme.surfaceVariant
    val elevatorColor = AppTheme.statusColors.elevator
    val routeColor = AppTheme.statusColors.route

    BoxWithConstraints(
            modifier
                .fillMaxWidth()
                .aspectRatio(PLAN_ASPECT_RATIO)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))) {
        val planWidth = maxWidth
        val planHeight = maxHeight

        Canvas(Modifier.matchParentSize()) {
            drawPlanRect(floor.corridor, corridorColor)
            drawPlanRect(floor.elevator, elevatorColor)
        }

        for (state in states) {
            val rect = state.room.plan
            PlanRoom(
                    state = state,
                    colors = planColors(state, rules),
                    isHighlighted = state.room.id == highlightedRoomId,
                    onClick = onRoomClick?.let { click -> { click(state.room.id) } },
                    modifier = Modifier
                        .offset(x = scale(rect.x, planWidth), y = scale(rect.y, planHeight))
                        .size(width = scale(rect.w, planWidth), height = scale(rect.h, planHeight)))
        }

        if (route.size >= 2) {
            Canvas(Modifier.matchParentSize()) {
                val path = Path()
                route.forEachIndexed { index, point ->
                    val offset = toOffset(point, size)
                    if (index == 0) path.moveTo(offset.x, offset.y) else path.lineTo(offset.x, offset.y)
                }
                drawPath(
                        path = path,
                        color = routeColor,
                        style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawCircle(routeColor, radius = 7.dp.toPx(), center = toOffset(route.first(), size))
                drawCircle(Color.White, radius = 3.dp.toPx(), center = toOffset(route.first(), size))
                drawCircle(routeColor, radius = 9.dp.toPx(), center = toOffset(route.last(), size))
            }
        }
    }
}

/**
 * Shows the legend of the floor plan (colors, hatching, elevator, optional route).
 * @param showRoute Whether to add the route entry.
 * @param modifier The modifier.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FloorPlanLegend(modifier: Modifier = Modifier, showRoute: Boolean = false) {
    val status = AppTheme.statusColors
    FlowRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = modifier) {
        LegendItem(status.calm.container, status.calm.accent, stringResource(R.string.legend_calm))
        LegendItem(status.moderate.container, status.moderate.accent, stringResource(R.string.legend_moderate))
        LegendItem(status.full.container, status.full.accent, stringResource(R.string.legend_full))
        LegendItem(
                status.unavailable.container,
                status.unavailable.accent,
                stringResource(R.string.legend_unavailable),
                isHatched = true)
        LegendItem(status.elevator, status.elevator, stringResource(R.string.legend_elevator))
        if (showRoute) {
            LegendItem(status.route, status.route, stringResource(R.string.legend_route))
        }
    }
}

@Composable
private fun LegendItem(fill: Color, border: Color, label: String, isHatched: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
                Modifier
                    .size(16.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(fill)
                    .then(if (isHatched) Modifier.hatched(border) else Modifier)
                    .border(2.dp, border, RoundedCornerShape(4.dp)))
        Text(label, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun PlanRoom(
        state: RoomState,
        colors: StatusColor,
        isHighlighted: Boolean,
        onClick: (() -> Unit)?,
        modifier: Modifier) {
    val description = stringResource(R.string.plan_room_description, state.room.id, roomSummary(state))
    val outline = if (isHighlighted) MaterialTheme.colorScheme.primary else colors.accent
    val outlineWidth = if (isHighlighted) 4.dp else 2.dp
    val clickModifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    val shape = RoundedCornerShape(8.dp)

    Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .padding(2.dp)
                .clip(shape)
                .background(colors.container)
                .then(if (state.isAvailable) Modifier else Modifier.hatched(colors.accent))
                .border(outlineWidth, outline, shape)
                .semantics {
                    contentDescription = description
                    if (onClick != null) {
                        role = Role.Button
                    }
                }
                .then(clickModifier)) {
        Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .padding(4.dp)
                    .clearAndSetSemantics {}) {
            Text(
                    text = state.room.number,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.onContainer,
                    maxLines = 1)
            Text(
                    text = if (state.isAvailable) stringResource(R.string.plan_seats, state.freeSeats) else shortStatus(state),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onContainer,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun planColors(state: RoomState, rules: Rules): StatusColor {
    if (!state.isAvailable)
        return AppTheme.statusColors.unavailable
    return when (roomCrowding(state, rules)) {
        CrowdingLevel.CALM -> AppTheme.statusColors.calm
        CrowdingLevel.MODERATE -> AppTheme.statusColors.moderate
        CrowdingLevel.FULL -> AppTheme.statusColors.full
    }
}

private fun Modifier.hatched(color: Color): Modifier = drawBehind {
    val spacing = HATCH_SPACING.toPx()
    val lineColor = color.copy(alpha = 0.35f)
    var start = -size.height
    while (start < size.width) {
        drawLine(lineColor, Offset(start, size.height), Offset(start + size.height, 0f), strokeWidth = 1.5.dp.toPx())
        start += spacing
    }
}

private fun scale(value: Double, total: Dp): Dp = total * (value / PLAN_SIZE).toFloat()

private fun toOffset(point: PlanPoint, size: Size): Offset =
    Offset((point.x / PLAN_SIZE * size.width).toFloat(), (point.y / PLAN_SIZE * size.height).toFloat())

private fun DrawScope.drawPlanRect(rect: PlanRect, color: Color) {
    drawRect(
            color = color,
            topLeft = Offset((rect.x / PLAN_SIZE * size.width).toFloat(), (rect.y / PLAN_SIZE * size.height).toFloat()),
            size = Size((rect.w / PLAN_SIZE * size.width).toFloat(), (rect.h / PLAN_SIZE * size.height).toFloat()))
}
