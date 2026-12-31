package ru.titeha.svetoplan.core.now

import ru.titeha.svetoplan.core.astro.AlmanacEphemeris
import ru.titeha.svetoplan.core.now.BuildNowState.buildNowState
import ru.titeha.svetoplan.core.model.GeoPoint
import ru.titeha.svetoplan.core.model.MoonInfo
import ru.titeha.svetoplan.core.model.SkyPosition
import ru.titeha.svetoplan.core.model.SunEvents
import ru.titeha.svetoplan.core.model.TimeInterval
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Состояние экрана «Сейчас».
 *
 * Immutable-снимок всех данных, которые показывает экран «Сейчас» для одного дня: положение
 * Солнца и Луны, время солнечных событий, интервалы золотого и синего часа. Все моменты времени —
 * абсолютные [Instant] (UTC); календарная дата отображается в локальном часовом поясе.
 *
 * Флаги состояния:
 * - [noPoint]: точка не выбрана — расчёты не выполнялись, события и интервалы пустые/`null`.
 * - [outOfRange]: выбранная дата вне поддерживаемого диапазона приложения (DL-20, 2000–2100) или
 *   момент вне диапазона almanac. Значения при этом — корректные пустые состояния
 *   (`SkyResult.OutOfRange`, null-события), а не выдуманные данные и не исключение (краш невозможен).
 *
 * Все поля неизменяемые; события, которых нет (полярный день/ночь), — `null`, а не `00:00` и не
 * `NaN`.
 */
data class NowState(
  /** Точка на Земле. `null` — точка не выбрана ([noPoint]). */
  val point: GeoPoint?,
  /** Высота глаз над горизонтом, метры; используется в расчёте событий восхода/заката. */
  val eyeHeightM: Double,
  /** Календарная дата местных суток (в [zoneId]). */
  val date: LocalDate,
  /** Часовой пояс местных суток. */
  val zoneId: ZoneId,
  /** События Солнца за местные сутки; `null` — точка не выбрана. */
  val sunEvents: SunEvents?,
  /** Состояние Луны на «сейчас»; `null` — точка не выбрана или вне диапазона almanac. */
  val moonInfo: MoonInfo?,
  /** Интервалы золотого часа за местные сутки (0, 1 или 2). */
  val goldenWindows: List<TimeInterval>,
  /** Интервалы синего часа за местные сутки (0, 1 или 2). */
  val blueWindows: List<TimeInterval>,
  /** Видимое положение Солнца на момент [nowInstant]; `null` — точка не выбрана или вне диапазона. */
  val sunPosition: SkyPosition?,
  /** Точка не выбрана — расчёты не выполнялись. */
  val noPoint: Boolean,
  /** Дата/момент вне поддерживаемого диапазона (DL-20); значения — пустые состояния, без краша. */
  val outOfRange: Boolean,
  /** Момент «сейчас», на который рассчитаны [sunPosition] и [moonInfo] (UTC). */
  val nowInstant: Instant,
) {
  companion object {
    /** Высота глаз над горизонтом по умолчанию при расчёте для человека стоя (метры). */
    const val DEFAULT_EYE_HEIGHT_M = 1.7

    /**
     * Начальное состояние: точка не выбрана, текущая дата в [defaultZoneId]. По умолчанию пояс
     * устройства — [ZoneId.systemDefault]; передаётся IANA-ID строкой (см. [TimeZoneResolver]).
     */
    fun initial(defaultZoneId: String = ZoneId.systemDefault().id): NowState =
      buildNowState(
        ephemeris = AlmanacEphemeris,
        date = LocalDate.now(ZoneId.of(defaultZoneId)),
        zoneId = ZoneId.of(defaultZoneId),
        observer = null,
        eyeHeightM = DEFAULT_EYE_HEIGHT_M,
        nowInstant = Instant.now(),
      )
  }
}
