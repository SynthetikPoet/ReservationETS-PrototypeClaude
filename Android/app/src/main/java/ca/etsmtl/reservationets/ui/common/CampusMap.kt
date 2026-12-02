package ca.etsmtl.reservationets.ui.common

import ca.etsmtl.reservationets.R
import ca.etsmtl.reservationets.domain.AreaSummary
import ca.etsmtl.reservationets.domain.model.Building
import ca.etsmtl.reservationets.ui.theme.AppTheme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** Map positions in campus.json go from 0 to 100. */
private const val MAP_SIZE = 100.0

/** Each building marker is a square this big (well above the 48 dp touch target). */
private val MARKER_SIZE = 68.dp

/**
 * Draws the campus mini-map: one tappable marker per building at its `map` position, colored by crowding.
 * @param buildings Buildings with their summaries.
 * @param onBuildingClick Called with a building id.
 * @param modifier The modifier.
 */
@Composable
fun CampusMap(
        buildings: List<Pair<Building, AreaSummary>>,
        onBuildingClick: (String) -> Unit,
        modifier: Modifier = Modifier) {
    BoxWithConstraints(
            modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)) {
        // markers are placed by their top-left corner; this keeps them inside the map even at x = 100
        val usableWidth = maxWidth - MARKER_SIZE
        val usableHeight = maxHeight - MARKER_SIZE

        for ((building, summary) in buildings) {
            val colors = AppTheme.crowdingColor(summary.crowding.level)
            val description = stringResource(
                    R.string.map_building_description,
                    building.name,
                    stringResource(R.string.crowding_description, crowdingLabel(summary.crowding.level), summary.crowding.percent))
            Surface(
                    onClick = { onBuildingClick(building.id) },
                    color = colors.container,
                    contentColor = colors.onContainer,
                    border = BorderStroke(2.dp, colors.accent),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .offset(
                                x = usableWidth * (building.map.x / MAP_SIZE).toFloat(),
                                y = usableHeight * (building.map.y / MAP_SIZE).toFloat())
                        .size(MARKER_SIZE)
                        .semantics { contentDescription = description }) {
                Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .padding(4.dp)
                            .clearAndSetSemantics {}) {
                    Text(building.shortName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        CrowdingGauge(summary.crowding.level, height = 12.dp)
                        Text(
                                stringResource(R.string.crowding_percent, summary.crowding.percent),
                                style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}
