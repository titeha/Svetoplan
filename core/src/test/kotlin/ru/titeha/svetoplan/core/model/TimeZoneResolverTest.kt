package ru.titeha.svetoplan.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.fail
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime

/**
 * Проверка [TimeZoneResolver] и таблицы городов.
 *
 * Правила летнего времени и смещения проверяются через [ZoneId]/[ZonedDateTime], а не через
 * заготовленные значения (§4.5). Берлин выбран для тестов на переходы (весна 23 ч, осень 25 ч).
 */
class TimeZoneResolverTest {

  private val berlin = ZoneId.of("Europe/Berlin")

  // --- Поиск по городу (§4.5) ---

  @Test
  fun resolveByCityKnown() {
    assertEquals(ZoneId.of("Europe/Moscow"), TimeZoneResolver.resolveByCity("Москва"))
    assertEquals(ZoneId.of("Europe/Moscow"), TimeZoneResolver.resolveByCity("  мОскВа "))
    assertEquals(ZoneId.of("Asia/Vladivostok"), TimeZoneResolver.resolveByCity("Владивосток"))
    assertEquals(ZoneId.of("Europe/Kaliningrad"), TimeZoneResolver.resolveByCity("Калининград"))
  }

  @Test
  fun resolveByCityUnknown() {
    assertNull(TimeZoneResolver.resolveByCity("Нейрталь"))
  }

  @Test
  fun cityByZoneIdRoundTrip() {
    // Раунд-трип: зона -> город -> та же зона (без ручного набора названий, чтобы не ловить опечатки).
    for (zoneId in listOf("Europe/Moscow", "Asia/Vladivostok", "Europe/Kaliningrad")) {
      val city = requireNotNull(TimeZoneResolver.cityByZoneId(zoneId)) { "expected a city for $zoneId" }
      assertEquals(zoneId, TimeZoneResolver.resolveByCity(city)?.id)
    }
    assertNull(TimeZoneResolver.cityByZoneId("Mars/Phobos"))
  }

  // --- Валидация IANA-идентификатора (§4.5: явная ошибка, не дефолт) ---

  @Test
  fun resolveValidReturnsSuccess() {
    when (val r = TimeZoneResolver.resolve("Europe/Moscow")) {
      is ResolveResult.Success -> assertEquals(ZoneId.of("Europe/Moscow"), r.zoneId)
      else -> fail("expected Success")
    }
  }

  @Test
  fun resolveInvalidReturnsInvalidNotSilentDefault() {
    val bad = "Europe/Berlin/Extra"
    when (val r = TimeZoneResolver.resolve(bad)) {
      is ResolveResult.Invalid -> assertEquals(bad, r.input)
      else -> fail("expected Invalid")
    }
    assertFalse(TimeZoneResolver.isValidZoneId(bad))
    assertTrue(TimeZoneResolver.isValidZoneId("Asia/Vladivostok"))
  }

  // --- Поиск по смещению (стандартное, «зимнее») ---

  @Test
  fun resolveByOffsetStandard() {
    // +2 даёт Калининград (фикс.) и Кишинёв (зимой EET) — проверяем наличие, а не состав.
    assertTrue(TimeZoneResolver.resolveByOffset(ZoneOffset.ofHours(2)).contains(ZoneId.of("Europe/Kaliningrad")))
    // +3: Москва (+3) и Минск (+3) — присутствие Москвы.
    assertTrue(TimeZoneResolver.resolveByOffset(ZoneOffset.ofHours(3)).contains(ZoneId.of("Europe/Moscow")))
    assertEquals(listOf(ZoneId.of("Asia/Vladivostok")), TimeZoneResolver.resolveByOffset(ZoneOffset.ofHours(10)))
  }

  // --- Переводы времени в Берлине (§4.5) ---

  @Test
  fun springForwardDayIs23h() {
    val day = ZonedDateTime.of(2026, 3, 29, 0, 0, 0, 0, berlin)
    assertEquals(Duration.ofHours(23), Duration.between(day, day.plusDays(1)))
  }

  @Test
  fun fallBackDayIs25h() {
    val day = ZonedDateTime.of(2026, 10, 25, 0, 0, 0, 0, berlin)
    assertEquals(Duration.ofHours(25), Duration.between(day, day.plusDays(1)))
  }

  @Test
  fun nonexistentLocalTimeShiftsForward() {
    // 02:30 не существует 2026-03-29 (перевод 02:00 CET → 03:00 CEST); время сдвигается вперёд.
    val resolved = ZonedDateTime.of(2026, 3, 29, 2, 30, 0, 0, berlin)
    assertEquals(ZonedDateTime.of(2026, 3, 29, 3, 30, 0, 0, berlin).toInstant(), resolved.toInstant())
  }

  @Test
  fun repeatedLocalTimeUsesEarlierOffset() {
    // 02:30 повторяется 2026-10-25 (перевод 03:00 CEST → 02:00 CET); берётся раннее (летний) смещение.
    val resolved = ZonedDateTime.of(2026, 10, 25, 2, 30, 0, 0, berlin)
    assertEquals(Instant.parse("2026-10-25T00:30:00Z"), resolved.toInstant())
  }

  // --- Все зоны из таблицы валидны через ZoneId.getAvailableZoneIds() ---

  @Test
  fun allTableZonesAreValid() {
    val available = ZoneId.getAvailableZoneIds()
    TimeZoneTable.zoneIds.forEach { assertTrue("$it должен быть в ZoneId.getAvailableZoneIds()", it in available) }
  }
}
