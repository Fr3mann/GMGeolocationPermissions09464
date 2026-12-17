package ru.gr09462.geolocationpermissions09_46x

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import ru.gr09462.geolocationpermissions09_46x.ui.formatCoordinate
import ru.gr09462.geolocationpermissions09_46x.ui.formatDistance
import java.util.Locale

class WalkFormattersTest {
    private lateinit var originalLocale: Locale

    @Before
    fun setUp() {
        originalLocale = Locale.getDefault()
        Locale.setDefault(Locale.US)
    }

    @After
    fun tearDown() {
        Locale.setDefault(originalLocale)
    }

    @Test
    fun distanceUsesMetersBelowOneKilometer() {
        assertEquals("999 м", formatDistance(999.4))
    }

    @Test
    fun distanceUsesKilometersAboveThreshold() {
        assertEquals("1.50 км", formatDistance(1_500.0))
    }

    @Test
    fun coordinateHasFiveFractionDigits() {
        assertEquals("55.12346", formatCoordinate(55.123456))
    }
}
