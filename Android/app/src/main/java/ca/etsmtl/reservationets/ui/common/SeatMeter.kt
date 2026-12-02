package ca.etsmtl.reservationets.ui.common

import ca.etsmtl.reservationets.R
import ca.etsmtl.reservationets.domain.CrowdingLevel
import ca.etsmtl.reservationets.domain.CrowdingSummary
import ca.etsmtl.reservationets.ui.theme.AppTheme
import ca.etsmtl.reservationets.ui.theme.OutlineWidth
import ca.etsmtl.reservationets.ui.theme.ReservationEtsTheme

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** Number of pips of a seat meter. */
const val SEAT_METER_PIPS = 10

private const val FILL_MILLIS = 600

/** True unless the user turned animations off (developer option or "remove animations"). */
@Composable
private fun animationsEnabled(): Boolean {
    val resolver = LocalContext.current.contentResolver
    return remember { Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f }
}

/**
 * Draws the seat meter: 10 pips filled in proportion to [ratio], colored by [level]. They fill left to right once
 * (600 ms) when first shown, or appear filled when animations are off.
 * @param ratio Occupancy from 0 to 1.
 * @param level Crowding level, which sets the color.
 * @param modifier The modifier (the meter fills the width it is given).
 * @param description Spoken description; null uses "Occupation : N %".
 * @param pipHeight Height of the pips.
 */
@Composable
fun SeatMeter(
        ratio: Double,
        level: CrowdingLevel,
        modifier: Modifier = Modifier,
        description: String? = null,
        pipHeight: Dp = 14.dp) {
    val percent = (ratio * 100).roundToInt().coerceIn(0, 100)
    val spoken = description ?: stringResource(R.string.seat_meter_description, percent)
    val filled = if (ratio <= 0.0) 0 else (ratio * SEAT_METER_PIPS).roundToInt().coerceIn(1, SEAT_METER_PIPS)
    val animate = animationsEnabled()
    val progress = remember { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(animate) {
        if (animate && progress.value < 1f) {
            progress.animateTo(1f, tween(FILL_MILLIS, easing = LinearEasing))
        }
    }
    val color = AppTheme.crowdingColor(level).accent
    val empty = ReservationEtsTheme.extended.rule
    val outline = ReservationEtsTheme.extended.inkSoft
    val shownPips = filled * progress.value

    Canvas(
            modifier
                .fillMaxWidth()
                .height(pipHeight)
                .clearAndSetSemantics { contentDescription = spoken }) {
        val gap = 3.dp.toPx()
        val pipWidth = (size.width - gap * (SEAT_METER_PIPS - 1)) / SEAT_METER_PIPS
        val corner = CornerRadius(2.dp.toPx())
        for (index in 0 until SEAT_METER_PIPS) {
            val left = index * (pipWidth + gap)
            val isOn = shownPips > index
            drawRoundRect(
                    color = if (isOn) color else empty,
                    topLeft = Offset(left, 0f),
                    size = Size(pipWidth, size.height),
                    cornerRadius = corner)
            if (!isOn) {
                drawRoundRect(
                        color = outline.copy(alpha = 0.35f),
                        topLeft = Offset(left, 0f),
                        size = Size(pipWidth, size.height),
                        cornerRadius = corner,
                        style = Stroke(1.dp.toPx()))
            }
        }
    }
}

/** Draws the shape of a crowding level in the whole scope: circle (Calme), triangle (Moyen), square (Plein). */
private fun DrawScope.drawLevelShape(level: CrowdingLevel, color: Color, style: androidx.compose.ui.graphics.drawscope.DrawStyle) {
    val w = size.width
    val h = size.height
    when (level) {
        CrowdingLevel.CALM -> drawCircle(color, style = style)
        CrowdingLevel.FULL -> drawRoundRect(color, cornerRadius = CornerRadius(w * 0.08f), style = style)
        CrowdingLevel.MODERATE -> {
            val path = Path().apply {
                moveTo(w / 2, 0f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(path, color, style = style)
        }
    }
}

/**
 * Draws the crowding shape alone: circle (Calme), triangle (Moyen), square (Plein), in the level color.
 * @param level Crowding level.
 * @param modifier The modifier.
 * @param shapeSize Width and height.
 */
@Composable
fun CrowdingShape(level: CrowdingLevel, modifier: Modifier = Modifier, shapeSize: Dp = 14.dp) {
    val color = AppTheme.crowdingColor(level).accent
    val outline = ReservationEtsTheme.extended.ink
    Canvas(modifier.size(shapeSize)) {
        drawLevelShape(level, color, Fill)
        // thin ink edge so the yellow shape stays visible on white
        drawLevelShape(level, outline, Stroke(OutlineWidth.toPx() * 0.6f))
    }
}

/**
 * Shows a crowding level as shape + label + percent ("Calme 34 %"), flat, with no pill background.
 * @param summary The crowding.
 * @param modifier The modifier.
 */
@Composable
fun CrowdingBadge(summary: CrowdingSummary, modifier: Modifier = Modifier) {
    val label = crowdingLabel(summary.level)
    val description = stringResource(R.string.crowding_description, label, summary.percent)
    Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = modifier.clearAndSetSemantics { contentDescription = description }) {
        CrowdingShape(summary.level)
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        Text(
                stringResource(R.string.crowding_percent, summary.percent),
                style = MaterialTheme.typography.labelLarge,
                color = ReservationEtsTheme.extended.inkSoft)
    }
}
