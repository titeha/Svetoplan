package ru.titeha.svetoplan.core.model

import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.zone.ZoneRulesException

/**
 * Результат валидации IANA-идентификатора часового пояса.
 *
 * Невалидный идентификатор — явная ошибка ([Invalid]), а не молчаливый дефолт (§4.5).
 */
sealed interface ResolveResult {
  /** Валидный пояс. */
  data class Success(val zoneId: ZoneId): ResolveResult

  /** Идентификатор не распознан. */
  data class Invalid(val input: String): ResolveResult
}

/**
 * Поиск часового пояса для офлайн-таблицы городов (§4.5).
 *
 * Пояс хранится как IANA [ZoneId]; правила летнего времени и смещения берутся из [ZoneId], а не
 * харкодятся в логике. Город ищет по названию в [TimeZoneTable], пояс — по IANA-идентификатору с
 * валидацией, либо по смещению.
 */
object TimeZoneResolver {

  /**
   * Инстант «зимнего» сезона — для зон с DST возвращает стандартное (не летнее) смещение.
   * Используется в [resolveByOffset], чтобы сопоставлять пояс со стандартным смещением.
   */
  private val STANDARD_OFFSET_INSTANT: Instant = Instant.parse("2026-01-15T00:00:00Z")

  /**
   * Поиск города по названию (регистронечувствителен, без лишних пробелов).
   *
   * @return [ZoneId] города или `null`, если города нет в таблице.
   */
  fun resolveByCity(city: String): ZoneId? =
    TimeZoneTable.cities
      .firstOrNull { it.city.equals(city.trim(), ignoreCase = true) }
      ?.zoneId
      ?.let { ZoneId.of(it) }

  /**
   * Валидация и парсинг IANA-идентификатора.
   *
   * Невалидный идентификатор возвращается как [ResolveResult.Invalid], а не приводит к дефолтному
   * поясу (§4.5).
   */
  fun resolve(zoneId: String): ResolveResult = try {
    ResolveResult.Success(ZoneId.of(zoneId))
  } catch (e: ZoneRulesException) {
    ResolveResult.Invalid(zoneId)
  } catch (e: IllegalArgumentException) {
    // ZoneId.of бросает IllegalArgumentException для неверного формата ID.
    ResolveResult.Invalid(zoneId)
  }

  /** Валиден ли IANA-идентификатор. */
  fun isValidZoneId(zoneId: String): Boolean = resolve(zoneId) is ResolveResult.Success

  /** Город по IANA-идентификатору (первый в таблице) или `null`, если нет. */
  fun cityByZoneId(zoneId: String): String? =
    TimeZoneTable.cities.firstOrNull { it.zoneId == zoneId }?.city

  /**
   * Пояса из таблицы, чьё стандартное смещение равно [offset].
   *
   * Для зон с DST (например, `Europe/Chisinau`) смещение берется за «зимний» сезон — то есть
   * стандартное, а не летнее. Результат отсортирован по [ZoneId.id] и без дублей.
   */
  fun resolveByOffset(offset: ZoneOffset): List<ZoneId> {
    return TimeZoneTable.cities
      .map(CityZone::zoneId)
      .distinct()
      .map { ZoneId.of(it) }
      .filter { it.rules.getOffset(STANDARD_OFFSET_INSTANT) == offset }
      .sortedBy { it.id }
  }
}
