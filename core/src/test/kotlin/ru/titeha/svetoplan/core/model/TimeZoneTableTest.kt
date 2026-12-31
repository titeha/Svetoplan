package ru.titeha.svetoplan.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.Instant
import java.time.ZoneId

/**
 * Целостность [TimeZoneTable] и её совпадение с `app/src/main/assets/cities.json`.
 *
 * Копия в коде и в JSON должна быть одинаковой — это проверяет тест, читая файл из корня репо
 * (рабочая директория Gradle) без сторонних парсеров.
 */
class TimeZoneTableTest {

  @Test
  fun tableHasExpectedCities() {
    // Число городов может плавать (добавление/объединение городов); важна валидность и
    // наличие обязательных зон (§4.5), которые проверяются отдельным тестом.
    assertTrue(
      "ожидается около 96 городов, получено ${TimeZoneTable.cities.size}",
      TimeZoneTable.cities.size >= 90,
    )
  }

  @Test
  fun noDuplicateCityNames() {
    val names = TimeZoneTable.cities.map(CityZone::city)
    assertEquals(names.size, names.toSet().size)
  }

  @Test
  fun requiredZonesFromTechSpecPresent() {
    // Минимум зон из §4.5 ТЗ — должны быть в таблице.
    for (z in listOf(
      "Europe/Kaliningrad", "Europe/Moscow", "Europe/Samara", "Europe/Saratov",
      "Asia/Yekaterinburg", "Asia/Omsk", "Asia/Novosibirsk", "Asia/Krasnoyarsk",
      "Asia/Irkutsk", "Asia/Yakutsk", "Asia/Vladivostok", "Asia/Magadan",
      "Asia/Sakhalin", "Asia/Kamchatka", "Asia/Anadyr",
    )) {
      assertTrue("зона $z должна быть в таблице", z in TimeZoneTable.zoneIds)
    }
  }

  @Test
  fun citiesJsonMatchesTable() {
    // Рабочая директория Gradle — корень репо не всегда, ищем файл подъёмом вверх.
    val json = locateFile("app/src/main/assets/cities.json")
    assertTrue(
      "cities.json должен лежать в app/src/main/assets",
      json.exists(),
    )
    val text = json.readText(Charsets.UTF_8)

    val jsonCities = Regex("\"city\"\\s*:\\s*\"([^\"]+)\"").findAll(text).map { it.groupValues[1] }.toList()
    val jsonZones = Regex("\"zoneId\"\\s*:\\s*\"([^\"]+)\"").findAll(text).map { it.groupValues[1] }.toList()

    assertEquals("в cities.json должно быть столько же городов, сколько в таблице", TimeZoneTable.cities.size, jsonCities.size)
    assertEquals(jsonCities.size, jsonZones.size)

    // Порядок и содержимое копий совпадают целиком.
    TimeZoneTable.cities.forEachIndexed { i, expected ->
      assertEquals("город #$i", expected.city, jsonCities[i])
      assertEquals("пояс #$i", expected.zoneId, jsonZones[i])
    }

    // Множество пояса из JSON равно множеству из кодовой таблицы.
    assertEquals(TimeZoneTable.zoneIds, jsonZones.toSet())
  }

  // Стандартное («зимнее») смещение для 6 городов из аудита M1-06 должно соответствовать их
  // новой привязке к зоне (не хардокится в логике — берётся из правил ZoneId). Проверка,
  // что ошибка привязки город→зона ловится тестом, а не только валидностью зоны.
  @Test
  fun standardOffsetsOfRebasedCitiesMatchMapping() {
    // Зимний (стандартный) момент: после отмены перехода на летнее время в РФ все зоны
    // держат фиксированное смещение, январь — всегда стандартное.
    val winterInstant: Instant = Instant.parse("2020-01-15T00:00:00Z")
    // Город -> ожидаемое стандартное смещение в часах (по времени привязки в таблице).
    val expectedHours: Map<String, Long> = mapOf(
      "Уфа" to 5L, "Пермь" to 5L, "Набережные Челны" to 3L,
      "Астрахань" to 4L, "Благовещенск" to 9L, "Тобольск" to 5L,
    )
    for (entry in expectedHours) {
      val city = entry.key
      val hours = entry.value
      val zone = TimeZoneTable.cities.first { it.city == city }
      // getOffset(instant) возвращает фактическое смещение в момент времени.
      // Сравниваем суммарные секунды — тип приводим к Long явно.
      val offsetSeconds: Long =
        ZoneId.of(zone.zoneId).rules.getOffset(winterInstant).totalSeconds.toLong()
      assertEquals(
        "стандартное смещение для $city ($zone.zoneId)",
        hours * 3600L,
        offsetSeconds,
      )
    }
  }
}

/** Ищет файл подъёмом от рабочей директории (модуля Gradle) до корня репо. */
private fun locateFile(vararg relPaths: String): File {
  var dir = File(System.getProperty("user.dir")).absoluteFile
  while (true) {
    for (rel in relPaths) {
      val f = File(dir, rel)
      if (f.exists()) return f
    }
    val parent = dir.parentFile ?: break
    if (parent == dir) break
    dir = parent
  }
  // Возвращаем первый путь — для понятного сообщения об ошибке выше.
  return File(dir, relPaths.first())
}
