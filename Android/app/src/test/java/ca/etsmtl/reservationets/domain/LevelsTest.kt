package ca.etsmtl.reservationets.domain

import ca.etsmtl.reservationets.domain.time.TimeText

import org.junit.Assert.assertEquals
import org.junit.Test

class LevelsTest {
    private val crowding = TestData.RULES.crowding
    private val noise = TestData.RULES.noise

    @Test
    fun crowding_shouldSwitchExactlyAtTheThresholds() {
        assertEquals(CrowdingLevel.CALM, Crowding.levelOf(0.49, crowding))
        assertEquals(CrowdingLevel.MODERATE, Crowding.levelOf(0.5, crowding))
        assertEquals(CrowdingLevel.MODERATE, Crowding.levelOf(0.79, crowding))
        assertEquals(CrowdingLevel.FULL, Crowding.levelOf(0.8, crowding))
        assertEquals(CrowdingLevel.FULL, Crowding.levelOf(1.2, crowding))
    }

    @Test
    fun noise_shouldSwitchExactlyAtTheThresholds() {
        assertEquals(NoiseLevel.SILENT, Noise.levelOf(39.9, noise))
        assertEquals(NoiseLevel.QUIET, Noise.levelOf(40.0, noise))
        assertEquals(NoiseLevel.LIVELY, Noise.levelOf(50.0, noise))
        assertEquals(NoiseLevel.LOUD, Noise.levelOf(60.0, noise))
    }

    @Test
    fun noiseEstimate_shouldAddOneAndAHalfDecibelPerPerson() {
        val room = TestData.room(occupants = 10, noiseDb = 45.0)

        assertEquals(48.0, Noise.estimate(room, 12), 0.001)
        assertEquals(Noise.MIN_DB, Noise.estimate(room, 0).coerceAtLeast(Noise.MIN_DB), 0.001)
    }

    @Test
    fun crowdingSummary_shouldUseSumOfOccupantsOverSumOfCapacity() {
        val building = TestData.building()
        val small = Availability.evaluate(
                TestData.room(capacityMax = 10, occupants = 9), building, 9, emptyList(), TestData.tuesdayAt(10, 0),
                TestData.RULES)
        val large = Availability.evaluate(
                TestData.room(id = "B-2510", capacityMax = 30, occupants = 3), building, 3, emptyList(),
                TestData.tuesdayAt(10, 0), TestData.RULES)

        // (9 + 3) / (10 + 30) = 30 %
        val summary = Crowding.summarize(listOf(small, large), crowding)

        assertEquals(30, summary.percent)
        assertEquals(CrowdingLevel.CALM, summary.level)
    }

    @Test
    fun timeText_shouldWriteFrenchTimes() {
        assertEquals("14 h 32", TimeText.clock(TestData.time("14:32")))
        assertEquals("9 h 05", TimeText.clock(TestData.time("09:05")))
        assertEquals("45 min", TimeText.duration(45))
        assertEquals("2 h", TimeText.duration(120))
        assertEquals("1 h 58", TimeText.duration(118))
        assertEquals("0 min", TimeText.duration(-5))
    }
}
