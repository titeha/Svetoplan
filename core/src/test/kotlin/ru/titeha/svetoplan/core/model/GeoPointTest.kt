package ru.titeha.svetoplan.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class GeoPointTest {

  @Test
  fun validPoint() {
    val p = GeoPoint(latDeg = 55.7558, lonDeg = 37.6173)
    assertEquals(55.7558, p.latDeg, 0.0)
    assertEquals(37.6173, p.lonDeg, 0.0)
  }

  @Test
  fun rejectsOutOfRange() {
    assertThrows(IllegalArgumentException::class.java) { GeoPoint(91.0, 0.0) }
    assertThrows(IllegalArgumentException::class.java) { GeoPoint(0.0, 181.0) }
  }
}
