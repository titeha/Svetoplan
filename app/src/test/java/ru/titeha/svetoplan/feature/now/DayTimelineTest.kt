package ru.titeha.svetoplan.feature.now

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.titeha.svetoplan.core.model.SunEvents
import ru.titeha.svetoplan.core.model.TimeInterval
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Тесты чистых хелпров «Полосы дня». Никаких Android- и almanac-вызовов. */
class DayTimelineTest {

  /** Фиксированный пояс — обычные сутки без перехода DST. */
  private val zone = ZoneId.of("+02:00")

  private fun normalDay(): Pair<Instant, Instant> =
    DayTimeline.localDayWindow(LocalDate.of(2023, 6, 15), zone)

  // ---- fractionOfBar: границы суток и DST-сутки ----

  @Test
  fun fractionOfBarMapsStartAndEndToZeroAndOne() {
    val (start, end) = normalDay()
    assertEquals(0.0, DayTimeline.fractionOfBar(start, start, end).toDouble(), 1e-6)
    assertEquals(1.0, DayTimeline.fractionOfBar(end, start, end).toDouble(), 1e-6)
    // Моменты за пределами суток прилипают к краям.
    assertEquals(0.0, DayTimeline.fractionOfBar(start.plus(Duration.ofHours(-1)), start, end).toDouble(), 1e-6)
    assertEquals(1.0, DayTimeline.fractionOfBar(end.plus(Duration.ofHours(1)), start, end).toDouble(), 1e-6)
  }

  @Test
  fun fractionOfBarMidpointIsHalf() {
    val (start, end) = normalDay()
    val totalMs = Duration.between(start, end).toMillis()
    assertEquals(0.5, DayTimeline.fractionOfBar(start.plus(Duration.ofMillis(totalMs / 2)), start, end).toDouble(), 1e-6)
  }

  @Test
  fun fractionOfBarIsDstAwareSpringDayIs23h() {
    // 2023-03-26 Europe/Berlin: переход на летнее время — местные сутки = 23 ч.
    val (start, end) = DayTimeline.localDayWindow(LocalDate.of(2023, 3, 26), ZoneId.of("Europe/Berlin"))
    assertEquals(23L, Duration.between(start, end).toHours())
    // 1/4 пути даёт долю 0.25, не 0.25*24/23 (иначе сутки были бы 24 ч).
    val totalMs = Duration.between(start, end).toMillis()
    assertEquals(0.25, DayTimeline.fractionOfBar(start.plus(Duration.ofMillis(totalMs / 4)), start, end).toDouble(), 1e-6)
  }

  @Test
  fun fractionOfBarIsDstAwareFallDayIs25h() {
    // 2023-10-29 Europe/Berlin: переход на зимнее время — местные сутки = 25 ч.
    val (start, end) = DayTimeline.localDayWindow(LocalDate.of(2023, 10, 29), ZoneId.of("Europe/Berlin"))
    assertEquals(25L, Duration.between(start, end).toHours())
    val totalMs = Duration.between(start, end).toMillis()
    assertEquals(0.25, DayTimeline.fractionOfBar(start.plus(Duration.ofMillis(totalMs / 4)), start, end).toDouble(), 1e-6)
  }

  // ---- segments: обычные сутки ----

  @Test
  fun segmentsCoverTheDayInHeightBands() {
    val (start, end) = normalDay()
    fun at(hours: Long): Instant = start.plus(Duration.ofHours(hours))

    val se = SunEvents(
      rise = at(8), set = at(16), noon = at(12),
      civilDawn = at(7), civilDusk = at(18),
      nauticalDawn = at(5), nauticalDusk = at(19),
      astroDawn = at(3), astroDusk = at(20),
    )
    val golden = listOf(
      TimeInterval(at(7).plus(Duration.ofMinutes(30)), at(9)),
      TimeInterval(at(15), at(17)),
    )

    val segs = DayTimeline.segments(LocalDate.of(2023, 6, 15), zone, se, golden)

    // Покрывают сутки целиком, без пропусков и перекрытий.
    assertEquals(start, segs.first().start)
    assertEquals(end, segs.last().end)
    for (i in 0 until segs.lastIndex) {
      assertEquals(segs[i].end, segs[i + 1].start)
    }
    // Порядок высотных полос: ночь → … → день → … → ночь.
    assertEquals(
      listOf(
        SegmentType.NIGHT, SegmentType.ASTRONOMICAL, SegmentType.NAUTICAL,
        SegmentType.BLUE, SegmentType.CIVIL, SegmentType.GOLDEN, SegmentType.DAY,
        SegmentType.GOLDEN, SegmentType.CIVIL, SegmentType.BLUE,
        SegmentType.NAUTICAL, SegmentType.ASTRONOMICAL, SegmentType.NIGHT,
      ),
      segs.map { it.type },
    )
  }

  // ---- segments: полярный случай (null) ----

  @Test
  fun segmentsNullEventsIsSingleNight() {
    val (start, end) = normalDay()
    val segs = DayTimeline.segments(LocalDate.of(2023, 6, 15), zone, null, emptyList())
    assertEquals(1, segs.size)
    assertEquals(SegmentType.NIGHT, segs[0].type)
    assertEquals(start, segs[0].start)
    assertEquals(end, segs[0].end)
  }

  // ---- segments: слияние соседних одинаковых сегментов ----

  @Test
  fun segmentsMergesAdjacentSameType() {
    val (start, end) = normalDay()
    fun at(hours: Long): Instant = start.plus(Duration.ofHours(hours))
    fun atAm(h: Int, m: Int): Instant =
      start.plus(Duration.ofHours(h.toLong())).plus(Duration.ofMinutes(m.toLong()))

    val se = SunEvents(
      rise = atAm(8, 0), set = atAm(16, 0), noon = atAm(12, 0),
      civilDawn = atAm(7, 0), civilDusk = atAm(18, 0),
      nauticalDawn = atAm(5, 0), nauticalDusk = atAm(19, 0),
      astroDawn = atAm(3, 0), astroDusk = atAm(20, 0),
    )
    // Золотые окна «накрывают» полдень: morning end == evening start == 15:00 → DAY пуст.
    val golden = listOf(
      TimeInterval(atAm(7, 30), atAm(15, 0)),
      TimeInterval(atAm(15, 0), atAm(17, 0)),
    )

    val segs = DayTimeline.segments(LocalDate.of(2023, 6, 15), zone, se, golden)
    // Два GOLDEN слились в один от восхода до заката.
    val goldens = segs.filter { it.type == SegmentType.GOLDEN }
    assertEquals(1, goldens.size)
    assertEquals(se.rise, goldens[0].start)
    assertEquals(se.set, goldens[0].end)
    // Day отсутствует.
    assertTrue(segs.none { it.type == SegmentType.DAY })
  }
}
