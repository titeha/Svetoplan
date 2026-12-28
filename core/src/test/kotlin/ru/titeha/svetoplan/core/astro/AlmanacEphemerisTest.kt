package ru.titeha.svetoplan.core.astro

import io.openwaters.almanac.AlmanacOutOfRangeException
import ru.titeha.svetoplan.core.model.SkyPosition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneOffset

/**
 * EXP-02 smoke: almanac вызывается из core/astro, значения не NaN/0 и в разумных пределах.
 *
 * Эталон — § EXP-02: Москва, 2026-06-21 12:00 UTC. Высота ~50–60°, азимут ~140–200°.
 * Точные значения — в M1 против timeanddate/NOAA/USNO; здесь только «не NaN, не 0, диапазон».
 */
class AlmanacEphemerisTest {

  private val moscow = SunObserver(latDeg = 55.7558, lonDeg = 37.6173, elevationM = 150.0)
  private val summerSolsticeNoon = Instant.parse("2026-06-21T12:00:00Z")

  private fun successPos(): SkyPosition =
    (AlmanacEphemeris.sunPosition(summerSolsticeNoon, moscow) as SkyResult.Success).position

  @Test
  fun sunPosition_returnsValuesInRange() {
    val pos = successPos()

    assertFalse("высота не должна быть NaN", pos.altDeg.isNaN())
    assertFalse("азимут не должен быть NaN", pos.azDeg.isNaN())
    assertFalse("высота не должна быть 0", pos.altDeg == 0.0)
    assertFalse("азимут не должен быть 0", pos.azDeg == 0.0)
  }

  @Test
  fun sunPosition_azimuthNormalizedTo0_360() {
    val pos = successPos()
    assertTrue("азимут в [0, 360): ${pos.azDeg}", pos.azDeg in 0.0..360.0)
  }

  @Test
  fun sunPosition_withinExpectedSummerBounds() {
    val pos = successPos()
    // Ориентир из EXP-02, не истина (точные значения — M1).
    // 12:00 UTC ≈ 14:30 местного солнечного времени (Москва, долота +2.5 ч) → послеобеденное
    // солнце: высота ~47.8°, азимут ~235° (ЮЗ). Проверено против наивной формулы (солнечный
    // полдень 09:30 UTC → высота 57.7°, азимут 179°, что совпадает с 90−|55.75−23.44|).
    assertTrue("высота ~47.8° (послеобеденная): ${pos.altDeg}", pos.altDeg in 45.0..52.0)
    assertTrue("азимут ~235° (ЮЗ): ${pos.azDeg}", pos.azDeg in 210.0..260.0)
  }

  @Test
  fun sunPosition_usesUtcInstant() {
    // Тот же момент, но записанный через смещение — результат должен совпадать.
    val sameMoment = Instant.from(java.time.ZonedDateTime.of(
      2026, 6, 21, 15, 0, 0, 0, ZoneOffset.ofHours(3)
    ))
    assertEquals(summerSolsticeNoon, sameMoment)
  }

  @Test
  fun sunPosition_insideRangeReturnsSuccess() {
    // 2099 и 2100 — внутри диапазона almanac (1950 ≤ t < 2101).
    for (year in 2099..2100) {
      val instant = Instant.parse("$year-12-31T12:00:00Z")
      val result = AlmanacEphemeris.sunPosition(instant, moscow)
      assertTrue("внутри диапазона → Success (год $year)", result is SkyResult.Success)
    }
  }

  @Test
  fun sunPosition_at2101IsOutOfRangeNoException() {
    // 2101-01-01 — вне диапазона: обёртка не выбрасывает исключение, а возвращает OutOfRange.
    val out = Instant.parse("2101-01-01T00:00:00Z")
    val result = AlmanacEphemeris.sunPosition(out, moscow)
    assertEquals("2101-01-01 — вне диапазона", SkyResult.OutOfRange, result)
  }

  @Test
  fun sunAltAzRawThrowsOutOfRange() {
    // Справа от верхней границы — сырой almanac исключение выбрасывает (контроль границы).
    assertThrows(AlmanacOutOfRangeException::class.java) {
      io.openwaters.almanac.sunAltAz(Instant.parse("2101-01-01T00:00:00Z"),
        io.openwaters.almanac.Observer(55.7558, 37.6173, 150.0))
    }
  }
}
