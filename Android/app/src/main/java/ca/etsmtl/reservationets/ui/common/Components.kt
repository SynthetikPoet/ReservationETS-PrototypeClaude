package ca.etsmtl.reservationets.ui.common

import ca.etsmtl.reservationets.R
import ca.etsmtl.reservationets.domain.CampusSnapshot
import ca.etsmtl.reservationets.domain.CrowdingLevel
import ca.etsmtl.reservationets.domain.CrowdingSummary
import ca.etsmtl.reservationets.domain.RoomState
import ca.etsmtl.reservationets.domain.model.Alert
import ca.etsmtl.reservationets.domain.model.AlertSeverity
import ca.etsmtl.reservationets.domain.time.SimulatedClock
import ca.etsmtl.reservationets.domain.time.TimeText
import ca.etsmtl.reservationets.ui.theme.AppTheme
import ca.etsmtl.reservationets.ui.theme.BarlowCondensedFamily
import ca.etsmtl.reservationets.ui.theme.OutlineWidth
import ca.etsmtl.reservationets.ui.theme.ReservationEtsTheme
import ca.etsmtl.reservationets.ui.theme.TileShape

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.time.Duration
import kotlinx.coroutines.delay

/** Clock of the app, provided once at the root so any screen can show "il y a 1 min". */
val LocalCampusClock = staticCompositionLocalOf<SimulatedClock> { error("No campus clock provided") }

/** Smallest touch target (Material accessibility guideline). */
val MIN_TOUCH_TARGET = 48.dp

/** Stepper value width, so the buttons don't move when the number gets a second digit. */
private val STEPPER_VALUE_MIN_WIDTH = 110.dp

// the "il y a N min" text is recomputed this often; finer than a minute so it never lags much
private const val AGE_TICK_MILLIS = 15_000L
private const val SECONDS_PER_MINUTE = 60L

/**
 * Draws the crowding gauge: 1, 2 or 3 filled bars. The number of bars is a shape signal, so the level is
 * readable without seeing color.
 * @param level The crowding level.
 * @param modifier The modifier.
 * @param height Height of the tallest bar.
 */
@Composable
fun CrowdingGauge(level: CrowdingLevel, modifier: Modifier = Modifier, height: Dp = 20.dp) {
    val color = AppTheme.crowdingColor(level).accent
    val empty = MaterialTheme.colorScheme.outlineVariant
    val filledBars = level.ordinal + 1
    Canvas(modifier.size(width = height, height = height)) {
        val barCount = CrowdingLevel.entries.size
        val gap = size.width / (barCount * 3)
        val barWidth = (size.width - gap * (barCount - 1)) / barCount
        for (index in 0 until barCount) {
            val barHeight = size.height * (index + 1) / barCount
            drawRoundRect(
                    color = if (index < filledBars) color else empty,
                    topLeft = Offset(index * (barWidth + gap), size.height - barHeight),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(barWidth / 3))
        }
    }
}

/**
 * Shows a crowding level as shape + label + percentage ("Calme 34 %"). Same as [CrowdingBadge].
 * @param summary The crowding.
 * @param modifier The modifier.
 */
@Composable
fun CrowdingIndicator(summary: CrowdingSummary, modifier: Modifier = Modifier) {
    CrowdingBadge(summary, modifier)
}

/**
 * Shows a thin colored bar for a crowding ratio.
 * @param summary The crowding.
 * @param modifier The modifier.
 */
@Composable
fun CrowdingBar(summary: CrowdingSummary, modifier: Modifier = Modifier) {
    val color = AppTheme.crowdingColor(summary.level).accent
    val track = ReservationEtsTheme.extended.rule
    val fraction = summary.ratio.toFloat().coerceIn(0f, 1f)
    Canvas(modifier.fillMaxWidth().padding(vertical = 2.dp).height(6.dp)) {
        drawRect(color = track)
        drawRect(color = color, size = Size(size.width * fraction, size.height))
    }
}

/**
 * Shows a small colored pill with text.
 * @param text The text.
 * @param container Background color.
 * @param content Text color.
 * @param modifier The modifier.
 * @param icon Optional leading icon (decorative, the text says the same).
 */
@Composable
fun StatusPill(text: String, container: Color, content: Color, modifier: Modifier = Modifier, icon: ImageVector? = null) {
    Surface(
            color = container,
            contentColor = content,
            shape = CircleShape,
            border = BorderStroke(1.dp, content.copy(alpha = 0.35f)),
            modifier = modifier) {
        Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)) {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp))
            }
            Text(text, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        }
    }
}

/**
 * Shows the "Alerte" pill of the most serious alert in a list.
 * @param alerts Alerts in progress (nothing is drawn when empty).
 * @param modifier The modifier.
 */
@Composable
fun AlertPill(alerts: List<Alert>, modifier: Modifier = Modifier) {
    val worst = alerts.maxByOrNull { it.severity.ordinal }
        ?: return
    val colors = AppTheme.severityColor(worst.severity)
    StatusPill(
            text = "${stringResource(R.string.alert_badge)} · ${severityLabel(worst.severity)}",
            container = colors.container,
            content = colors.onContainer,
            icon = severityIcon(worst.severity),
            modifier = modifier)
}

/**
 * Gets the icon of an alert severity.
 * @param severity The severity.
 * @return A warning triangle for critical and warning alerts, an "i" for information.
 */
fun severityIcon(severity: AlertSeverity): ImageVector =
    if (severity == AlertSeverity.INFO) Icons.Filled.Info else Icons.Filled.Warning

/**
 * Shows "Mode démo" when the clock is simulated.
 * @param modifier The modifier.
 */
@Composable
fun DemoPill(modifier: Modifier = Modifier) {
    StatusPill(
            text = stringResource(R.string.demo_badge),
            container = MaterialTheme.colorScheme.tertiaryContainer,
            content = MaterialTheme.colorScheme.onTertiaryContainer,
            modifier = modifier)
}

/**
 * Shows "Mis à jour à 14 h 32 (il y a 1 min)" with a refresh button and, in demo mode, the demo badge.
 * @param snapshot The snapshot shown on screen.
 * @param onRefresh Called by the refresh button.
 * @param modifier The modifier.
 */
@Composable
fun UpdateBar(snapshot: CampusSnapshot, onRefresh: () -> Unit, modifier: Modifier = Modifier) {
    val clock = LocalCampusClock.current
    var now by remember { mutableStateOf(clock.now()) }
    LaunchedEffect(snapshot.now) {
        while (true) {
            now = clock.now()
            delay(AGE_TICK_MILLIS)
        }
    }
    val ageSeconds = Duration.between(snapshot.now, now).seconds.coerceAtLeast(0)
    val age = if (ageSeconds < SECONDS_PER_MINUTE) {
        stringResource(R.string.updated_just_now)
    } else {
        stringResource(R.string.updated_minutes_ago, ageSeconds / SECONDS_PER_MINUTE)
    }

    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                    text = stringResource(R.string.updated_at, TimeText.clock(snapshot.now.toLocalTime()), age),
                    style = MaterialTheme.typography.bodyLarge.copy(fontFamily = BarlowCondensedFamily, fontWeight = FontWeight.SemiBold),
                    color = ReservationEtsTheme.extended.inkSoft,
                    modifier = Modifier.weight(1f))
            if (snapshot.isDemo) {
                DemoPill(Modifier.padding(end = 4.dp))
            }
            IconButton(onClick = onRefresh) {
                Icon(Icons.Filled.Refresh, contentDescription = stringResource(R.string.action_refresh))
            }
        }
        if (snapshot.isDemo) {
            Text(
                    text = stringResource(R.string.demo_explanation),
                    style = MaterialTheme.typography.bodySmall,
                    color = ReservationEtsTheme.extended.inkSoft)
        }
    }
}

/**
 * Shows a section title, marked as a heading for screen readers.
 * @param text The title.
 * @param modifier The modifier.
 */
@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            modifier = modifier
                .padding(top = 8.dp, bottom = 4.dp)
                .semantics { heading() })
}

/**
 * Shows an alert as a colored card: severity, title, place, time range and message.
 * @param alert The alert.
 * @param snapshot The snapshot, for building and floor names.
 * @param onClick Called when the card is tapped, or null when it is not clickable.
 * @param modifier The modifier.
 */
@Composable
fun AlertCard(alert: Alert, snapshot: CampusSnapshot, onClick: (() -> Unit)?, modifier: Modifier = Modifier) {
    val colors = AppTheme.severityColor(alert.severity)
    val clickModifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    Surface(
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shape = TileShape,
            border = BorderStroke(OutlineWidth, MaterialTheme.colorScheme.outline),
            modifier = modifier
                .fillMaxWidth()
                .clip(TileShape)
                .then(clickModifier)) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            Box(
                    Modifier
                        .width(6.dp)
                        .fillMaxHeight()
                        .background(colors.accent))
            Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(severityIcon(alert.severity), contentDescription = null)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                            text = severityLabel(alert.severity),
                            style = MaterialTheme.typography.labelLarge,
                            color = ReservationEtsTheme.extended.inkSoft)
                    Text(alert.title, style = MaterialTheme.typography.titleMedium)
                    Text(
                            text = "${alertPlace(alert, snapshot)} · " + stringResource(
                                    R.string.schedule_time_range,
                                    TimeText.clock(alert.start),
                                    TimeText.clock(alert.end)),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold)
                    Text(alert.message, style = MaterialTheme.typography.bodyMedium)
                }
                if (onClick != null) {
                    Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = stringResource(R.string.alert_open_place),
                            modifier = Modifier.align(Alignment.CenterVertically))
                }
            }
        }
    }
}

/**
 * Shows one room in a list: colored status dot, id, kind, summary and, if asked, "Correspond à vos filtres".
 * @param state The room state.
 * @param snapshot The snapshot (for rules and labels).
 * @param onClick Opens the room.
 * @param modifier The modifier.
 * @param isMatch Whether to mark the room as matching the filters.
 * @param showPlace Whether to add the building and floor (lists that mix buildings).
 */
@Composable
fun RoomRow(
        state: RoomState,
        snapshot: CampusSnapshot,
        onClick: () -> Unit,
        modifier: Modifier = Modifier,
        isMatch: Boolean = false,
        showPlace: Boolean = false) {
    val colors = if (state.isAvailable) {
        AppTheme.crowdingColor(roomCrowding(state, snapshot.campus.rules))
    } else {
        AppTheme.statusColors.unavailable
    }
    val building = snapshot.campus.findBuilding(state.room.buildingId)
    val floorLabel = building?.findFloor(state.room.floor)?.label ?: ""
    val place = if (showPlace) "${building?.name ?: ""}, $floorLabel · " else ""

    Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = modifier
                .fillMaxWidth()
                .heightIn(min = MIN_TOUCH_TARGET)
                .clip(TileShape)
                .clickable(onClick = onClick)
                .padding(horizontal = 8.dp, vertical = 10.dp)) {
        if (state.isAvailable) {
            CrowdingShape(roomCrowding(state, snapshot.campus.rules))
        } else {
            Box(
                    Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .border(OutlineWidth, colors.accent, CircleShape))
        }
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(state.room.id, style = MaterialTheme.typography.titleLarge)
                Text(
                        text = state.room.kindLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                    text = place + roomSummary(state),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (isMatch) {
                Spacer(Modifier.size(4.dp))
                StatusPill(
                        text = stringResource(R.string.room_matches_filters),
                        container = MaterialTheme.colorScheme.secondaryContainer,
                        content = MaterialTheme.colorScheme.onSecondaryContainer)
            }
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
    }
}

/**
 * Shows a "− value +" stepper with 48 dp buttons. When space runs out (narrow screen, large font), the value text
 * wraps; the buttons never shrink.
 * @param value Current value.
 * @param range Allowed values.
 * @param valueText Text of the value ("4 personnes").
 * @param decreaseDescription Spoken label of the minus button.
 * @param increaseDescription Spoken label of the plus button.
 * @param onChange Called with the new value.
 * @param modifier The modifier.
 */
@Composable
fun Stepper(
        value: Int,
        range: IntRange,
        valueText: String,
        decreaseDescription: String,
        increaseDescription: String,
        onChange: (Int) -> Unit,
        modifier: Modifier = Modifier) {
    Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = modifier) {
        FilledTonalIconButton(
                onClick = { onChange(value - 1) },
                enabled = value > range.first,
                modifier = Modifier
                    .size(MIN_TOUCH_TARGET)
                    .semantics { contentDescription = decreaseDescription }) {
            Text("−", style = MaterialTheme.typography.titleLarge)
        }
        // a weighted child is measured after the others, so both buttons always get their 48 dp first
        Text(
                text = valueText,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .widthIn(min = STEPPER_VALUE_MIN_WIDTH),
                textAlign = TextAlign.Center)
        FilledTonalIconButton(
                onClick = { onChange(value + 1) },
                enabled = value < range.last,
                modifier = Modifier
                    .size(MIN_TOUCH_TARGET)
                    .semantics { contentDescription = increaseDescription }) {
            Text("+", style = MaterialTheme.typography.titleLarge)
        }
    }
}

/**
 * Shows a label above a value, used in the room's fact grid.
 * @param label The label ("Capacité").
 * @param value The value ("1–37 personnes").
 * @param modifier The modifier.
 */
@Composable
fun FactTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = TileShape,
            border = BorderStroke(1.dp, ReservationEtsTheme.extended.rule),
            modifier = modifier.semantics(mergeDescendants = true) {}) {
        Column(Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = ReservationEtsTheme.extended.inkSoft)
            Text(value, style = MaterialTheme.typography.titleLarge)
        }
    }
}

/**
 * Shows a centered message when a list is empty or an item is missing.
 * @param text The message.
 * @param modifier The modifier.
 */
@Composable
fun EmptyMessage(text: String, modifier: Modifier = Modifier) {
    Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier.padding(SCREEN_PADDING))
}

/**
 * Draws a flat tile: surface fill, 1.5 dp ink outline, 4 dp corners, no shadow. Clickable when [onClick] is set.
 * @param modifier The modifier.
 * @param onClick Called when the tile is tapped, or null when it is not clickable.
 * @param content Tile content.
 */
@Composable
fun Tile(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable () -> Unit) {
    val border = BorderStroke(OutlineWidth, MaterialTheme.colorScheme.outline)
    if (onClick == null) {
        Surface(
                color = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                shape = TileShape,
                border = border,
                modifier = modifier,
                content = content)
    } else {
        Surface(
                onClick = onClick,
                color = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                shape = TileShape,
                border = border,
                modifier = modifier,
                content = content)
    }
}
