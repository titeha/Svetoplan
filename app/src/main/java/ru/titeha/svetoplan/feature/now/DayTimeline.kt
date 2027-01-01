package ru.titeha.svetoplan.feature.now

import ru.titeha.svetoplan.core.model.SunEvents
import ru.titeha.svetoplan.core.model.TimeInterval
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Тип сегмента полосы дня — соответствует легенде 05-UI-UX.md §4.4. */
enum class SegmentType {
  NIGHT,       // астрономическая ночь (солнце ниже −18°)
  ASTRONOMICAL, // астрономические сумерки (−18°…−12°)
  NAUTICAL,    // навигационные сумерки (−12°…−6°)
  BLUE,        // синий час (−6°…−4°), совпадает с blue-интервалами состояния
  CIVIL,       // гражданские сумерки (−4°…0°)
  GOLDEN,      // золотой час (0°…+6°, солнце над горизонтом)
  DAY;         // день (+6° и выше)
}

/** Один цветной отрезок полосы дня. */
data class DaySegment(
  val type: SegmentType,
  val start: Instant,
  val end: Instant,
)

/**
 * Чистые хелперы для «Полосы дня» (карточка M1-04c). Никаких Android- и almanac-вызовов: работаем
 * только над [java.time] и данными состояния ([SunEvents], golden/blue интервалы), поэтому функция
 * детально тестируется в app-юнит-тестах.
 */
internal object DayTimeline {

  /** Местные сутки [день 00:00, следующие 00:00) для [date] в [zoneId] — с учётом DST. */
  fun localDayWindow(date: LocalDate, zoneId: ZoneId): Pair<Instant, Instant> {
    val start = date.atStartOfDay(zoneId).toInstant()
    val end = date.plusDays(1).atStartOfDay(zoneId).toInstant()
    return start to end
  }

  /**
   * Маппинг «момент → доля полосы» в диапазоне [0, 1]. Доля относительно местных суток, поэтому
   длина суток учитывается автоматически — при переходе на летнее/зимнее время сутки 23–25 ч (через
   [zoneId]), а не фиксированные 86 400 с. Моменты за пределами суток прилипают к краям 0/1.
   */
  fun fractionOfBar(moment: Instant, dayStart: Instant, dayEnd: Instant): Float {
    if (moment <= dayStart) return 0f
    if (moment >= dayEnd) return 1f
    val totalMs = Duration.between(dayStart, dayEnd).toMillis()
    if (totalMs <= 0L) return 0.5f
    val fracMs = Duration.between(dayStart, moment).toMillis()
    return (fracMs.toDouble() / totalMs.toDouble()).toFloat().coerceIn(0f, 1f)
  }

  /**
   * Сегменты дня: ночь/астрономические/навигационные/синий/гражданские/золотой/день. Границы берём
   из [SunEvents] (сумерки + восход/закат) и golden/blue интервалов состояния; синий час и золотой
   час над горизонтом выведены из этих границ, поэтому сегменты не перекрываются и целиком
   покрывают сутки. Пустые пробелы (полярные случаи при null-границах) заполняются [SegmentType.NIGHT].
   */
  fun segments(
    date: LocalDate,
    zoneId: ZoneId,
    sunEvents: SunEvents?,
    golden: List<TimeInterval>,
    blue: List<TimeInterval> = emptyList(),
  ): List<DaySegment> {
    val (dayStart, dayEnd) = localDayWindow(date, zoneId)
    if (sunEvents == null) return listOf(DaySegment(SegmentType.NIGHT, dayStart, dayEnd))

    // Интервалы золотого часа: утренний (содержит восход) и вечерний (содержит закат).
    val morningGolden = golden.firstOrNull { it.start <= sunEvents.rise && it.end >= sunEvents.rise }
    val eveningGolden = golden.firstOrNull { it.start <= sunEvents.set && it.end >= sunEvents.set }

    // Границы 4°/6° из золотых интервалов (если золотого часа нет — соответствующие сегменты пропускаются).
    val goldenLowerMorning = morningGolden?.start?.coerceIn(dayStart, dayEnd)
    val goldenUpperMorning = morningGolden?.end?.coerceIn(dayStart, dayEnd)
    val goldenUpperEvening = eveningGolden?.start?.coerceIn(dayStart, dayEnd)
    val goldenLowerEvening = eveningGolden?.end?.coerceIn(dayStart, dayEnd)

    val se = sunEvents
    val out = mutableListOf<DaySegment>()

    fun add(type: SegmentType, start: Instant?, end: Instant?) {
      if (start != null && end != null && start < end) {
        out.add(DaySegment(type, start.coerceIn(dayStart, dayEnd), end.coerceIn(dayStart, dayEnd)))
      }
    }

    // Утро по высотным полосам (солнце поднимается).
    add(SegmentType.NIGHT, dayStart, se.astroDawn)
    add(SegmentType.ASTRONOMICAL, se.astroDawn, se.nauticalDawn)
    add(SegmentType.NAUTICAL, se.nauticalDawn, se.civilDawn)
    add(SegmentType.BLUE, se.civilDawn, goldenLowerMorning)
    add(SegmentType.CIVIL, goldenLowerMorning, se.rise)
    add(SegmentType.GOLDEN, se.rise, goldenUpperMorning)
    add(SegmentType.DAY, goldenUpperMorning, goldenUpperEvening)

    // Вечер по высотным полосам (солнце опускается).
    add(SegmentType.GOLDEN, goldenUpperEvening, se.set)
    add(SegmentType.CIVIL, se.set, goldenLowerEvening)
    add(SegmentType.BLUE, goldenLowerEvening, se.civilDusk)
    add(SegmentType.NAUTICAL, se.civilDusk, se.nauticalDusk)
    add(SegmentType.ASTRONOMICAL, se.nauticalDusk, se.astroDusk)
    add(SegmentType.NIGHT, se.astroDusk, dayEnd)

    return fillGaps(out, dayStart, dayEnd)
  }

  /** Сливает соседние сегменты одного типа и заполняет пробелы [SegmentType.NIGHT]. */
  private fun fillGaps(segments: List<DaySegment>, dayStart: Instant, dayEnd: Instant): List<DaySegment> {
    if (segments.isEmpty()) return listOf(DaySegment(SegmentType.NIGHT, dayStart, dayEnd))
    val sorted = segments.sortedBy { it.start }
    val result = mutableListOf<DaySegment>()
    var cursor = dayStart
    for (seg in sorted) {
      if (seg.start > cursor) {
        result.add(DaySegment(SegmentType.NIGHT, cursor, seg.start))
      }
      cursor = maxOf(cursor, seg.end)
      val last = result.lastOrNull()
      if (last != null && last.type == seg.type && last.end == seg.start) {
        result[result.size - 1] = last.copy(end = seg.end)
      } else {
        result.add(seg)
      }
    }
    if (cursor < dayEnd) result.add(DaySegment(SegmentType.NIGHT, cursor, dayEnd))
    return result
  }
}
