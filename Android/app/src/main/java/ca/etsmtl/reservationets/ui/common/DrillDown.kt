package ca.etsmtl.reservationets.ui.common

import ca.etsmtl.reservationets.domain.CrowdingLevel
import ca.etsmtl.reservationets.ui.theme.OutlineWidth
import ca.etsmtl.reservationets.ui.theme.ReservationEtsTheme
import ca.etsmtl.reservationets.ui.theme.TileShape

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Opacity of the hatching lines drawn in ink. */
const val HATCH_ALPHA = 0.55f

/** Space between two hatching lines. */
private val HATCH_SPACING = 7.dp

/**
 * Gets the flat color of a crowding level (DESIGN.md tokens calm / busy / full).
 * @param level The level.
 * @return Green, yellow or red.
 */
@Composable
fun crowdingFill(level: CrowdingLevel): Color {
    val tokens = ReservationEtsTheme.extended
    return when (level) {
        CrowdingLevel.CALM -> tokens.calm
        CrowdingLevel.MODERATE -> tokens.busy
        CrowdingLevel.FULL -> tokens.full
    }
}

/**
 * Draws diagonal hatching over the content, the plan symbol for "not available".
 * @param color Line color.
 * @param spacing Space between two lines.
 * @return The modifier.
 */
fun Modifier.hatched(color: Color, spacing: Dp = HATCH_SPACING): Modifier = drawBehind {
    val step = spacing.toPx()
    val lineWidth = 1.dp.toPx()
    var start = -size.height
    while (start < size.width) {
        drawLine(color, Offset(start, size.height), Offset(start + size.height, 0f), strokeWidth = lineWidth)
        start += step
    }
}

/**
 * Draws a flat panel: surface color and an ink outline, no shadow.
 * @param modifier The modifier.
 * @param shape Corner shape.
 * @param content The panel's content, in a padded column.
 */
@Composable
fun InkPanel(
        modifier: Modifier = Modifier,
        shape: Shape = TileShape,
        content: @Composable ColumnScope.() -> Unit) {
    Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = modifier
                .fillMaxWidth()
                .clip(shape)
                .background(MaterialTheme.colorScheme.surface)
                .border(OutlineWidth, ReservationEtsTheme.extended.ink, shape)
                .padding(SCREEN_PADDING),
            content = content)
}

/**
 * Shows a big condensed figure with its caption under it ("12" / "Places libres").
 * @param value The figure.
 * @param label The caption.
 * @param modifier The modifier.
 */
@Composable
fun BigNumber(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier.semantics(mergeDescendants = true) {}) {
        Text(value, style = MaterialTheme.typography.displayMedium, color = MaterialTheme.colorScheme.onSurface)
        Text(label, style = MaterialTheme.typography.bodyMedium, color = ReservationEtsTheme.extended.inkSoft)
    }
}

/**
 * Draws a thin rule, the divider between rows.
 * @param modifier The modifier.
 */
@Composable
fun RuleLine(modifier: Modifier = Modifier) {
    HorizontalDivider(modifier, thickness = 1.dp, color = ReservationEtsTheme.extended.rule)
}
