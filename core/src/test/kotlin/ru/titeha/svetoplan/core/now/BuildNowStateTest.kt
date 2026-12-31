package ru.titeha.svetoplan.core.now

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.titeha.svetoplan.core.astro.AlmanacEphemeris
import ru.titeha.svetoplan.core.astro.Observer
import ru.titeha.svetoplan.core.now.BuildNowState.buildNowState
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs

/**
 * Тесты чистой функции [buildNowState] (карточка M1-04a).
 *
 * Состояние проверяется без корутин/Android: логика — чистая функция в `:core`. Эталонные
 * солнечные события и интервалы — из M1-02b/M1-02c (допуск ±2 мин для событий, для длины
 * местных суток — точно). Окно суток берётся той же функцией [BuildNowState.localDayWindow], что
 * и в production, поэтому тест реально проверяет «сутки в поясе места через ZonedDateTime».
 */
class BuildNowStateTest {

  private val ephemeris = AlmanacEphemeris
  private val mskZone = ZoneId.of("Europe/Moscow")
  // Europe/Murmansk отсутствует в tz-данных некоторых JDK; Мурманск сейчас UTC+3 (как Москва),
  // поэтому для местных суток пояс эквивалентен — полярные null-события от зоны не зависят.
  private val murZone = ZoneId.of("Europe/Moscow")
  private val vladZone = ZoneId.of("Asia/Vladivostok")
  private val berlinZone = ZoneId.of("Europe/Berlin")

  private val moscow = Observer(55.7558, 37.6173, 150.0)
  private val murmansk = Observer(68.9585, 33.0827)

  /** Событие non-null и в пределах ±2 мин (120 000 мс) от эталона [expectedUtc]. */
  private fun assertWithin2min(expectedUtc: Instant, actual: Instant?) {
    assertNotNull("expected event within 2 min of $expectedUtc but was $actual", actual)
    val delta = abs(requireNotNull(actual).toEpochMilli() - expectedUtc.toEpochMilli())
    assertTrue("Δ ${delta / 1000} с > 120 с для $expectedUtc: фактически $actual", delta <= 120_000L)
  }

  // ---------------------------------------------------------------------------
  // Москва 24.12.2026 — сверка с эталоном M1-02b/M1-02c.
  // ---------------------------------------------------------------------------

  @Test
  fun moscow_24_12_sunEventsMatchReference() {
    val date = LocalDate.parse("2026-12-24")
    val now = Instant.parse("2026-12-24T12:00:00Z")

    val st = buildNowState(ephemeris, date, mskZone, moscow, 1.7, now)

    assertFalse(st.noPoint)
    assertFalse(st.outOfRange)
    assertNotNull(st.sunEvents)
    val se = requireNotNull(st.sunEvents)
    // M1-02b: восход 08:58 / закат 15:59 / полдень 12:29 MSK (±2 мин).
    assertWithin2min(Instant.parse("2026-12-24T08:58:00+03:00"), se.rise)
    assertWithin2min(Instant.parse("2026-12-24T15:59:00+03:00"), se.set)
    assertWithin2min(Instant.parse("2026-12-24T12:29:00+03:00"), se.noon)
  }

  @Test
  fun moscow_24_12_goldenAndBlueNonEmpty() {
    val date = LocalDate.parse("2026-12-24")
    val now = Instant.parse("2026-12-24T12:00:00Z")

    val st = buildNowState(ephemeris, date, mskZone, moscow, 1.7, now)

    // M1-02c: Москва 24.12 — 2 золотых и 2 синих интервала.
    assertEquals("золотой час: 2 интервала", 2, st.goldenWindows.size)
    assertEquals("синий час: 2 интервала", 2, st.blueWindows.size)
    // Все интервалы строго возрастающие (инвариант TimeInterval).
    for (w in st.goldenWindows + st.blueWindows) {
      assertTrue("интервал должен быть [start < end]: $w", w.start < w.end)
    }
    assertNotNull(st.sunPosition)
  }

  // ---------------------------------------------------------------------------
  // Смена даты и пояса.
  // ---------------------------------------------------------------------------

  @Test
  fun dateChangeChangesState() {
    val now = Instant.parse("2026-12-24T12:00:00Z")
    val a = buildNowState(ephemeris, LocalDate.parse("2026-12-24"), mskZone, moscow, 1.7, now)
    val b = buildNowState(ephemeris, LocalDate.parse("2026-12-25"), mskZone, moscow, 1.7, now)

    assertEquals(LocalDate.parse("2026-12-25"), b.date)
    assertFalse(a.noPoint && b.noPoint)
    // Разные дни — разное время восхода (состояние действительно пересчитывается).
    assertNotNull("восход дня A", a.sunEvents?.rise)
    assertNotNull("восход дня B", b.sunEvents?.rise)
    val ar = requireNotNull(a.sunEvents)
    val br = requireNotNull(b.sunEvents)
    assertFalse("восход должен измениться с датой", ar.rise == br.rise)
  }

  @Test
  fun zoneChangeShiftsDayWindow() {
    val date = LocalDate.parse("2026-12-24")
    // Москва (UTC+3) → Владивосток (UTC+10): местные сутки сдвигаются на 7 ч. Местная
    // ночь во Владивостоке наступает раньше в UTC, поэтому mosStart – vladStart = +7 ч.
    val mosStart = BuildNowState.localDayWindow(date, mskZone).first
    val vladStart = BuildNowState.localDayWindow(date, vladZone).first
    assertEquals("Moscow/Vladivostok differ by 7 ч", Duration.ofHours(7),
      Duration.between(vladStart, mosStart))
  }

  // ---------------------------------------------------------------------------
  // Нет точки.
  // ---------------------------------------------------------------------------

  @Test
  fun noPointWhenObserverNull() {
    val date = LocalDate.parse("2026-12-24")
    val now = Instant.parse("2026-12-24T12:00:00Z")

    val st = buildNowState(ephemeris, date, mskZone, observer = null, eyeHeightM = 1.7, nowInstant = now)

    assertTrue("без точки: noPoint должен быть true", st.noPoint)
    assertNull("без точки: sunEvents null", st.sunEvents)
    assertNull("без точки: moonInfo null", st.moonInfo)
    assertNull("без точки: sunPosition null", st.sunPosition)
    assertTrue("без точки: золотой час пуст", st.goldenWindows.isEmpty())
    assertTrue("без точки: синий час пуст", st.blueWindows.isEmpty())
    assertNull("без точки: point null", st.point)
    assertEquals("без точки: дата/пояс сохранены", date, st.date)
    assertEquals(mskZone, st.zoneId)
    assertEquals(now, st.nowInstant)
  }

  // ---------------------------------------------------------------------------
  // DL-20: вне диапазона дат — без исключений.
  // ---------------------------------------------------------------------------

  @Test
  fun outOfRange_2101_noException() {
    val date = LocalDate.parse("2101-01-01")
    val now = Instant.parse("2101-01-01T00:00:00Z")

    // Функция не должна выбрасывать исключение вне зависимости от пути детекции.
    val st = buildNowState(ephemeris, date, mskZone, moscow, 1.7, now)

    assertTrue("2101-01-01: outOfRange должен быть true", st.outOfRange)
    assertFalse(st.noPoint)
    // Значения — пустые состояния almanac, а не выдуманные данные и не 00:00.
    assertNull("вне диапазона: sunPosition null", st.sunPosition)
    assertNull(" вне диапазона: moonInfo null", st.moonInfo)
    assertEquals("вне диапазона: интервалы пустые", 0, st.goldenWindows.size + st.blueWindows.size)
  }

  // ---------------------------------------------------------------------------
  // Полярные условия: Мурманск 21.06 — null-события сохраняются.
  // ---------------------------------------------------------------------------

  @Test
  fun murmansk_21_06_polarDayPreservesNulls() {
    val date = LocalDate.parse("2026-06-21")
    val now = Instant.parse("2026-06-21T12:00:00Z")

    val st = buildNowState(ephemeris, date, murZone, murmansk, 1.7, now)

    assertFalse(st.noPoint)
    assertFalse(st.outOfRange)
    assertNotNull("полярный день: sunEvents не null (объект создан)", st.sunEvents)
    val se = requireNotNull(st.sunEvents)
    assertNull("полярный день: восход null", se.rise)
    assertNull("полярный день: закат null", se.set)
  }

  // ---------------------------------------------------------------------------
  // Berlin 29.03.2026 — местные сутки 23 ч (перевод часов вперёд, DST).
  // ---------------------------------------------------------------------------

  @Test
  fun berlin_29_03_dayIs23h() {
    val date = LocalDate.parse("2026-03-29")
    assertEquals(
      "Berlin 29.03.2026 — местные сутки 23 ч",
      23.0,
      BuildNowState.dayLengthHours(date, berlinZone),
      1e-9,
    )

    // Окно суток через ZonedDateTime охватывает UTC-полночь этого дня (перевод 02:00 → 03:00 CEST).
    val window = BuildNowState.localDayWindow(date, berlinZone)
    val midnightUtc = Instant.parse("2026-03-29T00:00:00Z")
    assertTrue(
      "окно охватывает UTC-полночь 29.03",
      midnightUtc >= window.first && midnightUtc < window.second,
    )
  }

  // ---------------------------------------------------------------------------
  // DL-20: границы диапазона дат включительно (2000–2100).
  // ---------------------------------------------------------------------------

  @Test
  fun boundaryStartYear2000InRange() {
    val date = LocalDate.parse("2000-01-01")
    val now = Instant.parse("2000-01-01T12:00:00Z")

    val st = buildNowState(ephemeris, date, mskZone, moscow, 1.7, now)

    // START_YEAR включительно: 2000 не < START_YEAR и sunPosition в диапазоне almanac.
    assertFalse("2000-01-01 входит в диапазон: outOfRange должен быть false", st.outOfRange)
    assertFalse(st.noPoint)
  }

  @Test
  fun boundaryYearBeforeStartOutOfRange() {
    val date = LocalDate.parse("1999-12-31")
    val now = Instant.parse("1999-12-31T12:00:00Z")

    val st = buildNowState(ephemeris, date, mskZone, moscow, 1.7, now)

    assertTrue("1999-12-31 вне диапазона: outOfRange должен быть true", st.outOfRange)
    assertFalse(st.noPoint)
  }

  @Test
  fun boundaryEndYear2100InRangeAndRiseNotNull() {
    val date = LocalDate.parse("2100-12-31")
    val now = Instant.parse("2100-12-31T12:00:00Z")

    val st = buildNowState(ephemeris, date, mskZone, moscow, 1.7, now)

    // END_YEAR включительно: 2100 не > END_YEAR; sunPosition в диапазоне almanac (Success).
    assertFalse("2100-12-31 входит в диапазон: outOfRange должен быть false", st.outOfRange)
    assertFalse(st.noPoint)
    assertNotNull("2100-12-31: восход посчитан (не null)", st.sunEvents?.rise)
  }
}
