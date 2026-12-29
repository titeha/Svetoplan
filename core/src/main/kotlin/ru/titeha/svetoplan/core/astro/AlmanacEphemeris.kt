package ru.titeha.svetoplan.core.astro

import io.openwaters.almanac.AlmanacOutOfRangeException
import io.openwaters.almanac.MoonEventKind
import io.openwaters.almanac.moonAltAz
import io.openwaters.almanac.moonEvents
import io.openwaters.almanac.moonIllumination
import io.openwaters.almanac.sunAltAz
import io.openwaters.almanac.sunAltitudeEvents
import io.openwaters.almanac.sunEvents
import io.openwaters.almanac.SunEventKind
import ru.titeha.svetoplan.core.model.MoonInfo
import ru.titeha.svetoplan.core.model.MoonPhase
import ru.titeha.svetoplan.core.model.SkyPosition
import ru.titeha.svetoplan.core.model.SunEvents
import java.time.Instant
import kotlin.math.roundToInt

/**
 * Состояние запроса положения небесного тела.
 *
 * [SkyResult.OutOfRange] — это пустое состояние вместо выброса [AlmanacOutOfRangeException]:
 * обёртка перехватывает исключение almanac (времени вне диапазона 1950–2101) и не пропускает его
 * в UI — см. [AlmanacEphemeris.sunPosition]. Границы поддерживаемого диапазона дат — 2000–2100,
 * см. docs/DECISIONS-LOG.md (DL-20).
 */
sealed interface SkyResult {
  /** Успешный результат: видимое положение [position] (азимут/высота в градусах). */
  data class Success(val position: SkyPosition) : SkyResult

  /** Данные недоступны: запрос вне диапазона almanac (1950-01-01 ≤ t < 2101-01-01) — пустое состояние вместо исключения. */
  data object OutOfRange : SkyResult
}

/**
 * Обёртка над almanac (io.openwaters) для расчёта положения Солнца и Луны и времени их событий.
 *
 * Точность и определения углов — в `02-TECH-SPEC.md` §4.3/§4.4. Время — `Instant` (UTC); рефракцию
 * и dip применяет сам almanac.
 *
 * [AlmanacOutOfRangeException] almanac перехватывается и превращается в состояние
 * ([SkyResult.OutOfRange] для положений, null-события/пустой список для событий), чтобы исключение
 * не доходило до UI (границы диапазона — 2000–2100 внутри, 2101-01-01 — вне).
 */
object AlmanacEphemeris : Ephemeris {

  override fun sunPosition(instant: Instant, observer: Observer): SkyResult = try {
    val altAz = sunAltAz(instant, almanacObserver(observer))
    SkyResult.Success(SkyPosition(normalizeAz(altAz.azDeg), altAz.altDeg))
  } catch (e: AlmanacOutOfRangeException) {
    SkyResult.OutOfRange
  }

  override fun moonPosition(instant: Instant, observer: Observer): SkyResult = try {
    val altAz = moonAltAz(instant, almanacObserver(observer))
    SkyResult.Success(SkyPosition(normalizeAz(altAz.azDeg), altAz.altDeg))
  } catch (e: AlmanacOutOfRangeException) {
    SkyResult.OutOfRange
  }

  override fun sunEvents(
    dayStartUtc: Instant,
    dayEndUtc: Instant,
    observer: Observer,
    eyeHeightM: Double,
  ): SunEvents = try {
    val list = sunEvents(dayStartUtc, dayEndUtc, almanacObserver(observer), eyeHeightM)
    SunEvents(
      rise = first(list, SunEventKind.RISE),
      set = first(list, SunEventKind.SET),
      noon = first(list, SunEventKind.TRANSIT),
      civilDawn = first(list, SunEventKind.CIVIL_DAWN),
      civilDusk = first(list, SunEventKind.CIVIL_DUSK),
      nauticalDawn = first(list, SunEventKind.NAUTICAL_DAWN),
      nauticalDusk = first(list, SunEventKind.NAUTICAL_DUSK),
      astroDawn = first(list, SunEventKind.ASTRO_DAWN),
      astroDusk = first(list, SunEventKind.ASTRO_DUSK),
    )
  } catch (e: AlmanacOutOfRangeException) {
    // Вне диапазона almanac — все события отсутствуют (DL-20).
    SunEvents(null, null, null, null, null, null, null, null, null)
  }

  override fun moonEvents(
    dayStartUtc: Instant,
    dayEndUtc: Instant,
    observer: Observer,
    eyeHeightM: Double,
  ): MoonEvents = try {
    val list = moonEvents(dayStartUtc, dayEndUtc, almanacObserver(observer), eyeHeightM)
    MoonEvents(
      rise = first(list, MoonEventKind.RISE),
      set = first(list, MoonEventKind.SET),
    )
  } catch (e: AlmanacOutOfRangeException) {
    MoonEvents(null, null)
  }

  override fun moonInfo(instant: Instant): MoonInfo? = try {
    val i = moonIllumination(instant)
    MoonInfo(
      fraction = i.fraction,
      phaseAngleDeg = i.phaseAngleDeg,
      phase = moonPhaseOf(i.phase),
      waxing = i.waxing,
    )
  } catch (e: AlmanacOutOfRangeException) {
    // Вне диапазона almanac: данные отсутствуют — не выдумываем «новолуние» (DL-20).
    null
  }

  override fun sunAltitudeEvents(
    dayStartUtc: Instant,
    dayEndUtc: Instant,
    observer: Observer,
    altitudeDeg: Double,
  ): List<Instant> = try {
    sunAltitudeEvents(dayStartUtc, dayEndUtc, almanacObserver(observer), altitudeDeg)
      .map { it.time }
  } catch (e: AlmanacOutOfRangeException) {
    emptyList()
  }

  private fun almanacObserver(observer: Observer) =
    io.openwaters.almanac.Observer(observer.latDeg, observer.lonDeg, observer.elevationM)

  private fun normalizeAz(azDeg: Double): Double {
    var az = azDeg % 360.0
    if (az < 0.0) {
      az += 360.0
    }
    return az
  }

  /** Первый момент события заданного вида в списке (события уже отсортированы по времени). */
  private fun first(events: List<io.openwaters.almanac.SunEvent>, kind: SunEventKind): Instant? =
    events.firstOrNull { it.kind == kind }?.time

  private fun first(events: List<io.openwaters.almanac.MoonEvent>, kind: MoonEventKind): Instant? =
    events.firstOrNull { it.kind == kind }?.time

  /**
   * Перевод синдической фазы (0..1) в одну из 8 фаз по октантам. Квант — октант, центрированный
   * на точной фазе: вход — синдический цикл [0,1) 0 = новолуние (см.
   * io.openwaters.almanac.Illumination).
   */
  internal fun moonPhaseOf(phaseSynodic: Double): MoonPhase {
    val octant = (phaseSynodic * 8.0).roundToInt() % 8
    return MoonPhase.values()[octant]
  }

}
