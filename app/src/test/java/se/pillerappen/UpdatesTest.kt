package se.pillerappen

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdatesTest {
    @Test fun parse() {
        assertEquals(listOf(1, 2, 3), Updates.parse("v1.2.3"))
        assertEquals(listOf(1, 0), Updates.parse("1.0-beta"))
    }

    @Test fun isNewer() {
        assertTrue(Updates.isNewer("v1.0.1", "1.0.0"))
        assertTrue(Updates.isNewer("1.10.0", "1.9.9"))
        assertTrue(Updates.isNewer("2", "1.9"))
        assertFalse(Updates.isNewer("1.0.0", "1.0.0"))
        assertFalse(Updates.isNewer("v1.0", "1.0.0"))
        assertFalse(Updates.isNewer("0.9.9", "1.0.0"))
    }
}
