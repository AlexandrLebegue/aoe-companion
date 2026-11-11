package dev.proxboss.aoe.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class TimeFormatTest {
    @Test
    fun `age formatting never divides by zero on future or missing dates`() {
        val now = Instant.parse("2026-11-11T12:00:00Z")

        assertEquals("", TimeFormat.formatAge(null, now))
        assertEquals("à l'instant", TimeFormat.formatAge(now.plusSeconds(90), now))
        assertEquals("à l'instant", TimeFormat.formatAge(now, now))
        assertEquals("il y a 59s", TimeFormat.formatAge(now.minusSeconds(59), now))
        assertEquals("il y a 1 min", TimeFormat.formatAge(now.minusSeconds(61), now))
        assertEquals("il y a 2 min", TimeFormat.formatAge(now.minusSeconds(120), now))
    }
}
