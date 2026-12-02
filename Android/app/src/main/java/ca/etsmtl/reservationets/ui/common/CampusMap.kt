package ca.etsmtl.reservationets.ui.common

import ca.etsmtl.reservationets.R
import ca.etsmtl.reservationets.domain.AreaSummary
import ca.etsmtl.reservationets.domain.model.Building
import ca.etsmtl.reservationets.ui.theme.OutlineWidth
import ca.etsmtl.reservationets.ui.theme.ReservationEtsTheme
import ca.etsmtl.reservationets.ui.theme.TileShape

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp

/** Each building marker is a square this big at the default font size (well above the 48 dp touch target). */
private val MARKER_SIZE = 68.dp

/** Smallest space between two markers, so each one reads as its own button. */
private val MARKER_GAP = 12.dp

/** Space between the markers and the edge of the map, so no marker touches the rounded corners. */
private val MAP_PADDING = 8.dp

/** Marker text never shrinks below this, even when a huge system font has to fit in a small marker. */
private val MARKER_MIN_FONT = 8.sp

/**
 * Draws the campus mini-map: one tappable marker per building, colored by crowding. The buildings are zoomed to
 * fill the map, and the markers grow with the system font size only as long as they don't touch each other.
 * @param buildings Buildings with their summaries.
 * @param onBuildingClick Called with a building id.
 * @param modifier The modifier.
 */
@Composable
fun CampusMap(
        buildings: List<Pair<Building, AreaSummary>>,
        onBuildingClick: (String) -> Unit,
        modifier: Modifier = Modifier) {
    val positions = remember(buildings) { MapLayout.fitToMap(buildings.map { it.first.map }) }
    val fontScale = LocalDensity.current.fontScale

    BoxWithConstraints(
            modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(TileShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, ReservationEtsTheme.extended.rule, TileShape)
                .padding(MAP_PADDING)) {
        val largest = MapLayout.largestMarker(positions, maxWidth.value.toDouble(), MARKER_GAP.value.toDouble())
        val markerSize = min(MARKER_SIZE * fontScale.coerceAtLeast(1f), largest.dp)
        // markers are placed by their top-left corner; this keeps them inside the map even at position 1
        val usable = maxWidth - markerSize

        buildings.forEachIndexed { index, (building, summary) ->
            val description = stringResource(
                    R.string.map_building_description,
                    building.name,
                    stringResource(R.string.crowding_description, crowdingLabel(summary.crowding.level), summary.crowding.percent))
            Surface(
                    onClick = { onBuildingClick(building.id) },
                    color = MaterialTheme.colorScheme.background,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    border = BorderStroke(OutlineWidth, MaterialTheme.colorScheme.outline),
                    shape = TileShape,
                    modifier = Modifier
                        .offset(x = usable * positions[index].x.toFloat(), y = usable * positions[index].y.toFloat())
                        .size(markerSize)
                        .semantics { contentDescription = description }) {
                Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .padding(4.dp)
                            .clearAndSetSemantics {}) {
                    val nameStyle = MaterialTheme.typography.headlineMedium
                    MarkerText(building.shortName, nameStyle)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        CrowdingShape(summary.crowding.level, shapeSize = 10.dp)
                        MarkerText(
                                stringResource(R.string.crowding_percent, summary.crowding.percent),
                                MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun MarkerText(text: String, style: TextStyle) {
    // the marker can't grow past its neighbors, so a large system font shrinks here instead of being cut off;
    // the building card above the map shows the same information at full size
    Text(
            text = text,
            style = style,
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = MARKER_MIN_FONT, maxFontSize = style.fontSize))
}
