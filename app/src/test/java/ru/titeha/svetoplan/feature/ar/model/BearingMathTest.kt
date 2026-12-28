package ru.titeha.svetoplan.feature.ar.model

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Юнит-тесты чистой компасной геометрии (M0-06a). Без Android-окружения.
 */
class BearingMathTest {

  @Test
  fun normalizeKeepsZeroAndWraps() {
    assertEquals(0.0, normalizeDegrees(0.0), 1e-9)
    assertEquals(0.0, normalizeDegrees(360.0), 1e-9)
    assertEquals(40.0, normalizeDegrees(400.0), 1e-9)
    assertEquals(350.0, normalizeDegrees(-10.0), 1e-9)
    assertEquals(359.9, normalizeDegrees(359.9), 1e-9)
  }

  @Test
  fun normalizeResultAlwaysInRange() {
    for (deg in listOf(-720.0, -1.0, 0.0, 1.0, 359.0, 360.0, 1080.0)) {
      val n = normalizeDegrees(deg)
      assert(n >= 0.0 && n < 360.0) { "вне [0,360): $deg -> $n" }
    }
  }

  @Test
  fun cardinalIndexPicksNearest45() {
    assertEquals(0, cardinalIndexDegrees(0.0))
    assertEquals(0, cardinalIndexDegrees(22.0))
    assertEquals(1, cardinalIndexDegrees(23.0))
    assertEquals(1, cardinalIndexDegrees(45.0))
    assertEquals(4, cardinalIndexDegrees(180.0))
    assertEquals(6, cardinalIndexDegrees(270.0))
    assertEquals(7, cardinalIndexDegrees(330.0))
    // 359 ближе к северу (0), чем к 315.
    assertEquals(0, cardinalIndexDegrees(359.0))
    // Отрицательный курс нормализуется до 270.
    assertEquals(6, cardinalIndexDegrees(-90.0))
  }

  @Test
  fun snapAlignsToNearestCardinal() {
    assertEquals(0.0, snapToCardinalDegrees(10.0), 1e-9)
    assertEquals(45.0, snapToCardinalDegrees(30.0), 1e-9)
    assertEquals(180.0, snapToCardinalDegrees(190.0), 1e-9)
    assertEquals(270.0, snapToCardinalDegrees(268.0), 1e-9)
    assertEquals(0.0, snapToCardinalDegrees(350.0), 1e-9)
    assertEquals(315.0, snapToCardinalDegrees(330.0), 1e-9)
  }
}
