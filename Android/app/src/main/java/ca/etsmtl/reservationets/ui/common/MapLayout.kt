package ca.etsmtl.reservationets.ui.common

import ca.etsmtl.reservationets.domain.model.MapPoint

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Responsibility: place the campus map's markers so the buildings fill the map and no two markers overlap.
 */
object MapLayout {
    /** Position given to every point when they all sit on the same spot. */
    private const val CENTER = 0.5

    /**
     * Zooms the map positions so the buildings fill the map. campus.json only uses 20–75 of its 0–100 range, so
     * drawing it as is wastes almost half the map and pushes the markers into each other on a narrow phone.
     * x and y get the same zoom, so the campus keeps its shape; the shorter side is centered.
     * @param points The positions from campus.json (0–100).
     * @return One position per point, in the same order, from 0 (left or top edge) to 1 (right or bottom edge).
     */
    fun fitToMap(points: List<MapPoint>): List<MapPoint> {
        if (points.isEmpty())
            return emptyList()

        val minX = points.minOf { it.x }
        val maxX = points.maxOf { it.x }
        val minY = points.minOf { it.y }
        val maxY = points.maxOf { it.y }
        val span = max(maxX - minX, maxY - minY)
        if (span == 0.0)
            return points.map { MapPoint(CENTER, CENTER) }

        // the shorter side gets the same zoom, so it doesn't reach both edges: center it
        val marginX = (1.0 - (maxX - minX) / span) / 2
        val marginY = (1.0 - (maxY - minY) / span) / 2
        return points.map { MapPoint(marginX + (it.x - minX) / span, marginY + (it.y - minY) / span) }
    }

    /**
     * Gets the largest marker size that keeps at least `gap` between any two markers. A marker is a square whose
     * top-left corner sits at position × (mapSize − markerSize), so it never sticks out of the map.
     * @param positions Positions from [fitToMap].
     * @param mapSize Side of the square map.
     * @param gap Smallest space wanted between two markers, in the same unit as mapSize.
     * @return The largest marker size, or mapSize when there are fewer than two markers.
     */
    fun largestMarker(positions: List<MapPoint>, mapSize: Double, gap: Double): Double {
        // two squares don't overlap when they are far enough apart on x or on y, so the larger distance counts:
        // distance × (mapSize − size) ≥ size + gap  ⇔  size ≤ (distance × mapSize − gap) / (1 + distance)
        var largest = mapSize
        for (first in positions.indices) {
            for (second in first + 1 until positions.size) {
                val distance = max(
                        abs(positions[first].x - positions[second].x),
                        abs(positions[first].y - positions[second].y))
                largest = min(largest, (distance * mapSize - gap) / (1 + distance))
            }
        }
        return largest.coerceAtLeast(0.0)
    }
}
