package ru.titeha.svetoplan

import org.junit.Assert.assertEquals
import org.junit.Test
import ru.titeha.svetoplan.core.model.GeoPoint

class CoreLinkTest {

  @Test
  fun appSeesCoreModule() {
    assertEquals(55.75, GeoPoint(55.75, 37.61).latDeg, 0.0)
  }
}
