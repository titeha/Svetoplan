package ru.titeha.svetoplan.core.astro

import ru.titeha.svetoplan.core.model.TimeInterval
import java.time.Instant

/**
 * Режим определения золотого часа.
 *
 * @property lowerDeg нижняя граница диапазона высот Солнца, градусы
 * @property upperDeg верхняя граница диапазона высот Солнца, градусы
 */
enum class GoldenHourMode(
  val lowerDeg: Double,
  val upperDeg: Double,
) {
  /** -4 deg ... +6 deg (по PhotoPills, по умолчанию). */
  PHOTO_PILLS(-4.0, 6.0),

  /** 0 deg ... +6 deg (классическое определение). */
  CLASSIC(0.0, 6.0),
  ;
}

/** Нижняя граница синего часа, градусы (геометрический центр). */
private const val BLUE_LOWER_DEG = -6.0

/** Верхняя граница синего часа, градусы (геометрический центр). */
private const val BLUE_UPPER_DEG = -4.0

/**
 * Золотой и синий час - интервалы, когда Солнце находится в заданном диапазоне высот.
 *
 * Алгоритм (02-TECH-SPEC.md, п. 4.3): за сутки через [Ephemeris.sunAltitudeEvents] (геометрический
 * центр без рефракции и dip) берутся все моменты, когда Солнце пересекает нижнюю и верхнюю границы
 * диапазона; к ним добавляют начало и конец суток и оставляют отрезки, внутри которых Солнце в
 * диапазоне. Высота проверяется в середине каждого отрезка; правило включения - нижняя граница
 * включительно, верх исключительно (lowerDeg <= altDeg < upperDeg): если середина отрезка
 * попала ровно на границы диапазона, отрезок считается входящим только для нижней границы (для
 * верхней - исходящим).
 *
 * Границы и суток идут хронологическим порядком; каждый отрезок ограничен рамками местных суток
 * ([dayStart, dayEnd)) — интервал никогда не переходит через полночь: всё, что выходит за границы
 * окна, обрезается, поэтому интервал не разбивается на куски в соседних сутках. Вырожденные
 * отрезки (в т. ч. start == end после добавления границ суток) отбрасываются - [TimeInterval]
 * требует start < end.
 *
 * Если almanac вне диапазона поддерживаемых дат (DL-20), [Ephemeris.sunAltitudeEvents] возвращает
 * пустой список, а проверку высоты в середине возвращает [SkyResult.OutOfRange]; результат -
 * пустой список без исключений и без выдуманных значений.
 */
object GoldenHour {

  /**
   * Интервалы золотого часа за локальные сутки.
   *
   * @param dayStart начало локальных суток (полночь по месту), inclusive
   * @param dayEnd конец локальных суток (следующая полночь по месту), exclusive
   * @param mode режим определения (по умолчанию [GoldenHourMode.PHOTO_PILLS])
   * @return 0, 1 или 2 интервала; интервал находится внутри местных суток и не выходит за их
   * границы
   */
  fun windows(
    ephemeris: Ephemeris,
    dayStart: Instant,
    dayEnd: Instant,
    observer: Observer,
    mode: GoldenHourMode = GoldenHourMode.PHOTO_PILLS,
  ): List<TimeInterval> =
    windowsBetween(ephemeris, dayStart, dayEnd, observer, mode.lowerDeg, mode.upperDeg)

  /**
   * Интервалы синего часа за локальные сутки (-6 deg ... -4 deg).
   *
   * @param dayStart начало локальных суток (полночь по месту), inclusive
   * @param dayEnd конец локальных суток (следующая полночь по месту), exclusive
   * @return 0, 1 или 2 интервала; интервал находится внутри местных суток и не выходит за их
   * границы
   */
  fun blueWindows(
    ephemeris: Ephemeris,
    dayStart: Instant,
    dayEnd: Instant,
    observer: Observer,
  ): List<TimeInterval> =
    windowsBetween(ephemeris, dayStart, dayEnd, observer, BLUE_LOWER_DEG, BLUE_UPPER_DEG)

  private fun windowsBetween(
    ephemeris: Ephemeris,
    dayStart: Instant,
    dayEnd: Instant,
    observer: Observer,
    lowerDeg: Double,
    upperDeg: Double,
  ): List<TimeInterval> {
    // Нижняя и верхняя границы за сутки (хронологический порядок из almanac).
    val lowerCrossings = ephemeris.sunAltitudeEvents(dayStart, dayEnd, observer, lowerDeg)
    val upperCrossings = ephemeris.sunAltitudeEvents(dayStart, dayEnd, observer, upperDeg)

    // Все точки разрыва + границы суток, в хронологическом порядке.
    val points = ArrayList<Instant>()
    points.add(dayStart)
    points.addAll(lowerCrossings)
    points.addAll(upperCrossings)
    points.add(dayEnd)
    points.sort()

    val result = ArrayList<TimeInterval>()
    // Отрезки между соседними точками.
    for (i in 0 until points.size - 1) {
      val start = points[i]
      val end = points[i + 1]
      // Вырожденный отрезок (start == end после добавления границ суток) - пропускаем.
      if (start >= end) continue
      // Середина отрезка; высота в ней определяет, входит ли отрезок в диапазон.
      val mid = Instant.ofEpochMilli((start.toEpochMilli() + end.toEpochMilli()) / 2L)
      // DL-20: вне диапазона almanac - пустой список, без исключений.
      val alt = altitudeAt(ephemeris, mid, observer) ?: return emptyList()
      // правило включения: нижняя включительно, верх исключительно.
      if (inBand(alt, lowerDeg, upperDeg)) {
        result.add(TimeInterval(start, end))
      }
    }
    return result
  }

  /**
   * Входит ли высота [altDeg] в диапазон [lowerDeg, upperDeg): нижняя включительно, верх
   * исключительно (`lowerDeg <= altDeg < upperDeg`).
   */
  internal fun inBand(altDeg: Double, lowerDeg: Double, upperDeg: Double): Boolean =
    altDeg >= lowerDeg && altDeg < upperDeg

  /**
   * Высота Солнца (геометрический центр) в момент [time]; null - вне диапазона almanac
   * ([SkyResult.OutOfRange]).
   */
  private fun altitudeAt(ephemeris: Ephemeris, time: Instant, observer: Observer): Double? =
    when (val r = ephemeris.sunPosition(time, observer)) {
      is SkyResult.Success -> r.position.altDeg
      SkyResult.OutOfRange -> null
    }
}
