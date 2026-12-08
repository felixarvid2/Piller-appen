package se.pillerappen

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class DoseLogicTest {
    private val h = 60 * DoseLogic.MINUTE_MS
    private val para = Medicine("p", "Paracetamol", 4 * 60, 4)
    private val ipren = Medicine("i", "Ipren", 4 * 60, 3)
    private val t0 = 1_700_000_000_000L

    private fun doses(med: Medicine, vararg hours: Double) =
        hours.mapIndexed { i, hh -> Dose(i.toLong(), med.id, t0 + (hh * h).toLong()) }

    @Test fun neverTaken_canTakeNow() {
        assertNull(DoseLogic.nextAllowed(para, emptyList()))
    }

    @Test fun nextIsLastPlusInterval() {
        assertEquals(t0 + 4 * h, DoseLogic.nextAllowed(para, doses(para, 0.0)))
    }

    @Test fun otherMedicinesDoNotCount() {
        val d = doses(ipren, 0.0)
        assertNull(DoseLogic.nextAllowed(para, d))
        assertEquals(t0 + 4 * h, DoseLogic.nextAllowed(ipren, d))
    }

    @Test fun dailyMaxPushesNextDose() {
        // Fyra paracetamol med 4 h mellanrum: nästa först 24 h efter den första.
        val d = doses(para, 0.0, 4.0, 8.0, 12.0)
        assertEquals(t0 + 24 * h, DoseLogic.nextAllowed(para, d))
        // Ipren: tre doser, sedan 24 h efter den första.
        val i = doses(ipren, 0.0, 4.0, 8.0)
        assertEquals(t0 + 24 * h, DoseLogic.nextAllowed(ipren, i))
    }

    @Test fun dailyMaxOnlyCountsLast24h() {
        val d = doses(para, 0.0, 4.0, 8.0, 30.0)
        assertEquals(t0 + 34 * h, DoseLogic.nextAllowed(para, d))
    }

    @Test fun noMaxMeansOnlyInterval() {
        val med = Medicine("x", "X", 60, 0)
        val d = doses(med, 0.0, 1.0, 2.0, 3.0, 4.0, 5.0)
        assertEquals(t0 + 6 * h, DoseLogic.nextAllowed(med, d))
    }

    @Test fun countLast24h() {
        val d = doses(para, 0.0, 4.0, 20.0)
        assertEquals(3, DoseLogic.countLast24h(para, d, t0 + 21 * h))
        assertEquals(2, DoseLogic.countLast24h(para, d, t0 + 25 * h))
    }

    @Test fun warningWhenTooSoon() {
        val d = doses(para, 0.0)
        assertNotNull(DoseLogic.warningFor(para, d, t0 + 2 * h))
        assertNull(DoseLogic.warningFor(para, d, t0 + 4 * h))
        // Även en efterregistrerad dos som ligger för nära en senare dos ger varning.
        assertNotNull(DoseLogic.warningFor(para, d, t0 - 1 * h))
    }

    @Test fun warningWhenOverDailyMax() {
        val d = doses(ipren, 0.0, 4.0, 8.0)
        assertNotNull(DoseLogic.warningFor(ipren, d, t0 + 12 * h))
        assertNull(DoseLogic.warningFor(ipren, d, t0 + 24 * h))
    }

    @Test fun formatDuration() {
        assertEquals("4 h", Format.duration(4 * h))
        assertEquals("2 h 14 min", Format.duration(2 * h + 14 * DoseLogic.MINUTE_MS))
        assertEquals("1 min", Format.duration(30_000))
        assertEquals("1 h 30 min", Format.interval(90))
    }

    @Test fun formatClock() {
        val zone = ZoneId.of("Europe/Stockholm")
        val now = ZonedDateTime.of(2026, 12, 8, 14, 0, 0, 0, zone).toInstant().toEpochMilli()
        assertEquals("kl 18:00", Format.clock(now + 4 * h, now, zone))
        assertEquals("i morgon kl 02:00", Format.clock(now + 12 * h, now, zone))
        assertEquals("i går kl 22:00", Format.clock(now - 16 * h, now, zone))
    }
}
