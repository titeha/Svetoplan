package ru.titeha.svetoplan.core.now

import ru.titeha.svetoplan.core.astro.Ephemeris
import ru.titeha.svetoplan.core.astro.GoldenHour
import ru.titeha.svetoplan.core.astro.GoldenHourMode
import ru.titeha.svetoplan.core.astro.Observer
import ru.titeha.svetoplan.core.astro.SkyResult
import ru.titeha.svetoplan.core.model.SkyPosition
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * Чистая функция построения состояния экрана «Сейчас» [NowState].
 *
 * Размещена в `:core` и не зависит от Android/корутин — поэтому логика полностью тестируется
 * юнит-тестами в `:core` без `coroutines-test`. Зависимость [`Ephemeris`] передается параметром,
 * что позволяет подставлять [ru.titeha.svetoplan.core.astro.AlmanacEphemeris] или заглушку.
 *
 * Окно суток — местные сутки в [zoneId], вычисленные через [ZonedDateTime] (полночь → следующая
 * полночь). При переходе на летнее/зимнее время длина суток 23–25 ч, а не фиксированные 86 400 с.
 * Солнце и Луна рассчитываются на [nowInstant]; события и интервалы — за местные сутки окна.
 *
 * Краевые случаи (DL-20, без краша и выдуманных значений):
 * - точка не выбрана (`observer == null`) → [NowState.noPoint], все расчёты пропущены;
 * - дата вне диапазона приложения (2000–2100) или момент вне диапазона almanac →
 *   [NowState.outOfRange]; almanac возвращает `SkyResult.OutOfRange`/null-события, которые обёртка
 *   превращает в пустые состояния, не выпуская исключение наружу;
 * - полярные условия (Солнце не восходит/закатывается) → null-поля в [ru.titeha.svetoplan.core.model.SunEvents].
 */
object BuildNowState {

  /** Нижняя граница поддерживаемого диапазона дат приложения (включительно, DL-20). */
  const val START_YEAR = 2000

  /** Верхняя граница поддерживаемого диапазона дат приложения (исключительно, DL-20). */
  const val END_YEAR = 2100

  /**
   * Местные сутки для [date] в [zoneId]: [ZonedDateTime] полуоткрытый интервал
   * [dayStart, dayEnd) — от местной полуночи до следующей местной полуночи. Длина интервала —
   * 23–25 ч при переходе на летнее/зимнее время (учитывается правилами [zoneId]).
   */
  internal fun localDayWindow(date: LocalDate, zoneId: ZoneId): Pair<Instant, Instant> {
    val start = date.atStartOfDay(zoneId).toInstant()
    val end = date.plusDays(1).atStartOfDay(zoneId).toInstant()
    return start to end
  }

  /** Length of local day in hours for [date] in [zoneId]. */
  internal fun dayLengthHours(date: LocalDate, zoneId: ZoneId): Double =
    Duration.between(
      localDayWindow(date, zoneId).first,
      localDayWindow(date, zoneId).second,
    ).toMinutes().toDouble() / 60.0

  /**
   * Состояние экрана «Сейчас» для [date] в [zoneId].
   *
   * @param ephemeris эфемериды (передаётся параметром для тестируемости)
   * @param date календарная дата местных суток
   * @param zoneId часовой пояс местных суток
   * @param observer точка наблюдения; `null` → [NowState.noPoint] без расчётов
   * @param eyeHeightM высота глаз над горизонтом, метры
   * @param nowInstant момент «сейчас» для положения Солнца/Луны (UTC)
   */
  fun buildNowState(
    ephemeris: Ephemeris,
    date: LocalDate,
    zoneId: ZoneId,
    observer: Observer?,
    eyeHeightM: Double,
    nowInstant: Instant,
  ): NowState {
    // Точка не выбрана — расчёты не выполняем, показываем состояние «нет точки».
    if (observer == null) {
      return NowState(
        point = null,
        eyeHeightM = eyeHeightM,
        date = date,
        zoneId = zoneId,
        sunEvents = null,
        moonInfo = null,
        goldenWindows = emptyList(),
        blueWindows = emptyList(),
        sunPosition = null,
        noPoint = true,
        outOfRange = false,
        nowInstant = nowInstant,
      )
    }

    // Окно местных суток (23–25 ч при DST), не фиксированные 86400 с.
    val (dayStart, dayEnd) = localDayWindow(date, zoneId)

    // Положение Солнца на «сейчас». Вне диапазона almanac — SkyResult.OutOfRange: позицию не
    // показываем, но ставим флаг outOfRange (DL-20 — без краша и выдуманных значений).
    val positionResult = ephemeris.sunPosition(nowInstant, observer)
    val sunPosition = (positionResult as? SkyResult.Success)?.position
    val outOfRange =
      date.year < START_YEAR || date.year >= END_YEAR || positionResult is SkyResult.OutOfRange

    // События Солнца и положение Луны за сутки/момент.
    val sunEvents = ephemeris.sunEvents(dayStart, dayEnd, observer, eyeHeightM)
    val moonInfo = ephemeris.moonInfo(nowInstant)

    // Интервалы золотого и синего часа за местные сутки.
    val goldenWindows =
      GoldenHour.windows(ephemeris, dayStart, dayEnd, observer, GoldenHourMode.PHOTO_PILLS)
    val blueWindows = GoldenHour.blueWindows(ephemeris, dayStart, dayEnd, observer)

    return NowState(
      point = ru.titeha.svetoplan.core.model.GeoPoint(observer.latDeg, observer.lonDeg),
      eyeHeightM = eyeHeightM,
      date = date,
      zoneId = zoneId,
      sunEvents = sunEvents,
      moonInfo = moonInfo,
      goldenWindows = goldenWindows,
      blueWindows = blueWindows,
      sunPosition = sunPosition,
      noPoint = false,
      outOfRange = outOfRange,
      nowInstant = nowInstant,
    )
  }
}
