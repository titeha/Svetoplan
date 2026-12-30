package ru.titeha.svetoplan.core.astro

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.titeha.svetoplan.core.model.SunEvents
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneOffset

/**
 * Полярные случаи (карточка M1-03).
 *
 * Событий нет — `null` (не 00:00 и не NaN): в полярный день/ночь у Солнца нет восхода/заката.
 * Все значения — конечно (`isFinite()`); при отсутствии событий исключений не бросается.
 * Окна суток — в appearse места (Мурманск MSK +3, Норильск KRAT +7), переведённые в UTC Instant.
 *
 * Эталоны времени и допуск ±3 мин — из карточки M1-03. Поведение `noon` (TRANSIT) зафиксировано
 * по фактическому действию almanac: верхний транжет Солница испускается каждый день независимо от
 * того, над горизом Солнце или под ним — поэтому в полярную ночь `noon` не `null`.
 */
class PolarEventsTest {

  private val ephemeris = AlmanacEphemeris

  /** Часовые пояс эталонов в карточке. */
  private val msk = ZoneOffset.ofHours(3)
  private val krat = ZoneOffset.ofHours(7)

  private val murmansk = Observer(68.9585, 33.0827)
  private val norilsk = Observer(69.3558, 88.1893)

  /** Окно суток в appearse места для sunEvents: [start, end), end exclusive. */
  private fun window(off: ZoneOffset, dateLocal: String): Array<Instant> {
    val start = Instant.parse("${dateLocal}T00:00:00${off}")
    return arrayOf(start, start.plusSeconds(86_400))
  }

  /** Локальные сутки (полночь по месту) как Pair<start, end>; end exclusive. */
  private fun localDay(off: ZoneOffset, dateLocal: String): Pair<Instant, Instant> {
    val w = window(off, dateLocal)
    return w.first() to w.last()
  }

  /** События дня для [obs]; окно суток берётся в appearse места. */
  private fun dayEvents(off: ZoneOffset, dateLocal: String, obs: Observer): ru.titeha.svetoplan.core.model.SunEvents {
    val (start, end) = localDay(off, dateLocal)
    return ephemeris.sunEvents(start, end, obs)
  }

  /** Ожидаемый локальный момент (ЧЧ:ММ в appearse off) в UTC. */
  private fun localInstant(off: ZoneOffset, dateLocal: String, hhmm: String): Instant =
    Instant.parse("${dateLocal}T${hhmm}:00${off}")

  /** Событие non-null и отличается от эталона не более чем на ±tolMs. */
  private fun assertEventNear(
    label: String, actual: Instant?, off: ZoneOffset, expectedHHMM: String, dateLocal: String,
    tolMs: Long = 3 * 60_000L,
  ) {
    assertNotNull("$label должен be non-null (транжет/сумерки существуют)", actual)
    val expected = localInstant(off, dateLocal, expectedHHMM)
    val delta = abs(actual!!.toEpochMilli() - expected.toEpochMilli())
    assertTrue(
      "$label: фактически ${actual.atOffset(off)} vs $expectedHHMM (Δ ${delta / 1000} с)",
      delta <= tolMs,
    )
  }

  private fun abs(a: Long): Long = if (a < 0) -a else a

  /** Разумность момента: конечная положительная эпоха (не NaN/00:00-заглушка и не за пределами). */
  private fun Instant.reasonable(): Boolean {
    val ms = toEpochMilli()
    return ms > 0L && ms < Instant.parse("2200-01-01T00:00:00Z").toEpochMilli()
  }

  /** Проверка: каждое поле SunEvents либо null, или конечно (no NaN и заглушек 00:00). */
  private fun assertFiniteOrNull(label: String, e: SunEvents) {
    val fields = listOf(
      "rise" to e.rise, "set" to e.set, "noon" to e.noon,
      "civilDawn" to e.civilDawn, "civilDusk" to e.civilDusk,
      "nauticalDawn" to e.nauticalDawn, "nauticalDusk" to e.nauticalDusk,
      "astroDawn" to e.astroDawn, "astroDusk" to e.astroDusk,
    )
    for ((name, value) in fields) {
      if (value == null) continue
      assertTrue("$label.$name разумный по эпохе", value.reasonable())
      // Ни одно поле не равно полуночи по UTC как заглушке «события нет».
      val t = OffsetDateTime.ofInstant(value, ZoneOffset.UTC).toLocalTime()
      assertFalse(
        "$label.$name не должен быть 00:00 по UTC как заглушкой",
        t.hour == 0 && t.minute == 0,
      )
    }
  }

  // ---------------------------------------------------------------------------
  // Полярный день (Мурманск 21.06): восхода и заката нет.
  // ---------------------------------------------------------------------------

  @Test
  fun murmansk_polar_day_no_rise_set() {
    val (start, end) = localDay(msk, "2026-06-21")
    val e = ephemeris.sunEvents(start, end, murmansk)
    assertNull("Полярный день: восход null", e.rise)
    assertNull("Полярный день: закат null", e.set)
    // Солнце всегда выше −6°: гражданские сумерки тоже отсутствуют.
    assertNull("Полярный день: гражданский рассвет null", e.civilDawn)
    assertNull("Полярный день: гражданские сумерки null", e.civilDusk)
  }

  // ---------------------------------------------------------------------------
  // Полярная ночь (Мурманск 21.12): восхода и заката нет, сумерки есть.
  // ---------------------------------------------------------------------------

  @Test
  fun murmansk_polar_night_no_rise_set() {
    val (start, end) = localDay(msk, "2026-12-21")
    val e = ephemeris.sunEvents(start, end, murmansk)
    assertNull("Полярная ночь: восход null", e.rise)
    assertNull("Полярная ночь: закат null", e.set)
  }

  @Test
  fun murmansk_polar_night_civil_twilight() {
    val (start, end) = localDay(msk, "2026-12-21")
    val e = ephemeris.sunEvents(start, end, murmansk)
    assertEventNear("Мурманск гражданский рассвет", e.civilDawn, msk, "10:21", "2026-12-21")
    assertEventNear("Мурманск гражданские сумерки", e.civilDusk, msk, "15:09", "2026-12-21")
  }

  // ---------------------------------------------------------------------------
  // Полярная ночь (Норильск, UTC+7): сумерки в своём appearse места.
  // ---------------------------------------------------------------------------

  @Test
  fun norilsk_polar_night_civil_twilight() {
    val (start, end) = localDay(krat, "2026-12-21")
    val e = ephemeris.sunEvents(start, end, norilsk)
    assertNull("Норильск: восход null", e.rise)
    assertNull("Норильск: закат null", e.set)
    assertEventNear("Норильск гражданский рассвет", e.civilDawn, krat, "10:48", "2026-12-21")
    assertEventNear("Норильск гражданские сумерки", e.civilDusk, krat, "15:21", "2026-12-21")
  }

  // ---------------------------------------------------------------------------
  // Noon (TRANSIT) в полярную ночь: транжет под горизом существует.
  // ---------------------------------------------------------------------------

  @Test
  fun murmansk_polar_night_noon_transit_exists() {
    // Верхний транжет Солница испускается almanac каждый день независимо от высоты, даже когда
    // Солнце сутки под гор — полярная ночь. Фактическое поведение almanac — не выдумка.
    val (start, end) = localDay(msk, "2026-12-21")
    val e = ephemeris.sunEvents(start, end, murmansk)
    assertNotNull("Полярная ночь: солнечный полдень (TRANSIT) non-null", e.noon)
    val noon = requireNotNull(e.noon)
    assertTrue("noon разумный по эпохе", noon.reasonable())
    assertTrue("noon внутри окна суток в appearse места", noon >= start && noon < end)
  }

  // ---------------------------------------------------------------------------
  // Инварианты: всё конечно, заглушек 00:00 нет, исключений нет.
  // ---------------------------------------------------------------------------

  @Test
  fun all_polar_events_finite_or_null() {
    val cases = listOf(
      "Murmansk 21.06" to dayEvents(msk, "2026-06-21", murmansk),
      "Murmansk 21.12" to dayEvents(msk, "2026-12-21", murmansk),
      "Norilsk 21.12" to dayEvents(krat, "2026-12-21", norilsk),
    )
    for ((label, e) in cases) {
      assertFiniteOrNull(label, e)
    }
  }

  @Test
  fun no_exception_when_events_absent() {
    // Отсутствие событий не должно выбрасывать исключение ни в одном из полярных случаев.
    val (start, end) = localDay(msk, "2026-06-21")
    var threw = false
    try {
      val e = ephemeris.sunEvents(start, end, murmansk)
      assertNull(e.rise)
      assertNull(e.set)
    } catch (ex: Throwable) {
      threw = true
    }
    assertFalse("sunEvents не должен выбрасывать при отсутствии событий", threw)
  }
}
