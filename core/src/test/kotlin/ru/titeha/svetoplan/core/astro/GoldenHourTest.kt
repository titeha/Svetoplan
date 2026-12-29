package ru.titeha.svetoplan.core.astro

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.titeha.svetoplan.core.model.TimeInterval
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.math.abs

class GoldenHourTest {

  /** Часовой пояс эталонов в карточке — MSK (UTC+3). */
  private val msk = ZoneOffset.ofHours(3)

  private val murmansk = Observer(68.9585, 33.0827)
  private val moscow = Observer(55.7558, 37.6173)
  private val svalbard = Observer(78.0, 15.0)

  private val eph: Ephemeris = AlmanacEphemeris


  /** Локальные сутки (полночь по месту) как Pair<start, end>; end exclusive. */
  private fun localDay(dateLocal: String): Pair<Instant, Instant> {
    val ld = LocalDate.parse(dateLocal)
    val start = ld.atTime(0, 0).toInstant(msk)
    val end = ld.plusDays(1).atTime(0, 0).toInstant(msk)
    return start to end
  }

  /** Ожидаемый локальный момент (дата + ЧЧ:ММ в MSK) в UTC. */
  private fun localInstant(dateLocal: String, hhmm: String): Instant {
    val ld = LocalDate.parse(dateLocal)
    val parts = hhmm.split(":")
    return ld.atTime(parts[0].toInt(), parts[1].toInt()).toInstant(msk)
  }

  /** Интервал в виде «ЧЧ:ММ–ЧЧ:ММ» в MSK (для отчёта и сообщений об ошибках). */
  private fun TimeInterval.show(): String {
    val a = fmt(start)
    val b = fmt(end)
    return "$a–$b"
  }

  private fun fmt(instant: Instant): String {
    val dt = instant.atOffset(msk)
    return String.format("%02d:%02d", dt.hour, dt.minute)
  }

  private fun assertIntervalNear(
    label: String,
    interval: TimeInterval,
    dateLocal: String,
    startHHMM: String,
    endHHMM: String,
    toleranceMs: Long = 3 * 60 * 1000,
  ) {
    val s = localInstant(dateLocal, startHHMM)
    val e = localInstant(dateLocal, endHHMM)
    val ds = abs(interval.start.toEpochMilli() - s.toEpochMilli())
    val de = abs(interval.end.toEpochMilli() - e.toEpochMilli())
    assertTrue("$label start: ${interval.show()} vs $startHHMM (Δ ${ds / 1000} с)", ds <= toleranceMs)
    assertTrue("$label end: ${interval.show()} vs $endHHMM (Δ ${de / 1000} с)", de <= toleranceMs)
  }

  // ---------------------------------------------------------------------------
  // Эталоны из карточки M1-02c (±3 мин).
  // ---------------------------------------------------------------------------

  @Test
  fun murmansk_21_dec_golden_one_interval() {
    val (start, end) = localDay("2026-12-21")
    val windows = GoldenHour.windows(eph, start, end, murmansk, GoldenHourMode.PHOTO_PILLS)
    assertEquals("Murmansk 21.12 golden: количество интервалов", 1, windows.size)
    assertIntervalNear("Murmansk 21.12 golden", windows[0], "2026-12-21", "11:11", "14:21")
  }

  @Test
  fun moscow_24_dec_golden_photoPills_two_intervals() {
    val (start, end) = localDay("2026-12-24")
    val windows = GoldenHour.windows(eph, start, end, moscow, GoldenHourMode.PHOTO_PILLS)
    assertEquals("Moscow 24.12 golden: количество интервалов", 2, windows.size)
    assertIntervalNear("Moscow 24.12 golden #1", windows[0], "2026-12-24", "08:30", "10:17")
    assertIntervalNear("Moscow 24.12 golden #2", windows[1], "2026-12-24", "14:42", "16:29")
  }

  @Test
  fun moscow_24_dec_golden_classic_narrower_than_photoPills() {
    val (start, end) = localDay("2026-12-24")
    val photo = GoldenHour.windows(eph, start, end, moscow, GoldenHourMode.PHOTO_PILLS)
    val classic = GoldenHour.windows(eph, start, end, moscow, GoldenHourMode.CLASSIC)

    assertEquals("Moscow 24.12 classic: количество интервалов", 2, classic.size)
    // Обе режимы имеют общую верхнюю границу +6°: утро заканчивается и день начинается по
    // одному и тому же +6° пересечению. Разница только в нижней границе (0° у классики, -4° у
    // PhotoPills): на подъёме классика стартует позже, на спуске — заканчивается раньше.
    // Утро: старт позже, финиш общий (+6°).
    assertTrue(
      "classic #1 start ${classic[0].show()} must be after photo ${photo[0].show()}",
      classic[0].start > photo[0].start,
    )
    assertEquals(
      "classic #1 end == photo #1 end (общая +6°)",
      photo[0].end,
      classic[0].end,
    )
    // День: старт общий (+6°), финиш раньше (0° ниже -4° на спуске).
    assertEquals(
      "classic #2 start == photo #2 start (общая +6°)",
      photo[1].start,
      classic[1].start,
    )
    assertTrue(
      "classic #2 end ${classic[1].show()} must be before photo ${photo[1].show()}",
      classic[1].end < photo[1].end,
    )
  }

  @Test
  fun moscow_24_dec_blue_hour_before_and_after() {
    val (start, end) = localDay("2026-12-24")
    val windows = GoldenHour.blueWindows(eph, start, end, moscow)
    assertEquals("Moscow 24.12 blue: количество интервалов", 2, windows.size)

    // Синий час: один до восхода, второй после заката. Оба — внутри золотых интервалов по времени.
    val photo = GoldenHour.windows(eph, start, end, moscow, GoldenHourMode.PHOTO_PILLS)
    val dawn = photo[0].start
    val dusk = photo[1].end
    assertTrue(
      "blue #1 ${windows[0].show()} must be before dawn $dawn",
      windows[0].end <= dawn,
    )
    assertTrue(
      "blue #2 ${windows[1].show()} must be after dusk $dusk",
      windows[1].start >= dusk,
    )
  }

  // ---------------------------------------------------------------------------
  // Краевые случаи.
  // ---------------------------------------------------------------------------

  @Test
  fun dl20_out_of_range_returns_empty_list() {
    // 2101-01-01 — верхняя граница диапазона almanac (исключительно): вне диапазона.
    val (start, end) = localDay("2101-01-01")
    val golden = GoldenHour.windows(eph, start, end, murmansk, GoldenHourMode.PHOTO_PILLS)
    val blue = GoldenHour.blueWindows(eph, start, end, murmansk)
    assertTrue("DL-20 golden должен быть пустым", golden.isEmpty())
    assertTrue("DL-20 blue должен быть пустым", blue.isEmpty())
  }

  @Test
  fun polar_day_sun_above_plus6_has_no_golden_hour() {
    // Свальбард 78° с., 21.06: нижняя высота Солнца (~+11°) выше +6° → золотого часа нет.
    val (start, end) = localDay("2026-06-21")
    val windows = GoldenHour.windows(eph, start, end, svalbard, GoldenHourMode.PHOTO_PILLS)
    assertTrue("Полярный день: золотой час пуст", windows.isEmpty())
  }

  @Test
  fun no_degenerate_intervals() {
    val (start, end) = localDay("2026-12-24")
    val windows = GoldenHour.windows(eph, start, end, moscow, GoldenHourMode.PHOTO_PILLS)
    for (w in windows) {
      assertTrue("Интервал должен быть строго возрастающим: $w", w.start < w.end)
    }
  }

  // ---------------------------------------------------------------------------
  // Правило включения: нижняя включительно, верхняя exclusively.
  // ---------------------------------------------------------------------------

  @Test
  fun inclusion_rule_lower_inclusive_upper_exclusive() {
    // Диапазол золотого часа PhotoPills: -4° ... +6°.
    assertTrue("altitude == lower (−4) включается", GoldenHour.inBand(-4.0, -4.0, 6.0))
    assertTrue("altitude внутри (+2) включается", GoldenHour.inBand(2.0, -4.0, 6.0))
    // Верхняя граница (+6) exclusively: точка ровно на ней — не входит.
    assertFalse("altitude == upper (+6) не включается", GoldenHour.inBand(6.0, -4.0, 6.0))
    // Чуть выше нижней — включается; чуть ниже нижней — не включается.
    assertTrue("чуть выше lower включается", GoldenHour.inBand(-3.999, -4.0, 6.0))
    assertFalse("чуть ниже lower не включается", GoldenHour.inBand(-4.001, -4.0, 6.0))
  }

  @Test
  fun blue_hour_band_boundaries() {
    // Синий час: -6° ... -4°.
    assertTrue("blue lower (-6) включается", GoldenHour.inBand(-6.0, -6.0, -4.0))
    assertTrue("blue middle (-5) включается", GoldenHour.inBand(-5.0, -6.0, -4.0))
    assertFalse("blue upper (-4) не включается", GoldenHour.inBand(-4.0, -6.0, -4.0))
  }
}
