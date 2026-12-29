package ru.titeha.svetoplan.core.astro

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.titeha.svetoplan.core.model.MoonPhase
import java.time.Instant
import java.time.ZoneOffset
import kotlin.math.abs

/**
 * Эталонные проверки Ephemeris по `02-TECH-SPEC.md` §4.3/§4.4 и карточке M1-02b.
 *
 * Все окна суток заданы в местном поясе Москвы (UTC+3) и переводятся в UTC: окно охватывает
 * UTC-полночь (например, московский 21.06 — это 20.06T21:00Z..21.06T21:00Z), что проверяет
 * требование «окно — сутки в поясе места, не UTC-сутки».
 *
 * Допуск на время — ±2 мин; допуск на высоту в полдень — в пределах ожидаемого диапазона 57–58°.
 */
class EphemerisTest {

  private val ephemeris = AlmanacEphemeris
  private val moscow = ZoneOffset.ofHours(3)
  private val moscowObserver = Observer(latDeg = 55.7558, lonDeg = 37.6173, elevationM = 150.0)

  /** Локальные часы/минуты момента в нужном поясе для сравнения с эталоном. */
  private fun Instant.msk(): String {
    val t = atZone(moscow).toLocalTime()
    return String.format("%02d:%02d", t.hour, t.minute)
  }

  /** Событие не null и отличается от эталона не более чем на ±2 минуты. */
  private fun assertWithin2min(expected: Instant, actual: Instant?) {
    assertNotNull("expected event within 2 min of $expected but was $actual", actual)
    val actualNotNull = requireNotNull(actual)
    assertTrue("expected event within 2 min of $expected but was $actual",
      abs(actualNotNull.toEpochMilli() - expected.toEpochMilli()) <= 120_000L)
  }

  private fun localDayMsK(date: String): Pair<Instant, Instant> {
    val start = Instant.parse("${date}T00:00:00+03:00")
    val end = start.plusSeconds(86_400)
    return start to end
  }

  @Test
  fun moscow_sunEvents_21_06() {
    val (start, end) = localDayMsK("2026-06-21")
    val e = ephemeris.sunEvents(start, end, moscowObserver)
    assertWithin2min(Instant.parse("2026-06-21T03:44:00+03:00"), e.rise)
    assertWithin2min(Instant.parse("2026-06-21T21:18:00+03:00"), e.set)
    assertWithin2min(Instant.parse("2026-06-21T12:31:00+03:00"), e.noon)
  }

  @Test
  fun moscow_sunEvents_24_12() {
    val (start, end) = localDayMsK("2026-12-24")
    val e = ephemeris.sunEvents(start, end, moscowObserver)
    assertWithin2min(Instant.parse("2026-12-24T08:58:00+03:00"), e.rise)
    assertWithin2min(Instant.parse("2026-12-24T15:59:00+03:00"), e.set)
    assertWithin2min(Instant.parse("2026-12-24T12:29:00+03:00"), e.noon)
  }

  @Test
  fun sochi_sunEvents_21_06() {
    val observer = Observer(latDeg = 43.5855, lonDeg = 39.7231, elevationM = 10.0)
    val (start, end) = localDayMsK("2026-06-21")
    val e = ephemeris.sunEvents(start, end, observer)
    assertWithin2min(Instant.parse("2026-06-21T04:39:00+03:00"), e.rise)
    assertWithin2min(Instant.parse("2026-06-21T20:06:00+03:00"), e.set)
  }

  @Test
  fun moscow_sunAltitude_noon_21_06() {
    // Полдень по Солнцу = транзит; высота в полдень ~57–58°.
    val noon = Instant.parse("2026-06-21T12:31:00+03:00")
    val pos = ephemeris.sunPosition(noon, moscowObserver)
    assertTrue("sunPosition must be Success", pos is SkyResult.Success)
    val alt = (pos as SkyResult.Success).position.altDeg
    assertTrue("expected altitude ~57–58° but was $alt", alt in 56.0..59.0)
  }

  @Test
  fun sunAltitudeEvents_21_06_hasRiseAndSet() {
    // 15° над горизонтом (без dip и рефракции): восход + закат за сутки.
    val (start, end) = localDayMsK("2026-06-21")
    val times = ephemeris.sunAltitudeEvents(start, end, moscowObserver, 15.0)
    assertEquals("expected 2 crossings (rise + set)", 2, times.size)
    assertTrue("rising event must precede falling event", times[0] < times[1])
  }

  @Test
  fun moonInfo_21_06_isFinite() {
    val info = requireNotNull(
      ephemeris.moonInfo(Instant.parse("2026-06-21T12:00:00Z")),
    ) { "moonInfo must be non-null for an in-range date" }
    assertTrue(info.fraction.isFinite())
    assertTrue(info.phaseAngleDeg.isFinite())
    assertTrue("доля освещённой части в 0..1", info.fraction in 0.0..1.0)
  }

  @Test
  fun moonPhaseOf_maps_octants() {
    // Октанты центрируются на точных фазах: 0 = новолуние (см. io.openwaters.almanac.Illumination).
    assertEquals(MoonPhase.NEW, AlmanacEphemeris.moonPhaseOf(0.0))
    assertEquals(MoonPhase.WAXING_CRESCENT, AlmanacEphemeris.moonPhaseOf(0.1))
    assertEquals(MoonPhase.FIRST_QUARTER, AlmanacEphemeris.moonPhaseOf(0.25))
    assertEquals(MoonPhase.WAXING_GIBBOUS, AlmanacEphemeris.moonPhaseOf(0.4))
    assertEquals(MoonPhase.FULL, AlmanacEphemeris.moonPhaseOf(0.5))
    assertEquals(MoonPhase.WANING_GIBBOUS, AlmanacEphemeris.moonPhaseOf(0.6))
    assertEquals(MoonPhase.LAST_QUARTER, AlmanacEphemeris.moonPhaseOf(0.75))
    assertEquals(MoonPhase.WANING_CRESCENT, AlmanacEphemeris.moonPhaseOf(0.9))
    assertEquals(MoonPhase.NEW, AlmanacEphemeris.moonPhaseOf(0.95))
  }

  @Test
  fun outOfRange_doesNotThrow() {
    // DL-20: 2101-01-01 вне диапазона almanac — ни один метод не должен выбрасывать.
    val instant = Instant.parse("2101-01-01T00:00:00Z")
    assertTrue(ephemeris.sunPosition(instant, moscowObserver) is SkyResult.OutOfRange)
    assertTrue(ephemeris.moonPosition(instant, moscowObserver) is SkyResult.OutOfRange)
    assertNull("moonInfo outside almanac range must be null (DL-20)", ephemeris.moonInfo(instant))

    // Окно суток, приходящееся за границу диапазона — тоже без выброса (null-события).
    val (start, end) = localDayMsK("2101-01-01")
    val e = ephemeris.sunEvents(start, end, moscowObserver)
    assertEquals("no sun events outside supported range", 0,
      listOf(e.rise, e.set, e.noon).count { it != null })
  }
}
