package ru.titeha.svetoplan.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Целостность [TimeZoneTable] и её совпадение с `app/src/main/assets/cities.json`.
 *
 * Копия в коде и в JSON должна быть одинаковой — это проверяет тест, читая файл из корня репо
 * (рабочая директория Gradle) без сторонних парсеров.
 */
class TimeZoneTableTest {

  @Test
  fun tableHasExpectedCities() {
    assertTrue(
      "ожидается ~96 городов, получено ${TimeZoneTable.cities.size}",
      TimeZoneTable.cities.size == 96,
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
    // Раочая директория Gradle — корень репо не всегда, ищем файл подъёмом вверх.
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
      assertEquals("пос #$i", expected.zoneId, jsonZones[i])
    }

    // Множество пос из JSON равно множеству из кодовой таблицы.
    assertEquals(TimeZoneTable.zoneIds, jsonZones.toSet())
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
