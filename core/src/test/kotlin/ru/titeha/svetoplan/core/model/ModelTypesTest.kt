package ru.titeha.svetoplan.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

/**
 * Проверка конструирования и инвариантов типов модели: immutability (`val`),
 * полуоткрытый `[start, end)` интервал, null-события Солнца, порядок фаз Луны.
 */
class ModelTypesTest {

  private val t0 = Instant.parse("2026-06-21T00:00:00Z")
  private val t1 = Instant.parse("2026-06-21T06:00:00Z")

  @Test
  fun skyPosition_storesValues() {
    val p = SkyPosition(azDeg = 123.5, altDeg = 42.0)
    assertEquals(123.5, p.azDeg, 0.0)
    assertEquals(42.0, p.altDeg, 0.0)
  }

  @Test
  fun skyPosition_isDataClass() {
    assertEquals(SkyPosition(10.0, 20.0), SkyPosition(10.0, 20.0))
    assertFalse(SkyPosition(10.0, 20.0) == SkyPosition(10.0, 21.0))
  }

  @Test
  fun sunEvents_allFieldsNullWhenAbsent() {
    val e = SunEvents(null, null, null, null, null, null, null, null, null)
    assertFalse(e.rise != null)
    assertFalse(e.set != null)
    assertFalse(e.noon != null)
    assertFalse(e.civilDawn != null)
    assertFalse(e.civilDusk != null)
    assertFalse(e.nauticalDawn != null)
    assertFalse(e.nauticalDusk != null)
    assertFalse(e.astroDawn != null)
    assertFalse(e.astroDusk != null)
  }

  @Test
  fun sunEvents_partialFieldsPreserved() {
    val rise = Instant.parse("2026-06-21T03:44:00Z")
    val set = Instant.parse("2026-06-21T21:18:00Z")
    val e = SunEvents(rise = rise, set = set, noon = null,
      civilDawn = null, civilDusk = null, nauticalDawn = null, nauticalDusk = null,
      astroDawn = null, astroDusk = null)
    assertEquals(rise, e.rise)
    assertEquals(set, e.set)
    assertEquals(null, e.noon)
  }

  @Test
  fun moonInfo_storesValues() {
    val info = MoonInfo(fraction = 0.75, phaseAngleDeg = 90.0,
      phase = MoonPhase.WAXING_GIBBOUS, waxing = true)
    assertEquals(0.75, info.fraction, 0.0)
    assertEquals(90.0, info.phaseAngleDeg, 0.0)
    assertEquals(MoonPhase.WAXING_GIBBOUS, info.phase)
    assertTrue(info.waxing)
  }

  @Test
  fun moonPhase_hasEightValuesInOrder() {
    val expected = listOf(
      MoonPhase.NEW,
      MoonPhase.WAXING_CRESCENT,
      MoonPhase.FIRST_QUARTER,
      MoonPhase.WAXING_GIBBOUS,
      MoonPhase.FULL,
      MoonPhase.WANING_GIBBOUS,
      MoonPhase.LAST_QUARTER,
      MoonPhase.WANING_CRESCENT,
    )
    assertEquals("8 значений фаз, в правильном порядке", expected.size, MoonPhase.values().size)
    assertEquals(expected, listOf(*MoonPhase.values()))
  }

  @Test
  fun timeInterval_acceptsHalfOpen() {
    val interval = TimeInterval(start = t0, end = t1)
    assertEquals(t0, interval.start)
    assertEquals(t1, interval.end)
  }

  @Test
  fun timeInterval_rejectsStartEqualToEnd() {
    assertThrows(IllegalArgumentException::class.java) {
      TimeInterval(start = t0, end = t0)
    }
  }

  @Test
  fun timeInterval_rejectsStartAfterEnd() {
    assertThrows(IllegalArgumentException::class.java) {
      TimeInterval(start = t1, end = t0)
    }
  }

  @Test
  fun timeInterval_allowsMidnightCrossing() {
    // start/end — абсолютные Instant, переход через полночь допустим.
    val start = Instant.parse("2026-06-21T23:00:00Z")
    val end = Instant.parse("2026-06-22T01:00:00Z")
    val interval = TimeInterval(start = start, end = end)
    assertTrue(interval.start < interval.end)
  }
}
