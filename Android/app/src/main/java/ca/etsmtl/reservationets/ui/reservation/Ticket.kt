package ca.etsmtl.reservationets.ui.reservation

import ca.etsmtl.reservationets.R
import ca.etsmtl.reservationets.domain.model.Reservation
import ca.etsmtl.reservationets.domain.time.TimeText
import ca.etsmtl.reservationets.ui.common.SCREEN_PADDING
import ca.etsmtl.reservationets.ui.theme.OutlineWidth
import ca.etsmtl.reservationets.ui.theme.ReservationEtsTheme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** Radius of the half-circle notches on both sides of the tear line. */
private val NOTCH_RADIUS = 10.dp

/** Longest room id still shown in the very large size. */
private const val LONG_ROOM_ID = 8

/**
 * Draws a ticket: a main part, a dashed tear line between two half-circle notches, and a stub below.
 * The outline is one ink line around the whole shape; there is no shadow.
 * @param description Spoken text of the main part, which replaces its visible texts for screen readers.
 * @param modifier The modifier.
 * @param top The main part (room, time).
 * @param stub The part under the tear line (confirmation code).
 */
@Composable
fun Ticket(
        description: String,
        modifier: Modifier = Modifier,
        top: @Composable ColumnScope.() -> Unit,
        stub: @Composable ColumnScope.() -> Unit) {
    val surface = MaterialTheme.colorScheme.surface
    val ink = ReservationEtsTheme.extended.ink
    val tear = ReservationEtsTheme.extended.inkSoft
    var stubHeight by remember { mutableIntStateOf(0) }

    Column(
            modifier
                .fillMaxWidth()
                .drawBehind {
                    val corner = CornerRadius(4.dp.toPx())
                    val outline = Path().apply { addRoundRect(RoundRect(Rect(Offset.Zero, size), corner)) }
                    val tearY = size.height - stubHeight
                    val shape = if (stubHeight == 0) {
                        outline
                    } else {
                        val radius = NOTCH_RADIUS.toPx()
                        val notches = Path().apply {
                            addOval(Rect(Offset(-radius, tearY - radius), Size(radius * 2, radius * 2)))
                            addOval(Rect(Offset(size.width - radius, tearY - radius), Size(radius * 2, radius * 2)))
                        }
                        Path.combine(PathOperation.Difference, outline, notches)
                    }
                    drawPath(shape, surface)
                    drawPath(shape, ink, style = Stroke(OutlineWidth.toPx()))
                    if (stubHeight > 0) {
                        val inset = NOTCH_RADIUS.toPx() + 6.dp.toPx()
                        drawLine(
                                tear,
                                Offset(inset, tearY),
                                Offset(size.width - inset, tearY),
                                strokeWidth = 1.5.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx())))
                    }
                }) {
        Column(
                Modifier
                    .clearAndSetSemantics { contentDescription = description }
                    .padding(start = SCREEN_PADDING + 4.dp, end = SCREEN_PADDING + 4.dp, top = SCREEN_PADDING + 4.dp, bottom = SCREEN_PADDING),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                content = top)
        Column(
                Modifier
                    .onSizeChanged { stubHeight = it.height }
                    .padding(start = SCREEN_PADDING + 4.dp, end = SCREEN_PADDING + 4.dp, top = SCREEN_PADDING, bottom = SCREEN_PADDING + 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                content = stub)
    }
}

/**
 * Writes what the main part of a reservation ticket says: place, room id, time range, date and people.
 * @param reservation The reservation.
 * @param placeText Building and floor ("Pavillon A, Étage 2"), or empty.
 * @param isBig Whether to use the very large sizes (confirmation) or the compact ones (list).
 */
@Composable
fun ColumnScope.TicketDetails(reservation: Reservation, placeText: String, isBig: Boolean) {
    val tokens = ReservationEtsTheme.extended
    val idStyle = when {
        !isBig -> MaterialTheme.typography.headlineLarge
        reservation.roomId.length > LONG_ROOM_ID -> MaterialTheme.typography.displayMedium
        else -> MaterialTheme.typography.displayLarge
    }
    if (placeText.isNotEmpty()) {
        Text(placeText, style = MaterialTheme.typography.bodyMedium, color = tokens.inkSoft)
    }
    Text(reservation.roomId, style = idStyle, maxLines = 2, overflow = TextOverflow.Ellipsis)
    Text(
            text = stringResource(
                    R.string.schedule_time_range,
                    TimeText.clock(reservation.start),
                    TimeText.clock(reservation.end)),
            style = if (isBig) MaterialTheme.typography.displayMedium else MaterialTheme.typography.headlineMedium)
    Text(
            text = "${reservation.date.format(DATE_FORMAT)}, ${stringResource(R.string.people_value, reservation.people)}",
            style = MaterialTheme.typography.bodyLarge,
            color = tokens.inkSoft,
            modifier = Modifier.padding(top = 2.dp))
}
