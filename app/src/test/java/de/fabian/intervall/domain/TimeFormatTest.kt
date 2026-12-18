package de.fabian.intervall.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class TimeFormatTest {

    @Test
    fun formatierung() {
        assertEquals("0:00", formatDuration(0))
        assertEquals("0:05", formatDuration(5))
        assertEquals("1:00", formatDuration(60))
        assertEquals("59:59", formatDuration(3599))
        assertEquals("1:00:00", formatDuration(3600))
        assertEquals("1:39:59", formatDuration(5999))
        assertEquals("0:00", formatDuration(-3))
    }

    @Test
    fun aufrundung() {
        assertEquals(0, ceilSeconds(0))
        assertEquals(1, ceilSeconds(1))
        assertEquals(1, ceilSeconds(200))
        assertEquals(1, ceilSeconds(1000))
        assertEquals(2, ceilSeconds(1001))
        assertEquals(0, ceilSeconds(-50))
    }

    @Test
    fun schrittweite() {
        assertEquals(5, incrementTime(0))
        assertEquals(10, incrementTime(7))
        assertEquals(60, incrementTime(55))
        assertEquals(75, incrementTime(60))
        assertEquals(300, incrementTime(285))
        assertEquals(330, incrementTime(300))
        assertEquals(WorkoutConfig.MAX_SEC, incrementTime(5990))
    }

    @Test
    fun rueckwaerts() {
        assertEquals(0, decrementTime(0))
        assertEquals(0, decrementTime(5))
        assertEquals(5, decrementTime(7))
        assertEquals(55, decrementTime(60))
        assertEquals(60, decrementTime(75))
        assertEquals(285, decrementTime(300))
        assertEquals(300, decrementTime(330))
        assertEquals(1, decrementTime(5, min = 1))
    }
}
