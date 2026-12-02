package ca.etsmtl.reservationets.ui.common

import ca.etsmtl.reservationets.R
import ca.etsmtl.reservationets.domain.PlanPoint
import ca.etsmtl.reservationets.domain.RoomState
import ca.etsmtl.reservationets.domain.model.Floor
import ca.etsmtl.reservationets.domain.model.PlanRect
import ca.etsmtl.reservationets.domain.model.Rules
import ca.etsmtl.reservationets.ui.theme.BarlowCondensedFamily
import ca.etsmtl.reservationets.ui.theme.OutlineWidth
import ca.etsmtl.reservationets.ui.theme.ReservationEtsTheme
import ca.etsmtl.reservationets.ui.theme.TileShape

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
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
import androidx.compose.ui.unit.sp

/** Plans in campus.json are drawn on a 0–100 square. */
private const val PLAN_SIZE = 100.0

/** Plans are drawn wider than tall: floors are long corridors. */
private const val PLAN_ASPECT_RATIO = 1.6f

/** Space between two lines of the drawing-paper grid, in plan units. */
private const val GRID_STEP = 10

/** How much of the availability color tints a room (the room number stays in ink on top of it). */
private const val FILL_ALPHA = 0.38f

private val ROUTE_STROKE = 4.dp
private val SELECTED_STROKE = 3.dp

/**
 * Draws a floor's plan like an architectural drawing: ink walls, corridor, elevator, and one tappable room per
 * rectangle, filled by availability. Rooms that cannot be used now are hatched, so the state never relies on
 * color alone. The selected room has a route-colored outline.
 * @param floor The floor (corridor and elevator shapes).
 * @param states The states of the floor's rooms.
 * @param rules The thresholds (room color).
 * @param onRoomClick Called with a room id when a room is tapped, or null for a plan that is only looked at.
 * @param modifier The modifier.
 * @param highlightedRoomId Room drawn with a route-colored outline (the destination), or null.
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
    val tokens = ReservationEtsTheme.extended
    val gridColor = tokens.rule.copy(alpha = 0.5f)
    val corridorColor = tokens.rule.copy(alpha = 0.55f)
    val ink = tokens.ink
    val routeColor = tokens.route
    val paper = MaterialTheme.colorScheme.surface
    val wall = OutlineWidth

    BoxWithConstraints(
            modifier
                .fillMaxWidth()
                .aspectRatio(PLAN_ASPECT_RATIO)
                .background(paper)
                .border(wall, ink, TileShape)) {
        val planWidth = maxWidth
        val planHeight = maxHeight

        Canvas(Modifier.matchParentSize()) {
            drawGrid(gridColor)
            drawPlanRect(floor.corridor, corridorColor)
            drawCorridorCenterLine(floor.corridor, ink.copy(alpha = 0.35f))
            drawElevator(floor.elevator, ink, wall.toPx())
        }

        // the selected room is drawn last, so its outline is never covered by a neighbor's wall
        val ordered = states.sortedBy { it.room.id == highlightedRoomId }
        for (state in ordered) {
            val rect = state.room.plan
            PlanRoom(
                    state = state,
                    fill = planFill(state, rules),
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
                // a white keyline under the line keeps it readable over any room color
                drawPath(
                        path = path,
                        color = paper,
                        style = Stroke(width = (ROUTE_STROKE + 3.dp).toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(
                        path = path,
                        color = routeColor,
                        style = Stroke(width = ROUTE_STROKE.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                val start = toOffset(route.first(), size)
                drawCircle(routeColor, radius = 8.dp.toPx(), center = start)
                drawCircle(paper, radius = 4.dp.toPx(), center = start)
                val end = toOffset(route.last(), size)
                drawCircle(paper, radius = 11.dp.toPx(), center = end)
                drawCircle(routeColor, radius = 8.dp.toPx(), center = end)
            }
        }
    }
}

/**
 * Shows the legend of the floor plan: the same swatches as the drawing (fill, hatching, elevator, route).
 * @param showRoute Whether to add the route entry.
 * @param modifier The modifier.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FloorPlanLegend(modifier: Modifier = Modifier, showRoute: Boolean = false) {
    val tokens = ReservationEtsTheme.extended
    FlowRow(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = modifier) {
        LegendItem(tokens.calm.copy(alpha = FILL_ALPHA), stringResource(R.string.legend_calm))
        LegendItem(tokens.busy.copy(alpha = FILL_ALPHA), stringResource(R.string.legend_moderate))
        LegendItem(tokens.full.copy(alpha = FILL_ALPHA), stringResource(R.string.legend_full))
        LegendItem(Color.Transparent, stringResource(R.string.legend_unavailable), isHatched = true)
        LegendItem(Color.Transparent, stringResource(R.string.legend_elevator), isElevator = true)
        if (showRoute) {
            LegendItem(Color.Transparent, stringResource(R.string.legend_route), isRoute = true)
        }
    }
}

@Composable
private fun LegendItem(
        fill: Color,
        label: String,
        isHatched: Boolean = false,
        isElevator: Boolean = false,
        isRoute: Boolean = false) {
    val tokens = ReservationEtsTheme.extended
    val swatchSize = 18.dp
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        when {
            isRoute -> Canvas(Modifier.size(swatchSize)) {
                drawLine(
                        tokens.route,
                        Offset(0f, size.height / 2),
                        Offset(size.width, size.height / 2),
                        strokeWidth = ROUTE_STROKE.toPx(),
                        cap = StrokeCap.Round)
            }
            isElevator -> Canvas(Modifier.size(swatchSize)) { drawElevatorSymbol(tokens.ink, OutlineWidth.toPx(), Offset.Zero, size) }
            else -> Box(
                    Modifier
                        .size(swatchSize)
                        .clip(TileShape)
                        .background(MaterialTheme.colorScheme.surface)
                        .background(fill)
                        .then(if (isHatched) Modifier.hatched(tokens.ink.copy(alpha = HATCH_ALPHA), 5.dp) else Modifier)
                        .border(OutlineWidth, tokens.ink, TileShape))
        }
        Text(label, style = MaterialTheme.typography.bodySmall, color = tokens.inkSoft)
    }
}

@Composable
private fun PlanRoom(
        state: RoomState,
        fill: Color,
        isHighlighted: Boolean,
        onClick: (() -> Unit)?,
        modifier: Modifier) {
    val tokens = ReservationEtsTheme.extended
    val description = stringResource(R.string.plan_room_description, state.room.id, roomSummary(state))
    val clickModifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    val outline = if (isHighlighted) tokens.route else tokens.ink
    val outlineWidth = if (isHighlighted) SELECTED_STROKE else OutlineWidth

    Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .clip(TileShape)
                .background(MaterialTheme.colorScheme.surface)
                .background(fill)
                .then(if (state.isAvailable) Modifier else Modifier.hatched(tokens.ink.copy(alpha = HATCH_ALPHA)))
                .border(outlineWidth, outline, TileShape)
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
                    .padding(2.dp)
                    // a plain paper chip behind a hatched room's text, so the number stays legible
                    .then(
                            if (state.isAvailable) {
                                Modifier
                            } else {
                                Modifier.background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f), TileShape)
                            })
                    .padding(horizontal = 2.dp)
                    .clearAndSetSemantics {}) {
            Text(
                    text = state.room.number,
                    style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = BarlowCondensedFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp),
                    color = tokens.ink,
                    maxLines = 1)
            Text(
                    text = if (state.isAvailable) stringResource(R.string.plan_seats, state.freeSeats) else shortStatus(state),
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.ink,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Gets the tint of a room: its crowding color when available, nothing when not (hatching says it). */
@Composable
private fun planFill(state: RoomState, rules: Rules): Color =
    if (state.isAvailable) crowdingFill(roomCrowding(state, rules)).copy(alpha = FILL_ALPHA) else Color.Transparent

private fun scale(value: Double, total: Dp): Dp = total * (value / PLAN_SIZE).toFloat()

private fun toOffset(point: PlanPoint, size: Size): Offset =
    Offset((point.x / PLAN_SIZE * size.width).toFloat(), (point.y / PLAN_SIZE * size.height).toFloat())

private fun DrawScope.drawGrid(color: Color) {
    for (step in 1 until PLAN_SIZE.toInt() / GRID_STEP) {
        val x = size.width * step * GRID_STEP / PLAN_SIZE.toFloat()
        val y = size.height * step * GRID_STEP / PLAN_SIZE.toFloat()
        drawLine(color, Offset(x, 0f), Offset(x, size.height), strokeWidth = 0.5.dp.toPx())
        drawLine(color, Offset(0f, y), Offset(size.width, y), strokeWidth = 0.5.dp.toPx())
    }
}

private fun DrawScope.planTopLeft(rect: PlanRect) =
    Offset((rect.x / PLAN_SIZE * size.width).toFloat(), (rect.y / PLAN_SIZE * size.height).toFloat())

private fun DrawScope.planSize(rect: PlanRect) =
    Size((rect.w / PLAN_SIZE * size.width).toFloat(), (rect.h / PLAN_SIZE * size.height).toFloat())

private fun DrawScope.drawPlanRect(rect: PlanRect, color: Color) {
    drawRect(color = color, topLeft = planTopLeft(rect), size = planSize(rect))
}

/** Dashed center line along the corridor, as on a drawing. */
private fun DrawScope.drawCorridorCenterLine(rect: PlanRect, color: Color) {
    val topLeft = planTopLeft(rect)
    val rectSize = planSize(rect)
    val dash = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()))
    if (rectSize.width >= rectSize.height) {
        val y = topLeft.y + rectSize.height / 2
        drawLine(color, Offset(topLeft.x, y), Offset(topLeft.x + rectSize.width, y), strokeWidth = 1.dp.toPx(), pathEffect = dash)
    } else {
        val x = topLeft.x + rectSize.width / 2
        drawLine(color, Offset(x, topLeft.y), Offset(x, topLeft.y + rectSize.height), strokeWidth = 1.dp.toPx(), pathEffect = dash)
    }
}

private fun DrawScope.drawElevator(rect: PlanRect, ink: Color, strokeWidth: Float) {
    drawElevatorSymbol(ink, strokeWidth, planTopLeft(rect), planSize(rect))
}

/** A square crossed by its two diagonals: the plan symbol for an elevator shaft. */
private fun DrawScope.drawElevatorSymbol(ink: Color, strokeWidth: Float, topLeft: Offset, shaft: Size) {
    drawRect(ink.copy(alpha = 0.08f), topLeft, shaft)
    drawRect(ink, topLeft, shaft, style = Stroke(strokeWidth))
    drawLine(ink, topLeft, Offset(topLeft.x + shaft.width, topLeft.y + shaft.height), strokeWidth = strokeWidth * 0.7f)
    drawLine(ink, Offset(topLeft.x + shaft.width, topLeft.y), Offset(topLeft.x, topLeft.y + shaft.height), strokeWidth = strokeWidth * 0.7f)
}
