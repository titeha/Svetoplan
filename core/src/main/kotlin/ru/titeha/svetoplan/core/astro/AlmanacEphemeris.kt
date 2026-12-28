package ru.titeha.svetoplan.core.astro

import io.openwaters.almanac.AlmanacOutOfRangeException
import io.openwaters.almanac.Observer
import io.openwaters.almanac.sunAltAz
import ru.titeha.svetoplan.core.model.SkyPosition
import java.time.Instant

/**
 * Наблюдатель для эфемерид: координаты и высота над уровнем моря.
 *
 * @property latDeg широта, градусы
 * @property lonDeg долота, градусы
 * @property elevationM высота точки наблюдения над уровнем моря,метры; по умолчанию 0
 */
data class SunObserver(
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
 * Результат расчёта положения светила через almanac. Обобщённый тип — не для Солнца, а для любого
 * светила (Солнце, Луна), чтобы не плодить sealed-тип на каждое тело.
 *
 * [SkyResult.OutOfRange] — это пустое состояние вместо выброса [AlmanacOutOfRangeException]:
 * обёртка перехватывает исключение almanac (времени вне диапазона 1950–2101) и не пропускает его
 * в UI — см. [AlmanacEphemeris.sunPosition]. Границы поддерживаемого диапазона дат — 2000–2100,
 * см. [DL-20](../../../../../docs/DECISIONS-LOG.md#dl-20--даты-вне-диапазона-20002100-состояние-ui-не-краш).
 */
sealed interface SkyResult {
  /** Успешный расчёт: видимое положение светила. */
  data class Success(val position: SkyPosition) : SkyResult

  /** Запрос вне диапазона almanac (1950-01-01 ≤ t < 2101-01-01) — данные недоступны. */
  data object OutOfRange : SkyResult
}

/**
 * Обёртка над almanac (io.openwaters) для расчёта положения Солнца.
 *
 * Минимальный smoke для EXP-02 (M0-07b): только [sunPosition]. Точность и определения углов —
 * в M1 (§4.3/§4.4). Время — Instant (UTC); рефракцию применяет сам almanac.
 *
 * [AlmanacOutOfRangeException] almanac перехватывается и превращается в [SkyResult.OutOfRange],
 * чтобы исключение не доходило до UI (границы диапазона — 2099/2100 внутри, 2101-01-01 — вне).
 */
object AlmanacEphemeris {

  /**
   * Видимое положение Солнца в момент [instant] для [observer].
   *
   * Возвращает [SunResult.OutOfRange], если [instant] вне диапазона almanac
   * (1950-01-01 ≤ t < 2101-01-01), а не выбрасывает исключение.
   */
  fun sunPosition(instant: Instant, observer: SunObserver): SkyResult = try {
    val altAz = sunAltAz(instant, Observer(observer.latDeg, observer.lonDeg, observer.elevationM))
    SkyResult.Success(SkyPosition(normalizeAz(altAz.azDeg), altAz.altDeg))
  } catch (e: AlmanacOutOfRangeException) {
    SkyResult.OutOfRange
  }

  private fun normalizeAz(azDeg: Double): Double {
    var az = azDeg % 360.0
    if (az < 0.0) {
      az += 360.0
    }
    return az
  }
}
