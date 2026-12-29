package ru.titeha.svetoplan.core.astro

import ru.titeha.svetoplan.core.model.MoonInfo
import ru.titeha.svetoplan.core.model.SkyPosition
import ru.titeha.svetoplan.core.model.SunEvents
import java.time.Instant

/**
 * Наблюдатель для эфемерид: координаты и высота над уровнем моря.
 *
 * Обёртка над `io.openwaters.almanac.Observer`, чтобы не выносить тип almanac наружу. Все поля —
 * абсолютные координаты точки на Земле; высота над уровнем моря не отрицательна.
 *
 * @property latDeg широта, градусы, в [-90, 90]
 * @property lonDeg долгота, градусы, в [-180, 180]
 * @property elevationM высота точки над уровнем моря, метры; по умолчанию 0
 */
data class Observer(
  val latDeg: Double,
  val lonDeg: Double,
  val elevationM: Double = 0.0,
) {
  init {
    require(latDeg in -90.0..90.0) { "latDeg out of range: $latDeg" }
    require(lonDeg in -180.0..180.0) { "lonDeg out of range: $lonDeg" }
    require(elevationM >= 0.0) { "elevationM must be >= 0: $elevationM" }
  }
}

/**
 * События Луны за сутки в поясе места.
 *
 * Все поля nullable: `null` означает, что события нет (полярные условия), а не `00:00` и не `NaN`.
 * Время — абсолютные моменты в UTC ([Instant]).
 *
 * @property rise восход, `null` — не восходит
 * @property set закат, `null` — не заходит
 */
data class MoonEvents(
  val rise: Instant?,
  val set: Instant?,
)

/**
 * Астрономическое ядро: расчёт положения Солнца и Луны и времени их событий.
 *
 * Реализация — обёртка над `io.openwaters.almanac`. Все методы принимают окно суток в UTC
 * (`dayStartUtc`, `dayEndUtc`); перевод местных суток в UTC — на стороне вызывающего. Время внутри
 * типов — `Instant` (UTC).
 *
 * Исключение almanac `AlmanacOutOfRangeException` (времени вне диапазона 1950–2101) не выходит
 * наружу: положения возвращаются как `SkyResult.OutOfRange`, события — как null-значения/пустой
 * список. Границы диапазона — см. docs/DECISIONS-LOG.md (DL-20).
 *
 * Определения углов — по `02-TECH-SPEC.md` §4.3: `sunAltAz`/`moonAltAz` — видимая (рефрактированная)
 * высота; `rise`/`set` — до горизонта с рефракцией; сумерки — центр −6/−12/−18° без рефракции;
 * `sunAltitudeEvents` — нерефрактированный геометрический центр без `horizonDip`.
 */
interface Ephemeris {

  /** Видимое положение Солнца в момент [instant]. Вне диапазона almanac — [SkyResult.OutOfRange]. */
  fun sunPosition(instant: Instant, observer: Observer): SkyResult

  /** Видимое положение Луны в момент [instant]. Вне диапазона almanac — [SkyResult.OutOfRange]. */
  fun moonPosition(instant: Instant, observer: Observer): SkyResult

  /** События Солнца за окно [dayStartUtc, dayEndUtc) с высотой глаз [eyeHeightM] метров. */
  fun sunEvents(dayStartUtc: Instant, dayEndUtc: Instant, observer: Observer, eyeHeightM: Double = 0.0): SunEvents

  /** События Луны (восход/закат) за окно [dayStartUtc, dayEndUtc) с высотой глаз [eyeHeightM]. */
  fun moonEvents(dayStartUtc: Instant, dayEndUtc: Instant, observer: Observer, eyeHeightM: Double = 0.0): MoonEvents

  /**
   * Состояние Луны в момент [instant]: доля освещённой части, фаза, направление
   * растущая/убывающая. Вне диапазона almanac — `null` (состояния, которого нет, не выдумываем;
   * см. docs/DECISIONS-LOG.md, DL-20).
   */
  fun moonInfo(instant: Instant): MoonInfo?

  /**
   * Моменты пересечения Солнцем заданной высоты [altitudeDeg] за окно [dayStartUtc, dayEndUtc)
   * (нерефрактированный геометрический центр, без `horizonDip`). Порядок — хронологический
   * (моменты идут по возрастанию времени; первый может быть закатом, если окно начинается
   * после восхода).
   */
  fun sunAltitudeEvents(dayStartUtc: Instant, dayEndUtc: Instant, observer: Observer, altitudeDeg: Double): List<Instant>
}
