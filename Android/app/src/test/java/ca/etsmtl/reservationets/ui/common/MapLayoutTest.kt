package ca.etsmtl.reservationets.ui.common

import ca.etsmtl.reservationets.domain.TestData
import ca.etsmtl.reservationets.domain.model.MapPoint

import kotlin.math.abs
import kotlin.math.max
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Checks that the campus map's markers fill the map and never overlap, even on the narrowest phone.
 */
class MapLayoutTest {
    private val points = TestData.realCampus().buildings.map { it.map }

    @Test
    fun fitToMap_shouldStretchTheBuildingsToBothEdges() {
        val positions = MapLayout.fitToMap(points)

        assertEquals(0.0, positions.minOf { it.x }, 1e-9)
        assertEquals(1.0, positions.maxOf { it.x }, 1e-9)
        assertEquals(0.0, positions.minOf { it.y }, 1e-9)
        assertEquals(1.0, positions.maxOf { it.y }, 1e-9)
    }

    @Test
    fun fitToMap_shouldKeepTheCampusShape() {
        // wide and flat: x spans 40, y spans 10, so y keeps a quarter of the map, centered
        val positions = MapLayout.fitToMap(listOf(MapPoint(10.0, 50.0), MapPoint(50.0, 60.0)))

        assertEquals(MapPoint(0.0, 0.375), positions[0])
        assertEquals(MapPoint(1.0, 0.625), positions[1])
    }

    @Test
    fun fitToMap_shouldCenterPointsThatShareOneSpot() {
        val positions = MapLayout.fitToMap(listOf(MapPoint(30.0, 30.0), MapPoint(30.0, 30.0)))

        assertEquals(listOf(MapPoint(0.5, 0.5), MapPoint(0.5, 0.5)), positions)
    }

    @Test
    fun largestMarker_shouldLeaveTheGapOnTheNarrowestPhone() {
        // 320 dp screen − 2 × 16 dp screen padding − 2 × 8 dp map padding = 272 dp of map
        val mapSize = 272.0
        val gap = 12.0
        val positions = MapLayout.fitToMap(points)
        val size = MapLayout.largestMarker(positions, mapSize, gap)

        // the default 68 dp marker must still fit, so a 320 dp phone shows the usual map
        assertTrue("largest marker is $size dp", size >= 68.0)
        assertSmallestGapAtLeast(positions, mapSize, size, gap)
    }

    @Test
    fun largestMarker_shouldReturnTheMapForASingleBuilding() {
        assertEquals(272.0, MapLayout.largestMarker(listOf(MapPoint(0.5, 0.5)), 272.0, 12.0), 1e-9)
    }

    private fun assertSmallestGapAtLeast(positions: List<MapPoint>, mapSize: Double, size: Double, gap: Double) {
        val usable = mapSize - size
        for (first in positions.indices) {
            for (second in first + 1 until positions.size) {
                val apartX = abs(positions[first].x - positions[second].x) * usable - size
                val apartY = abs(positions[first].y - positions[second].y) * usable - size
                val apart = max(apartX, apartY)
                assertTrue("markers $first and $second are $apart dp apart", apart >= gap - 1e-9)
            }
        }
    }
}
