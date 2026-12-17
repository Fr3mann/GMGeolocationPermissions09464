package ru.gr09462.geolocationpermissions09_46x

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import ru.gr09462.geolocationpermissions09_46x.data.db.TrackPoint
import ru.gr09462.geolocationpermissions09_46x.data.location.WalkDistanceCalculator

@RunWith(AndroidJUnit4::class)
class WalkDistanceCalculatorTest {
    @Test
    fun totalDistanceUsesChronologicalOrder() {
        val start = TrackPoint(id = 1, walkId = 1, lat = 0.0, lon = 0.0, createdAt = 100L)
        val middle = TrackPoint(id = 2, walkId = 1, lat = 1.0, lon = 0.0, createdAt = 200L)
        val end = TrackPoint(id = 3, walkId = 1, lat = 2.0, lon = 0.0, createdAt = 300L)

        val total = WalkDistanceCalculator.totalDistanceMeters(listOf(end, start, middle))
        val expected = WalkDistanceCalculator.distanceMeters(start, middle) +
            WalkDistanceCalculator.distanceMeters(middle, end)

        assertEquals(expected, total, 0.001)
        assertEquals(221_148.0, total, 2_000.0)
    }

    @Test
    fun singlePointHasZeroDistance() {
        val point = TrackPoint(walkId = 1, lat = 55.75, lon = 37.61, createdAt = 100L)
        assertEquals(0.0, WalkDistanceCalculator.totalDistanceMeters(listOf(point)), 0.0)
    }
}
